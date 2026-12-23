package com.example.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AttendanceRecord
import com.example.data.AuditLogEntry
import com.example.data.CloudSyncResult
import com.example.data.Company
import com.example.data.FactoryHazriDatabase
import com.example.data.FactoryHazriRepository
import com.example.data.FirebaseAuthResult
import com.example.data.FirebaseRestClient
import com.example.data.NetworkMonitor
import com.example.data.StateJsonCodec
import com.example.data.formatDateDisplay
import com.example.data.getNowTime
import com.example.data.getTodayIso
import com.example.data.normalizeMobileDigits
import com.example.util.BACKGROUND_SERVICE_CHANNEL_ID
import com.example.util.distanceMeters
import com.example.util.ensureNotificationChannel
import com.example.util.hasLocationPermission
import com.example.util.postBroadcastNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/**
 * Lightweight foreground sync service keeping live Geo-Fence attendance (entry/exit)
 * and instant Broadcast notifications active even when the app is closed.
 * Zero business data is cached locally — every read and write hits Firestore directly.
 */
class BackgroundSyncService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null
    private var locationListener: LocationListener? = null
    private var locationManager: LocationManager? = null

    @Volatile private var cachedIdToken: String = ""
    @Volatile private var cachedTokenAtMs: Long = 0L
    @Volatile private var isSyncTickRunning: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel(this)
        promoteToForeground()
        registerLocationListener()
        startSyncLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        if (locationListener == null) registerLocationListener()
        if (loopJob == null || loopJob?.isActive != true) startSyncLoop()
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterLocationListener()
        loopJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground() {
        try {
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                this,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(this, BACKGROUND_SERVICE_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Factory Hazri active")
                .setContentText("Live geo-fence attendance & instant broadcasts running")
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(pending)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                if (hasLocationPermission(this)) {
                    ServiceCompat.startForeground(
                        this,
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                    )
                } else {
                    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0)
                }
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
            // Avoid crashing if OEM/Android 14+ restricts background foreground service promotion
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerLocationListener() {
        if (!hasLocationPermission(this)) return
        if (locationListener != null) return
        try {
            val lm = getSystemService(LOCATION_SERVICE) as LocationManager
            locationManager = lm
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    scope.launch { runSyncTick(freshLocation = location) }
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            locationListener = listener
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    60_000L,
                    25f,
                    listener,
                    Looper.getMainLooper()
                )
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    60_000L,
                    30f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        } catch (_: Exception) {
            locationListener = null
        }
    }

    private fun unregisterLocationListener() {
        val listener = locationListener ?: return
        runCatching { locationManager?.removeUpdates(listener) }
        locationListener = null
    }

    private fun startSyncLoop() {
        loopJob?.cancel()
        loopJob = scope.launch {
            // Initial immediate check shortly after start
            delay(3_000L)
            while (isActive) {
                runSyncTick(freshLocation = null)
                delay(45_000L)
            }
        }
    }

    private suspend fun runSyncTick(freshLocation: Location?) {
        if (isSyncTickRunning) return
        isSyncTickRunning = true
        try {
            if (!NetworkMonitor.isOnline(applicationContext)) return
            val repo = FactoryHazriRepository(
                FactoryHazriDatabase.getInstance(applicationContext).appStateDao()
            )
            val prefs = repo.loadOrSeed()
            val refresh = prefs.authRefreshToken
            val compId = prefs.lastCompanyId
            if (refresh.isBlank() || compId.isBlank()) {
                // Signed out or no active company — stop background service cleanly
                stopSelf()
                return
            }

            val token = obtainValidIdToken(refresh) ?: return

            var pullRes = FirebaseRestClient.pullCompanySnapshot(compId, token)
            if (pullRes is CloudSyncResult.Error &&
                (pullRes.message.contains("401") || pullRes.message.contains("UNAUTHENTICATED", true))
            ) {
                // Token expired on server — force refresh once
                cachedIdToken = ""
                val refreshedToken = obtainValidIdToken(refresh) ?: return
                pullRes = FirebaseRestClient.pullCompanySnapshot(compId, refreshedToken)
            }
            val rawJson = (pullRes as? CloudSyncResult.DataLoaded)?.payloadJson ?: return
            val company = StateJsonCodec.decodeCompaniesJson(rawJson)?.firstOrNull() ?: return

            // 1. Background Broadcast notification check (fires without opening the app)
            val newest = company.broadcasts.firstOrNull()
            if (newest != null && newest.id != prefs.lastSeenBroadcastId) {
                val shouldNotify = prefs.lastSeenBroadcastId.isNotBlank()
                repo.saveState(prefs.copy(lastSeenBroadcastId = newest.id))
                if (shouldNotify) {
                    postBroadcastNotification(
                        applicationContext,
                        "${company.name} Broadcast",
                        "${newest.text} — ${newest.by}"
                    )
                }
            }

            // 2. Background Geo-Fence auto entry/exit check
            val activeToken = cachedIdToken.ifBlank { token }
            val location = freshLocation ?: getBestLastKnownLocation()
            if (location != null) {
                evaluateBackgroundGeoFence(
                    company = company,
                    authUid = prefs.authUid,
                    userPhone = prefs.userProfile.phone,
                    idToken = activeToken,
                    location = location
                )
            }
        } catch (_: Exception) {
        } finally {
            isSyncTickRunning = false
        }
    }

    private suspend fun obtainValidIdToken(refreshToken: String): String? {
        val now = System.currentTimeMillis()
        if (cachedIdToken.isNotBlank() && (now - cachedTokenAtMs) < 40 * 60_000L) {
            return cachedIdToken
        }
        return when (val res = FirebaseRestClient.refreshIdToken(refreshToken)) {
            is FirebaseAuthResult.Success -> {
                cachedIdToken = res.idToken
                cachedTokenAtMs = now
                res.idToken
            }
            else -> null
        }
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(): Location? {
        if (!hasLocationPermission(applicationContext)) return null
        val lm = getSystemService(LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            // Accept fixes up to 10 minutes old in background
            if (System.currentTimeMillis() - loc.time > 10 * 60_000L) continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        return best
    }

    private suspend fun evaluateBackgroundGeoFence(
        company: Company,
        authUid: String,
        userPhone: String,
        idToken: String,
        location: Location
    ) {
        val phoneNorm = normalizeMobileDigits(userPhone)
        val selfStaff = company.staff.find { st ->
            (st.uid.isNotBlank() && st.uid == authUid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
        } ?: return
        if (!selfStaff.geoEnabled) return

        val geo = company.geoFence
        val dist = distanceMeters(location.latitude, location.longitude, geo.lat, geo.lng).roundToInt()
        val inside = dist <= geo.radiusMeters
        val today = getTodayIso()
        val rec = company.attendance[today]?.get(selfStaff.id)
        val now = getNowTime()

        if (inside && rec?.status.isNullOrBlank()) {
            val currDay = company.attendance[today].orEmpty().toMutableMap()
            val prev = currDay[selfStaff.id] ?: AttendanceRecord()
            currDay[selfStaff.id] = prev.copy(
                status = "P",
                entryTime = prev.entryTime.ifBlank { now },
                note = prev.note.ifBlank { "Auto Background GPS ($dist m)" },
                by = "GeoFence BG",
                time = now
            )
            val log = AuditLogEntry(
                id = "geo_bg_${System.currentTimeMillis()}",
                action = "GEO_ENTRY",
                target = selfStaff.name,
                actor = "GPS Background",
                date = formatDateDisplay(today),
                time = now,
                note = "Background GPS ${dist}m within ${geo.radiusMeters}m → Auto P"
            )
            val updated = company.copy(
                geoFence = company.geoFence.copy(insideSite = true),
                attendance = company.attendance + (today to currDay),
                logs = listOf(log) + company.logs
            )
            val res = FirebaseRestClient.pushCompanySnapshot(
                companyId = updated.id,
                idToken = idToken,
                payloadJson = StateJsonCodec.encodeCompaniesJsonPretty(listOf(updated)),
                creatorUid = updated.creatorUid,
                name = updated.name
            )
            if (res is CloudSyncResult.Success) {
                postBroadcastNotification(
                    applicationContext,
                    "Geo-Fence Entry Recorded",
                    "${selfStaff.name} marked Present at $now (${dist}m from ${company.name})."
                )
                sendDiscordGeoAlert(
                    updated,
                    "📍 **GEO_ENTRY (BG)**: ${selfStaff.name} marked Present at $now (${dist}m from ${company.name})."
                )
            }
        } else if (!inside && rec?.status == "P" && rec.entryTime.isNotBlank() && rec.exitTime.isBlank() && dist > (geo.radiusMeters * 1.6).roundToInt()) {
            val currDay = company.attendance[today].orEmpty().toMutableMap()
            currDay[selfStaff.id] = rec.copy(exitTime = now, time = now)
            val log = AuditLogEntry(
                id = "geox_bg_${System.currentTimeMillis()}",
                action = "GEO_EXIT",
                target = selfStaff.name,
                actor = "GPS Background",
                date = formatDateDisplay(today),
                time = now,
                note = "Background GPS left plant (${dist}m > ${geo.radiusMeters}m) → Exit $now"
            )
            val updated = company.copy(
                geoFence = company.geoFence.copy(insideSite = false),
                attendance = company.attendance + (today to currDay),
                logs = listOf(log) + company.logs
            )
            val res = FirebaseRestClient.pushCompanySnapshot(
                companyId = updated.id,
                idToken = idToken,
                payloadJson = StateJsonCodec.encodeCompaniesJsonPretty(listOf(updated)),
                creatorUid = updated.creatorUid,
                name = updated.name
            )
            if (res is CloudSyncResult.Success) {
                postBroadcastNotification(
                    applicationContext,
                    "Geo-Fence Exit Recorded",
                    "${selfStaff.name} exited ${company.name} at $now (${dist}m away)."
                )
                sendDiscordGeoAlert(
                    updated,
                    "🚪 **GEO_EXIT (BG)**: ${selfStaff.name} exited ${company.name} at $now (${dist}m)."
                )
            }
        }
    }

    private fun sendDiscordGeoAlert(company: Company, message: String) {
        val cfg = company.discordWebhook
        if (!cfg.enabled || !cfg.notifyGeoFence || cfg.webhookUrl.isBlank()) return
        val url = cfg.webhookUrl.trim()
        if (!url.startsWith("https://discord.com/api/webhooks/") &&
            !url.startsWith("https://discordapp.com/api/webhooks/")
        ) return
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 8_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val body = JSONObject().put("content", message.take(1900)).toString()
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            runCatching { conn.responseCode }
        } catch (_: Exception) {
        } finally {
            conn?.disconnect()
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 4201
    }
}
