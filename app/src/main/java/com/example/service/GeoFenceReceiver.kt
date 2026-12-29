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
import com.example.data.StaffLocation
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
import com.example.util.postBroadcastNotification
import com.example.util.recordGeoCheckSummary
import com.example.util.registerGeoProximityAlert
import com.example.util.schedulePeriodicGeoAlarm
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

/**
 * Event-driven background engine — NO 24/7 foreground location service!
 *
 * 1. Google Play Services GeofencingClient fires ACTION_GEO_PROXIMITY IMMEDIATELY on
 *    ENTER / DWELL / EXIT using fused cell+Wi-Fi+motion sensors (same as Google Maps / Reminders).
 * 2. ACTION_GEO_PERIODIC_CHECK runs a lightweight HTTP-only broadcast check every 15 min
 *    and refreshes the geofence registration if plant coordinates changed — zero GPS polling!
 */
object GeoFenceEngine {

    suspend fun handleBroadcastPollOnly(appCtx: Context) {
        if (!NetworkMonitor.isOnline(appCtx)) return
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

        // Ensure geofence stays registered to latest server plant coordinates (no-op if unchanged)
        registerGeoProximityAlert(
            appCtx,
            company.geoFence.lat,
            company.geoFence.lng,
            company.geoFence.radiusMeters
        )

        // Check Broadcast messages (HTTP only — zero location access)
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
    }

    suspend fun handleGeofenceTransition(
        appCtx: Context,
        triggerSource: String,
        entering: Boolean,
        triggerLocation: Location?
    ) {
        val now = getNowTime()
        if (!NetworkMonitor.isOnline(appCtx)) {
            recordGeoCheckSummary(appCtx, "$triggerSource offline ($now)")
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

        // Re-sync geofence signature without unnecessary remove/re-add churn
        registerGeoProximityAlert(
            appCtx,
            company.geoFence.lat,
            company.geoFence.lng,
            company.geoFence.radiusMeters
        )

        val geo = company.geoFence
        val distMeters: Int? = triggerLocation?.let { loc ->
            distanceMeters(loc.latitude, loc.longitude, geo.lat, geo.lng).roundToInt()
        }
        val distLabel = if (distMeters != null) "${distMeters}m" else "geofence boundary"
        recordGeoCheckSummary(
            appCtx,
            "$triggerSource ${if (entering) "IN" else "OUT"} $distLabel ($now)"
        )

        val phoneNorm = normalizeMobileDigits(prefs.userProfile.phone)
        val selfStaff = company.staff.find { st ->
            (st.uid.isNotBlank() && st.uid == prefs.authUid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
        } ?: return
        if (!selfStaff.geoEnabled) return

        val today = getTodayIso()
        val rec = company.attendance[today]?.get(selfStaff.id)

        val geoStaffLocations = if (triggerLocation != null) {
            val prevLoc = company.staffLocations[selfStaff.id]
            val insideNow = if (distMeters != null) distMeters <= geo.radiusMeters else entering
            company.staffLocations + (selfStaff.id to StaffLocation(
                lat = "%.6f".format(java.util.Locale.ENGLISH, triggerLocation.latitude).toDouble(),
                lng = "%.6f".format(java.util.Locale.ENGLISH, triggerLocation.longitude).toDouble(),
                accuracyMeters = triggerLocation.accuracy.roundToInt(),
                distanceMeters = distMeters ?: -1,
                insideSite = insideNow,
                updatedAtMs = System.currentTimeMillis(),
                updatedTime = now,
                source = "Geofence",
                requestedAtMs = prevLoc?.requestedAtMs ?: 0L
            ))
        } else {
            company.staffLocations
        }

        if (entering && rec?.status.isNullOrBlank()) {
            val currDay = company.attendance[today].orEmpty().toMutableMap()
            val prev = currDay[selfStaff.id] ?: AttendanceRecord()
            currDay[selfStaff.id] = prev.copy(
                status = "P",
                entryTime = prev.entryTime.ifBlank { now },
                note = prev.note.ifBlank { "Auto $triggerSource ($distLabel)" },
                by = "GeoFence",
                time = now
            )
            val log = AuditLogEntry(
                id = "geo_bg_${System.currentTimeMillis()}",
                action = "GEO_ENTRY",
                target = selfStaff.name,
                actor = triggerSource,
                date = formatDateDisplay(today),
                time = now,
                note = "$triggerSource entered ($distLabel / ${geo.radiusMeters}m) → Auto P"
            )
            val updated = company.copy(
                geoFence = company.geoFence.copy(insideSite = true),
                attendance = company.attendance + (today to currDay),
                logs = listOf(log) + company.logs,
                staffLocations = geoStaffLocations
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
                    "${selfStaff.name} marked Present at $now ($distLabel from ${company.name})."
                )
                sendDiscordGeoLog(
                    updated,
                    "📍 **GEO_ENTRY**: ${selfStaff.name} marked Present at $now ($distLabel from ${company.name}) via $triggerSource."
                )
            }
        } else if (
            !entering &&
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
                note = "$triggerSource exited plant ($distLabel) → Exit $now"
            )
            val updated = company.copy(
                geoFence = company.geoFence.copy(insideSite = false),
                attendance = company.attendance + (today to currDay),
                logs = listOf(log) + company.logs,
                staffLocations = geoStaffLocations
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
                    "${selfStaff.name} exited ${company.name} at $now ($distLabel) via $triggerSource."
                )
                sendDiscordGeoLog(
                    updated,
                    "🚪 **GEO_EXIT**: ${selfStaff.name} exited ${company.name} at $now ($distLabel) via $triggerSource."
                )
            }
        } else if (triggerLocation != null) {
            // Still publish fresh field location even when attendance is already marked
            val updated = company.copy(staffLocations = geoStaffLocations)
            FirebaseRestClient.pushCompanySnapshot(
                companyId = updated.id,
                idToken = idToken,
                payloadJson = StateJsonCodec.encodeCompaniesJsonPretty(listOf(updated)),
                creatorUid = updated.creatorUid,
                name = updated.name
            )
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
 * Receives Google Play Services GeofencingClient ENTER/DWELL/EXIT transitions
 * (zero persistent foreground service, instant wake-up even when app is closed)
 * AND lightweight HTTP-only periodic broadcast checks.
 */
class GeoFenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != ACTION_GEO_PROXIMITY && action != ACTION_GEO_PERIODIC_CHECK) return

        val appCtx = context.applicationContext

        if (action == ACTION_GEO_PERIODIC_CHECK) {
            schedulePeriodicGeoAlarm(appCtx, delayMs = 15 * 60_000L)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    GeoFenceEngine.handleBroadcastPollOnly(appCtx)
                } catch (_: Exception) {
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        // Primary: Google Play Services GeofencingEvent
        val geofencingEvent = runCatching { GeofencingEvent.fromIntent(intent) }.getOrNull()
        val transition = geofencingEvent?.takeIf { !it.hasError() }?.geofenceTransition ?: -1
        val entering: Boolean?
        val triggerSource: String
        val triggerLoc: Location?

        when (transition) {
            Geofence.GEOFENCE_TRANSITION_ENTER, Geofence.GEOFENCE_TRANSITION_DWELL -> {
                entering = true
                triggerSource = if (transition == Geofence.GEOFENCE_TRANSITION_DWELL) "Play Geofence Dwell" else "Play Geofence"
                triggerLoc = geofencingEvent?.triggeringLocation
            }
            Geofence.GEOFENCE_TRANSITION_EXIT -> {
                entering = false
                triggerSource = "Play Geofence"
                triggerLoc = geofencingEvent?.triggeringLocation
            }
            else -> {
                // Fallback: OS LocationManager.addProximityAlert
                if (!intent.hasExtra(LocationManager.KEY_PROXIMITY_ENTERING)) return
                entering = intent.getBooleanExtra(LocationManager.KEY_PROXIMITY_ENTERING, false)
                triggerSource = "OS Proximity"
                triggerLoc = null
            }
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                GeoFenceEngine.handleGeofenceTransition(
                    appCtx = appCtx,
                    triggerSource = triggerSource,
                    entering = entering,
                    triggerLocation = triggerLoc
                )
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
