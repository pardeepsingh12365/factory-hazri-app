package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.service.GeoFenceReceiver
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import java.util.concurrent.atomic.AtomicBoolean

const val BROADCAST_CHANNEL_ID = "factory_hazri_broadcasts"
const val BACKGROUND_SERVICE_CHANNEL_ID = "factory_hazri_background"
const val ACTION_GEO_PROXIMITY = "com.example.action.GEO_PROXIMITY"
const val ACTION_GEO_PERIODIC_CHECK = "com.example.action.GEO_PERIODIC_CHECK"
private const val GEOFENCE_REQUEST_ID = "factory_hazri_site"
private const val REQ_GEO_PROXIMITY = 6101
private const val REQ_GEO_PERIODIC = 6102
private const val PREF_GEO_KEY = "hazari_geo_alert_state"

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

fun hasBackgroundLocationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        hasLocationPermission(context)
    }
}

fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

/**
 * Starts event-driven background monitoring WITHOUT any 24/7 location foreground service!
 * - Geofencing is offloaded to Google Play Services (zero persistent location notification/icon).
 * - Broadcasts are polled lightly every 15 minutes via Doze-safe AlarmManager (HTTP only).
 */
fun startBackgroundSyncService(context: Context) {
    try {
        ensureNotificationChannel(context)
        schedulePeriodicGeoAlarm(context, delayMs = 15 * 60_000L)
        // Re-register cached geofence coordinates if available
        val prefs = context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE)
        val lat = prefs.getString("lat", null)?.toDoubleOrNull()
        val lng = prefs.getString("lng", null)?.toDoubleOrNull()
        val rad = prefs.getInt("radius", 150)
        if (lat != null && lng != null && (lat != 0.0 || lng != 0.0)) {
            registerGeoProximityAlert(context, lat, lng, rad, force = false)
        }
    } catch (_: Exception) {
    }
}

fun stopBackgroundSyncService(context: Context) {
    try {
        cancelGeoProximityAlert(context)
        cancelPeriodicGeoAlarm(context)
    } catch (_: Exception) {
    }
}

private fun geoProximityPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, GeoFenceReceiver::class.java).apply {
        action = ACTION_GEO_PROXIMITY
    }
    // FLAG_MUTABLE is required on Android 12+ so Play Services / LocationManager can fill event extras
    val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    } else {
        PendingIntent.FLAG_UPDATE_CURRENT
    }
    return PendingIntent.getBroadcast(context, REQ_GEO_PROXIMITY, intent, flags)
}

private fun geoPeriodicPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, GeoFenceReceiver::class.java).apply {
        action = ACTION_GEO_PERIODIC_CHECK
    }
    return PendingIntent.getBroadcast(
        context,
        REQ_GEO_PERIODIC,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

/**
 * Registers the factory boundary directly with Google Play Services GeofencingClient
 * (same ultra-low-battery fused cell+Wi-Fi+motion geofencing used by Google Maps & Reminders).
 * Falls back to OS LocationManager.addProximityAlert only if Play Services is unavailable.
 */
@SuppressLint("MissingPermission")
fun registerGeoProximityAlert(
    context: Context,
    lat: Double,
    lng: Double,
    radiusMeters: Int,
    force: Boolean = false
) {
    if (!hasLocationPermission(context)) return
    if (lat == 0.0 && lng == 0.0) return
    val safeRadius = radiusMeters.coerceIn(100, 5000).toFloat()
    val sig = "${"%.5f".format(java.util.Locale.ENGLISH, lat)},${"%.5f".format(java.util.Locale.ENGLISH, lng)},${safeRadius.toInt()}"
    val prefs = context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE)
    if (!force && prefs.getString("sig", "") == sig && prefs.getString("engine", "") == "PlayGeofence") {
        return
    }

    prefs.edit()
        .putString("lat", lat.toString())
        .putString("lng", lng.toString())
        .putInt("radius", safeRadius.toInt())
        .apply()

    val appCtx = context.applicationContext
    val pi = geoProximityPendingIntent(appCtx)

    try {
        val geofencingClient = LocationServices.getGeofencingClient(appCtx)
        val geofence = Geofence.Builder()
            .setRequestId(GEOFENCE_REQUEST_ID)
            .setCircularRegion(lat, lng, safeRadius)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .setTransitionTypes(
                Geofence.GEOFENCE_TRANSITION_ENTER or
                    Geofence.GEOFENCE_TRANSITION_DWELL or
                    Geofence.GEOFENCE_TRANSITION_EXIT
            )
            .setLoiteringDelay(60_000) // Confirm dwell inside site for 1 min
            .setNotificationResponsiveness(5_000) // Low-latency trigger hint (5s)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(
                GeofencingRequest.INITIAL_TRIGGER_ENTER or
                    GeofencingRequest.INITIAL_TRIGGER_DWELL
            )
            .addGeofence(geofence)
            .build()

        geofencingClient.removeGeofences(listOf(GEOFENCE_REQUEST_ID))
            .addOnCompleteListener {
                geofencingClient.addGeofences(request, pi)
                    .addOnSuccessListener {
                        prefs.edit()
                            .putString("sig", sig)
                            .putString("engine", "PlayGeofence")
                            .putLong("registeredAt", System.currentTimeMillis())
                            .apply()
                    }
                    .addOnFailureListener {
                        registerLegacyProximityFallback(appCtx, lat, lng, safeRadius, sig, pi)
                    }
            }
    } catch (_: Exception) {
        registerLegacyProximityFallback(appCtx, lat, lng, safeRadius, sig, pi)
    }
}

@SuppressLint("MissingPermission")
private fun registerLegacyProximityFallback(
    context: Context,
    lat: Double,
    lng: Double,
    radiusMeters: Float,
    sig: String,
    pi: PendingIntent
) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        runCatching { lm.removeProximityAlert(pi) }
        lm.addProximityAlert(lat, lng, radiusMeters, -1L, pi)
        context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE).edit()
            .putString("sig", sig)
            .putString("engine", "OSProximity")
            .putLong("registeredAt", System.currentTimeMillis())
            .apply()
    } catch (_: Exception) {
    }
}

@SuppressLint("MissingPermission")
fun cancelGeoProximityAlert(context: Context) {
    val appCtx = context.applicationContext
    try {
        val pi = geoProximityPendingIntent(appCtx)
        runCatching { LocationServices.getGeofencingClient(appCtx).removeGeofences(listOf(GEOFENCE_REQUEST_ID)) }
        runCatching {
            val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            lm.removeProximityAlert(pi)
        }
        appCtx.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE).edit().clear().apply()
    } catch (_: Exception) {
    }
}

fun schedulePeriodicGeoAlarm(context: Context, delayMs: Long = 15 * 60_000L) {
    try {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = geoPeriodicPendingIntent(context)
        val triggerAt = System.currentTimeMillis() + delayMs
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.set(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    } catch (_: Exception) {
    }
}

fun cancelPeriodicGeoAlarm(context: Context) {
    try {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(geoPeriodicPendingIntent(context))
    } catch (_: Exception) {
    }
}

fun getLastGeoTriggerSummary(context: Context): String {
    val prefs = context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE)
    val engine = prefs.getString("engine", "").orEmpty()
    val sig = prefs.getString("sig", "").orEmpty()
    val lastCheck = prefs.getString("lastCheck", "").orEmpty()
    return buildString {
        append(
            when {
                engine == "PlayGeofence" && sig.isNotBlank() -> "Google Play Geofence: Active (Idle 0%)"
                sig.isNotBlank() -> "OS Geofence: Active"
                else -> "Geofence: Waiting for site coordinates"
            }
        )
        if (lastCheck.isNotBlank()) append("\nLast event: $lastCheck")
    }
}

fun recordGeoCheckSummary(context: Context, note: String) {
    context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE)
        .edit()
        .putString("lastCheck", note)
        .apply()
}

fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
    val results = FloatArray(1)
    Location.distanceBetween(lat1, lng1, lat2, lng2, results)
    return results[0]
}

@SuppressLint("MissingPermission")
fun readCurrentGpsLocation(
    context: Context,
    onResult: (lat: Double, lng: Double) -> Unit,
    onError: (String) -> Unit
) {
    if (!hasLocationPermission(context)) {
        onError("Location permission required. Please allow Location access.")
        return
    }
    try {
        // Use Play Services FusedLocationProvider first for fast, accurate one-shot fix
        val fused = LocationServices.getFusedLocationProviderClient(context)
        val delivered = AtomicBoolean(false)
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.postDelayed({
            if (delivered.compareAndSet(false, true)) {
                readLegacySingleLocation(context, onResult, onError)
            }
        }, 4_000L)

        fused.getCurrentLocation(
            com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            null
        ).addOnSuccessListener { loc ->
            if (loc != null && delivered.compareAndSet(false, true)) {
                val lat = "%.6f".format(java.util.Locale.ENGLISH, loc.latitude).toDouble()
                val lng = "%.6f".format(java.util.Locale.ENGLISH, loc.longitude).toDouble()
                onResult(lat, lng)
            }
        }.addOnFailureListener {
            if (delivered.compareAndSet(false, true)) {
                readLegacySingleLocation(context, onResult, onError)
            }
        }
    } catch (_: Exception) {
        readLegacySingleLocation(context, onResult, onError)
    }
}

@SuppressLint("MissingPermission")
private fun readLegacySingleLocation(
    context: Context,
    onResult: (lat: Double, lng: Double) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = lm.getProviders(true)
        var best: Location? = null
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        val activeProvider = when {
            providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> null
        }

        if (best != null && (System.currentTimeMillis() - best.time) < 120_000L) {
            val lat = "%.6f".format(java.util.Locale.ENGLISH, best.latitude).toDouble()
            val lng = "%.6f".format(java.util.Locale.ENGLISH, best.longitude).toDouble()
            onResult(lat, lng)
            return
        }

        if (activeProvider == null) {
            if (best != null) {
                val lat = "%.6f".format(java.util.Locale.ENGLISH, best.latitude).toDouble()
                val lng = "%.6f".format(java.util.Locale.ENGLISH, best.longitude).toDouble()
                onResult(lat, lng)
            } else {
                onError("Location is turned off. Enable Location Services on your phone.")
            }
            return
        }

        var delivered = false
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (delivered) return
                delivered = true
                runCatching { lm.removeUpdates(this) }
                val lat = "%.6f".format(java.util.Locale.ENGLISH, location.latitude).toDouble()
                val lng = "%.6f".format(java.util.Locale.ENGLISH, location.longitude).toDouble()
                onResult(lat, lng)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {
                if (!delivered && best == null) {
                    delivered = true
                    onError("Location disabled. Please turn on Location.")
                }
            }
        }

        lm.requestLocationUpdates(activeProvider, 0L, 0f, listener, Looper.getMainLooper())
        Handler(Looper.getMainLooper()).postDelayed({
            if (!delivered) {
                delivered = true
                runCatching { lm.removeUpdates(listener) }
                if (best != null) {
                    val lat = "%.6f".format(java.util.Locale.ENGLISH, best.latitude).toDouble()
                    val lng = "%.6f".format(java.util.Locale.ENGLISH, best.longitude).toDouble()
                    onResult(lat, lng)
                } else {
                    onError("Unable to get location fix. Move outdoors or enter coordinates manually.")
                }
            }
        }, 7000L)
    } catch (e: Exception) {
        onError("Location error: ${e.message ?: "Unavailable"}")
    }
}

fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val broadcastChannel = NotificationChannel(
            BROADCAST_CHANNEL_ID,
            "Factory Hazri Broadcasts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Company broadcasts, shift alerts, geo-fence entry/exit, and approval updates"
            enableVibration(true)
        }
        val bgChannel = NotificationChannel(
            BACKGROUND_SERVICE_CHANNEL_ID,
            "Background Alerts",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Low-priority channel for background alerts"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(broadcastChannel)
        nm.createNotificationChannel(bgChannel)
    }
}

@SuppressLint("MissingPermission")
fun postBroadcastNotification(context: Context, title: String, message: String) {
    if (!hasNotificationPermission(context)) return
    try {
        ensureNotificationChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, BROADCAST_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(context)
            .notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notif)
    } catch (_: Exception) {
    }
}
