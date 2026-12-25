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
import com.example.service.BackgroundSyncService
import com.example.service.GeoFenceReceiver
import java.util.concurrent.atomic.AtomicBoolean

const val BROADCAST_CHANNEL_ID = "factory_hazri_broadcasts"
const val BACKGROUND_SERVICE_CHANNEL_ID = "factory_hazri_background"
const val ACTION_GEO_PROXIMITY = "com.example.action.GEO_PROXIMITY"
const val ACTION_GEO_PERIODIC_CHECK = "com.example.action.GEO_PERIODIC_CHECK"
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

fun startBackgroundSyncService(context: Context) {
    try {
        ensureNotificationChannel(context)
        schedulePeriodicGeoAlarm(context)
        val intent = Intent(context, BackgroundSyncService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(context, intent)
        } else {
            context.startService(intent)
        }
    } catch (_: Exception) {
    }
}

fun stopBackgroundSyncService(context: Context) {
    try {
        cancelGeoProximityAlert(context)
        cancelPeriodicGeoAlarm(context)
        context.stopService(Intent(context, BackgroundSyncService::class.java))
    } catch (_: Exception) {
    }
}

private fun geoProximityPendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, GeoFenceReceiver::class.java).apply {
        action = ACTION_GEO_PROXIMITY
    }
    // FLAG_MUTABLE is required on Android 12+ so LocationManager can attach KEY_PROXIMITY_ENTERING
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
    val safeRadius = radiusMeters.coerceIn(75, 5000).toFloat()
    val sig = "${"%.5f".format(java.util.Locale.ENGLISH, lat)},${"%.5f".format(java.util.Locale.ENGLISH, lng)},${safeRadius.toInt()}"
    val prefs = context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE)
    if (!force && prefs.getString("sig", "") == sig) return
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val pi = geoProximityPendingIntent(context)
        runCatching { lm.removeProximityAlert(pi) }
        lm.addProximityAlert(lat, lng, safeRadius, -1L, pi)
        prefs.edit()
            .putString("sig", sig)
            .putLong("registeredAt", System.currentTimeMillis())
            .apply()
    } catch (_: Exception) {
    }
}

@SuppressLint("MissingPermission")
fun cancelGeoProximityAlert(context: Context) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        runCatching { lm.removeProximityAlert(geoProximityPendingIntent(context)) }
        context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE).edit().clear().apply()
    } catch (_: Exception) {
    }
}

fun schedulePeriodicGeoAlarm(context: Context, delayMs: Long = 10 * 60_000L) {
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

/**
 * Low-battery single-shot balanced location check:
 * 1. Returns any recent (< 3 min) lastKnownLocation immediately.
 * 2. Otherwise asks NETWORK_PROVIDER first (fast indoors, very low battery), falling back to GPS_PROVIDER.
 * 3. Immediately unregisters after one fix or timeout — never holds the GPS radio open continuously.
 */
@SuppressLint("MissingPermission")
fun fetchSingleBalancedLocation(
    context: Context,
    timeoutMs: Long = 10_000L,
    onResult: (Location?) -> Unit
) {
    if (!hasLocationPermission(context)) {
        onResult(null)
        return
    }
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (lm == null) {
        onResult(null)
        return
    }
    val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
    var recentBest: Location? = null
    for (p in providers) {
        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
        val ageMs = System.currentTimeMillis() - loc.time
        if (ageMs < 3 * 60_000L) {
            if (recentBest == null || loc.accuracy < recentBest.accuracy) {
                recentBest = loc
            }
        }
    }
    if (recentBest != null && recentBest.accuracy <= 120f) {
        onResult(recentBest)
        return
    }

    val chosenProvider = when {
        providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
        providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
        else -> null
    }
    if (chosenProvider == null) {
        onResult(recentBest)
        return
    }

    val delivered = AtomicBoolean(false)
    val mainHandler = Handler(Looper.getMainLooper())

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val cancellation = android.os.CancellationSignal()
        mainHandler.postDelayed({
            if (delivered.compareAndSet(false, true)) {
                runCatching { cancellation.cancel() }
                onResult(recentBest)
            }
        }, timeoutMs)
        try {
            lm.getCurrentLocation(
                chosenProvider,
                cancellation,
                ContextCompat.getMainExecutor(context)
            ) { loc ->
                if (delivered.compareAndSet(false, true)) {
                    onResult(loc ?: recentBest)
                }
            }
        } catch (_: Exception) {
            if (delivered.compareAndSet(false, true)) onResult(recentBest)
        }
        return
    }

    val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (delivered.compareAndSet(false, true)) {
                runCatching { lm.removeUpdates(this) }
                onResult(location)
            }
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }
    mainHandler.post {
        try {
            lm.requestLocationUpdates(chosenProvider, 0L, 0f, listener, Looper.getMainLooper())
            mainHandler.postDelayed({
                if (delivered.compareAndSet(false, true)) {
                    runCatching { lm.removeUpdates(listener) }
                    onResult(recentBest)
                }
            }, timeoutMs)
        } catch (_: Exception) {
            if (delivered.compareAndSet(false, true)) onResult(recentBest)
        }
    }
}

fun getLastGeoTriggerSummary(context: Context): String {
    val prefs = context.getSharedPreferences(PREF_GEO_KEY, Context.MODE_PRIVATE)
    val sig = prefs.getString("sig", "").orEmpty()
    val lastCheck = prefs.getString("lastCheck", "").orEmpty()
    return buildString {
        append(if (sig.isNotBlank()) "OS Geofence: Active" else "OS Geofence: Waiting for site")
        if (lastCheck.isNotBlank()) append(" • Last check: $lastCheck")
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
            providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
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
                onError("GPS is turned off. Enable Location Services on your phone.")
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
                    onError("GPS disabled. Please turn on Location.")
                }
            }
        }

        lm.requestLocationUpdates(activeProvider, 0L, 0f, listener, Looper.getMainLooper())
        android.os.Handler(Looper.getMainLooper()).postDelayed({
            if (!delivered) {
                delivered = true
                runCatching { lm.removeUpdates(listener) }
                if (best != null) {
                    val lat = "%.6f".format(java.util.Locale.ENGLISH, best.latitude).toDouble()
                    val lng = "%.6f".format(java.util.Locale.ENGLISH, best.longitude).toDouble()
                    onResult(lat, lng)
                } else {
                    onError("Unable to get GPS fix. Move outdoors or enter coordinates manually.")
                }
            }
        }, 7000L)
    } catch (e: Exception) {
        onError("GPS error: ${e.message ?: "Unavailable"}")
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
            "Background Geo & Alert Sync",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps live geo-fence attendance and instant broadcasts active in the background"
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
