package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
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
import com.example.util.ACTION_GEO_PERIODIC_CHECK
import com.example.util.ACTION_GEO_PROXIMITY
import com.example.util.cancelGeoProximityAlert
import com.example.util.cancelPeriodicGeoAlarm
import com.example.util.distanceMeters
import com.example.util.fetchSingleBalancedLocation
import com.example.util.postBroadcastNotification
import com.example.util.recordGeoCheckSummary
import com.example.util.registerGeoProximityAlert
import com.example.util.schedulePeriodicGeoAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * Shared low-battery background engine invoked by:
 * 1. OS LocationManager proximity alert (instant hardware/OS geofence enter/exit)
 * 2. Doze-safe AlarmManager.setAndAllowWhileIdle every 10 minutes (fallback + broadcast alerts)
 * 3. Zero-battery PASSIVE_PROVIDER updates inside BackgroundSyncService
 */
object GeoFenceEngine {

    suspend fun runBackgroundCheck(
        appCtx: Context,
        triggerSource: String,
        hintLocation: Location? = null,
        proximityEntering: Boolean? = null
    ) {
        if (!NetworkMonitor.isOnline(appCtx)) {
            recordGeoCheckSummary(appCtx, "Offline (${getNowTime()})")
            return
        }
        val repo = FactoryHazriRepository(
            FactoryHazriDatabase.getInstance(appCtx).appStateDao()
        )
        val prefs = repo.loadOrSeed()
        val refresh = prefs.authRefreshToken
        val compId = prefs.lastCompanyId
        if (refresh.isBlank() || compId.isBlank()) {
            cancelGeoProximityAlert(appCtx)
            cancelPeriodicGeoAlarm(appCtx)
            return
        }

        val authRes = FirebaseRestClient.refreshIdToken(refresh)
        val idToken = (authRes as? FirebaseAuthResult.Success)?.idToken ?: return

        val pullRes = FirebaseRestClient.pullCompanySnapshot(compId, idToken)
        val rawJson = (pullRes as? CloudSyncResult.DataLoaded)?.payloadJson ?: return
        val company = StateJsonCodec.decodeCompaniesJson(rawJson)?.firstOrNull() ?: return

        // Keep OS geofence registered to latest live coordinates
        registerGeoProximityAlert(
            appCtx,
            company.geoFence.lat,
            company.geoFence.lng,
            company.geoFence.radiusMeters
        )

        // 1. Check Broadcast messages (so alerts arrive even if foreground service was killed)
        val newest = company.broadcasts.firstOrNull()
        if (newest != null && newest.id != prefs.lastSeenBroadcastId) {
            val shouldNotify = prefs.lastSeenBroadcastId.isNotBlank()
            repo.saveState(prefs.copy(lastSeenBroadcastId = newest.id))
            if (shouldNotify) {
                postBroadcastNotification(
                    appCtx,
                    "${company.name} Broadcast",
                    "${newest.text} — ${newest.by}"
                )
            }
        }

        // 2. Determine location (never keeps GPS running continuously)
        val location = hintLocation ?: suspendCancellableCoroutine<Location?> { cont ->
            fetchSingleBalancedLocation(appCtx, timeoutMs = 10_000L) { loc ->
                if (cont.isActive) cont.resume(loc)
            }
        }

        val now = getNowTime()
        if (location == null) {
            recordGeoCheckSummary(appCtx, "$triggerSource no fix ($now)")
            return
        }

        val geo = company.geoFence
        val dist = distanceMeters(location.latitude, location.longitude, geo.lat, geo.lng).roundToInt()
        recordGeoCheckSummary(appCtx, "$triggerSource ${dist}m ($now)")

        evaluateAndSync(
            appCtx = appCtx,
            company = company,
            authUid = prefs.authUid,
            userPhone = prefs.userProfile.phone,
            idToken = idToken,
            distMeters = dist,
            triggerSource = triggerSource,
            proximityEntering = proximityEntering
        )
    }

    suspend fun evaluateAndSync(
        appCtx: Context,
        company: Company,
        authUid: String,
        userPhone: String,
        idToken: String,
        distMeters: Int,
        triggerSource: String,
        proximityEntering: Boolean? = null
    ) {
        val phoneNorm = normalizeMobileDigits(userPhone)
        val selfStaff = company.staff.find { st ->
            (st.uid.isNotBlank() && st.uid == authUid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
        } ?: return
        if (!selfStaff.geoEnabled) return

        val geo = company.geoFence
        val inside = distMeters <= geo.radiusMeters
        val confirmedOutside = distMeters > (geo.radiusMeters * 1.5).roundToInt()
        val today = getTodayIso()
        val rec = company.attendance[today]?.get(selfStaff.id)
        val now = getNowTime()

        if ((inside || proximityEntering == true) && inside && rec?.status.isNullOrBlank()) {
            val currDay = company.attendance[today].orEmpty().toMutableMap()
            val prev = currDay[selfStaff.id] ?: AttendanceRecord()
            currDay[selfStaff.id] = prev.copy(
                status = "P",
                entryTime = prev.entryTime.ifBlank { now },
                note = prev.note.ifBlank { "Auto $triggerSource (${distMeters}m)" },
                by = "GeoFence BG",
                time = now
            )
            val log = AuditLogEntry(
                id = "geo_bg_${System.currentTimeMillis()}",
                action = "GEO_ENTRY",
                target = selfStaff.name,
                actor = triggerSource,
                date = formatDateDisplay(today),
                time = now,
                note = "$triggerSource ${distMeters}m within ${geo.radiusMeters}m → Auto P"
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
                    appCtx,
                    "Geo-Fence Entry Recorded",
                    "${selfStaff.name} marked Present at $now (${distMeters}m from ${company.name})."
                )
                sendDiscordGeoLog(
                    updated,
                    "📍 **GEO_ENTRY**: ${selfStaff.name} marked Present at $now (${distMeters}m from ${company.name}) via $triggerSource."
                )
            }
        } else if (
            (confirmedOutside || (proximityEntering == false && !inside)) &&
            rec?.status == "P" &&
            rec.entryTime.isNotBlank() &&
            rec.exitTime.isBlank()
        ) {
            val currDay = company.attendance[today].orEmpty().toMutableMap()
            currDay[selfStaff.id] = rec.copy(exitTime = now, time = now)
            val log = AuditLogEntry(
                id = "geox_bg_${System.currentTimeMillis()}",
                action = "GEO_EXIT",
                target = selfStaff.name,
                actor = triggerSource,
                date = formatDateDisplay(today),
                time = now,
                note = "$triggerSource left plant (${distMeters}m > ${geo.radiusMeters}m) → Exit $now"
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
                    appCtx,
                    "Geo-Fence Exit Recorded",
                    "${selfStaff.name} exited ${company.name} at $now (${distMeters}m away) via $triggerSource."
                )
                sendDiscordGeoLog(
                    updated,
                    "🚪 **GEO_EXIT**: ${selfStaff.name} exited ${company.name} at $now (${distMeters}m) via $triggerSource."
                )
            }
        }
    }

    private fun sendDiscordGeoLog(company: Company, message: String) {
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
            val bodyObj = if (cfg.logsUseEmbed) {
                JSONObject().put(
                    "embeds",
                    JSONArray().put(
                        JSONObject()
                            .put("title", "Geo-Fence Event")
                            .put("description", message.take(1900))
                            .put("color", 0x2563EB)
                            .put("footer", JSONObject().put("text", company.name))
                    )
                )
            } else {
                JSONObject().put("content", message.take(1900))
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(bodyObj.toString()) }
            runCatching { conn.responseCode }
        } catch (_: Exception) {
        } finally {
            conn?.disconnect()
        }
    }
}

/**
 * Receives OS Proximity Alert enter/exit broadcasts AND Doze-safe 10-minute periodic alarms.
 * Runs cleanly without requiring continuous GPS polling.
 */
class GeoFenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_GEO_PROXIMITY && action != ACTION_GEO_PERIODIC_CHECK) return

        val appCtx = context.applicationContext
        val entering: Boolean? = if (action == ACTION_GEO_PROXIMITY &&
            intent.hasExtra(LocationManager.KEY_PROXIMITY_ENTERING)
        ) {
            intent.getBooleanExtra(LocationManager.KEY_PROXIMITY_ENTERING, false)
        } else null

        if (action == ACTION_GEO_PERIODIC_CHECK) {
            // Re-arm next Doze-safe check immediately
            schedulePeriodicGeoAlarm(appCtx, delayMs = 10 * 60_000L)
        }

        val pendingResult = goAsync()
        val label = if (action == ACTION_GEO_PROXIMITY) {
            if (entering == true) "OS Geo Enter" else "OS Geo Exit"
        } else {
            "BG Alarm"
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                GeoFenceEngine.runBackgroundCheck(
                    appCtx = appCtx,
                    triggerSource = label,
                    proximityEntering = entering
                )
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
