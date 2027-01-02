package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import com.example.data.LivePatchConfig
import com.example.ui.localization.AppCopy
import org.json.JSONObject

object LivePatchStore {
    private const val PREFS_NAME = "factory_hazri_live_patch"
    private const val KEY_PATCH_JSON = "applied_patch_json"

    fun loadAppliedPatch(context: Context): LivePatchConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PATCH_JSON, null).orEmpty()
        if (raw.isBlank()) return LivePatchConfig()
        return runCatching {
            val o = JSONObject(raw)
            LivePatchConfig(
                patchVersion = o.optInt("patchVersion", 0),
                patchName = o.optString("patchName", ""),
                releaseNotes = o.optString("releaseNotes", ""),
                noticeBanner = o.optString("noticeBanner", ""),
                noticeBannerEnabled = o.optBoolean("noticeBannerEnabled", false),
                minAppVersionCode = o.optInt("minAppVersionCode", 0),
                maintenanceMode = o.optBoolean("maintenanceMode", false),
                maintenanceMessage = o.optString("maintenanceMessage", ""),
                taglineOverride = o.optString("taglineOverride", ""),
                builtByOverride = o.optString("builtByOverride", ""),
                supportUrlOverride = o.optString("supportUrlOverride", ""),
                copyOverridesJson = o.optString("copyOverridesJson", ""),
                forceRestart = o.optBoolean("forceRestart", true),
                updatedAt = o.optLong("updatedAt", 0L)
            )
        }.getOrDefault(LivePatchConfig())
    }

    fun toJsonString(patch: LivePatchConfig): String {
        return JSONObject().apply {
            put("patchVersion", patch.patchVersion)
            put("patchName", patch.patchName)
            put("releaseNotes", patch.releaseNotes)
            put("noticeBanner", patch.noticeBanner)
            put("noticeBannerEnabled", patch.noticeBannerEnabled)
            put("minAppVersionCode", patch.minAppVersionCode)
            put("maintenanceMode", patch.maintenanceMode)
            put("maintenanceMessage", patch.maintenanceMessage)
            put("taglineOverride", patch.taglineOverride)
            put("builtByOverride", patch.builtByOverride)
            put("supportUrlOverride", patch.supportUrlOverride)
            put("copyOverridesJson", patch.copyOverridesJson)
            put("forceRestart", patch.forceRestart)
            put("updatedAt", patch.updatedAt)
        }.toString()
    }

    fun saveAppliedPatch(context: Context, patch: LivePatchConfig): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.edit().putString(KEY_PATCH_JSON, toJsonString(patch)).commit()
    }

    fun clearAppliedPatch(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_PATCH_JSON).commit()
    }

    fun applyPatchToCopy(base: AppCopy, patch: LivePatchConfig): AppCopy {
        var result = base
        if (patch.taglineOverride.isNotBlank()) {
            result = result.copy(tagline = patch.taglineOverride.trim())
        }
        if (patch.builtByOverride.isNotBlank()) {
            result = result.copy(builtBy = patch.builtByOverride.trim())
        }
        val rawMap = patch.copyOverridesJson.trim()
        if (rawMap.startsWith("{") && rawMap.endsWith("}")) {
            runCatching {
                val obj = JSONObject(rawMap)
                fun pick(key: String, fallback: String): String {
                    val v = obj.optString(key, "")
                    return if (v.isNotBlank()) v.trim() else fallback
                }
                result = result.copy(
                    appName = pick("appName", result.appName),
                    home = pick("home", result.home),
                    attendance = pick("attendance", result.attendance),
                    dailyHazri = pick("dailyHazri", result.dailyHazri),
                    staffList = pick("staffList", result.staffList),
                    myAttendance = pick("myAttendance", result.myAttendance),
                    reports = pick("reports", result.reports),
                    locations = pick("locations", result.locations),
                    manageWork = pick("manageWork", result.manageWork),
                    broadcast = pick("broadcast", result.broadcast),
                    myApprovals = pick("myApprovals", result.myApprovals),
                    adminsMods = pick("adminsMods", result.adminsMods),
                    auditLogs = pick("auditLogs", result.auditLogs),
                    settings = pick("settings", result.settings),
                    summaryTitle = pick("summaryTitle", result.summaryTitle),
                    mySummaryTitle = pick("mySummaryTitle", result.mySummaryTitle),
                    addStaff = pick("addStaff", result.addStaff),
                    saveStaff = pick("saveStaff", result.saveStaff),
                    salarySlip = pick("salarySlip", result.salarySlip),
                    loginBtn = pick("loginBtn", result.loginBtn),
                    createAccount = pick("createAccount", result.createAccount)
                )
            }
        }
        return result
    }

    fun restartApp(context: Context) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        if (launchIntent != null) {
            val component = launchIntent.component
            val restartIntent = if (component != null) {
                Intent.makeRestartActivityTask(component)
            } else {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            context.startActivity(restartIntent)
        }
        if (context is Activity) {
            context.finish()
        }
        Runtime.getRuntime().exit(0)
    }
}
