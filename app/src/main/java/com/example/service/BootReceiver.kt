package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.FactoryHazriDatabase
import com.example.data.FactoryHazriRepository
import com.example.util.schedulePeriodicGeoAlarm
import com.example.util.startBackgroundSyncService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restarts BackgroundSyncService and periodic geo alarm automatically after phone reboot or app update
 * when the user is signed in with an active company.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) return

        val pendingResult = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = FactoryHazriRepository(
                    FactoryHazriDatabase.getInstance(appCtx).appStateDao()
                )
                val prefs = repo.loadOrSeed()
                if (prefs.authRefreshToken.isNotBlank() && prefs.lastCompanyId.isNotBlank()) {
                    schedulePeriodicGeoAlarm(appCtx)
                    startBackgroundSyncService(appCtx)
                }
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
