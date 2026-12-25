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
import com.example.data.CloudSyncResult
import com.example.data.FactoryHazriDatabase
import com.example.data.FactoryHazriRepository
import com.example.data.FirebaseAuthResult
import com.example.data.FirebaseRestClient
import com.example.data.NetworkMonitor
import com.example.data.StateJsonCodec
import com.example.util.BACKGROUND_SERVICE_CHANNEL_ID
import com.example.util.cancelGeoProximityAlert
import com.example.util.cancelPeriodicGeoAlarm
import com.example.util.distanceMeters
import com.example.util.ensureNotificationChannel
import com.example.util.hasLocationPermission
import com.example.util.postBroadcastNotification
import com.example.util.registerGeoProximityAlert
import com.example.util.schedulePeriodicGeoAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Low-battery background sync service:
 * - Broadcast messages polled live every 60s when online.
 * - Geo-Fence uses ZERO-battery PASSIVE_PROVIDER + OS addProximityAlert + Doze-safe 10m AlarmManager.
 * - Continuous GPS polling is removed so battery stays cool while triggers fire reliably.
 */
class BackgroundSyncService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null
    private var passiveListener: LocationListener? = null
    private var locationManager: LocationManager? = null

    @Volatile private var cachedIdToken: String = ""
    @Volatile private var cachedTokenAtMs: Long = 0L
    @Volatile private var isSyncTickRunning: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel(this)
        promoteToForeground()
        schedulePeriodicGeoAlarm(applicationContext)
        registerPassiveListener()
        startSyncLoop()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        schedulePeriodicGeoAlarm(applicationContext)
        if (passiveListener == null) registerPassiveListener()
        if (loopJob == null || loopJob?.isActive != true) startSyncLoop()
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterPassiveListener()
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
                .setContentText("Low-battery geo-fence & live broadcast alerts active")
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
        }
    }

    @SuppressLint("MissingPermission")
    private fun registerPassiveListener() {
        if (!hasLocationPermission(this)) return
        if (passiveListener != null) return
        try {
            val lm = getSystemService(LOCATION_SERVICE) as LocationManager
            locationManager = lm
            if (!lm.isProviderEnabled(LocationManager.PASSIVE_PROVIDER)) return
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    // Only process fresh fixes opportunistically delivered by the OS/other apps
                    scope.launch { runSyncTick(passiveLocation = location) }
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            passiveListener = listener
            lm.requestLocationUpdates(
                LocationManager.PASSIVE_PROVIDER,
                30_000L,
                25f,
                listener,
                Looper.getMainLooper()
            )
        } catch (_: Exception) {
            passiveListener = null
        }
    }

    private fun unregisterPassiveListener() {
        val listener = passiveListener ?: return
        runCatching { locationManager?.removeUpdates(listener) }
        passiveListener = null
    }

    private fun startSyncLoop() {
        loopJob?.cancel()
        loopJob = scope.launch {
            delay(3_000L)
            while (isActive) {
                runSyncTick(passiveLocation = null)
                delay(60_000L)
            }
        }
    }

    private suspend fun runSyncTick(passiveLocation: Location?) {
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
                cancelGeoProximityAlert(applicationContext)
                cancelPeriodicGeoAlarm(applicationContext)
                stopSelf()
                return
            }

            val token = obtainValidIdToken(refresh) ?: return

            var pullRes = FirebaseRestClient.pullCompanySnapshot(compId, token)
            if (pullRes is CloudSyncResult.Error &&
                (pullRes.message.contains("401") || pullRes.message.contains("UNAUTHENTICATED", true))
            ) {
                cachedIdToken = ""
                val refreshedToken = obtainValidIdToken(refresh) ?: return
                pullRes = FirebaseRestClient.pullCompanySnapshot(compId, refreshedToken)
            }
            val rawJson = (pullRes as? CloudSyncResult.DataLoaded)?.payloadJson ?: return
            val company = StateJsonCodec.decodeCompaniesJson(rawJson)?.firstOrNull() ?: return

            // Keep OS hardware/system proximity alert synced with latest live plant coordinates
            registerGeoProximityAlert(
                applicationContext,
                company.geoFence.lat,
                company.geoFence.lng,
                company.geoFence.radiusMeters
            )

            // 1. Live Broadcast notification check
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

            // 2. If OS passively handed us a location fix, evaluate it immediately at 0 extra battery cost
            if (passiveLocation != null) {
                val activeToken = cachedIdToken.ifBlank { token }
                val dist = distanceMeters(
                    passiveLocation.latitude,
                    passiveLocation.longitude,
                    company.geoFence.lat,
                    company.geoFence.lng
                ).roundToInt()
                GeoFenceEngine.evaluateAndSync(
                    appCtx = applicationContext,
                    company = company,
                    authUid = prefs.authUid,
                    userPhone = prefs.userProfile.phone,
                    idToken = activeToken,
                    distMeters = dist,
                    triggerSource = "Passive Fix"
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

    companion object {
        private const val NOTIFICATION_ID = 4201
    }
}
