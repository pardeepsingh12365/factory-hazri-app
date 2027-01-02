package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

const val DEV_PIN = "2012"
const val DISCORD_URL = "https://discord.gg/YwcpGC77Ya"
private const val OWNER_MOBILE_SHA256 = "228d810502141053fba673d736a0255d2ffaf73514ec87c3ccd4e1377cfc4d48"
private const val OWNER_EMAIL_SHA256 = "dd45a09951144604fef945685d36afde40990a7a871aec15f8ba65bccc2be5d0"

enum class ThemeMode(val id: String) {
    DAY("day"),
    NIGHT("night"),
    SYSTEM("system");

    companion object {
        fun fromId(id: String): ThemeMode = entries.find { it.id == id } ?: SYSTEM
    }
}

enum class AccessRole(val id: String, val displayLabel: String) {
    DEVELOPER("developer", "Developer"),
    ADMIN("admin", "Admin"),
    MODERATOR("moderator", "Moderator"),
    STAFF("staff", "Staff");

    companion object {
        fun fromId(id: String): AccessRole = entries.find { it.id == id } ?: DEVELOPER
    }
}

enum class OnboardingStep(val id: String) {
    AUTH("auth"),
    VERIFY_PROFILE("verify_profile"),
    CREATE_COMPANY("create_company"),
    COMPANY("company"),
    APP("app");

    companion object {
        fun fromId(id: String): OnboardingStep = entries.find { it.id == id } ?: AUTH
    }
}

enum class AppScreen(val route: String) {
    HOME("home"),
    ATTENDANCE("attendance"),
    STAFF("staff"),
    PROFILE("profile"),
    SELF("self"),
    LOCATIONS("locations"),
    REPORTS("reports"),
    WORK("work"),
    BROADCAST("broadcast"),
    APPROVALS("approvals"),
    ADMINS("admins"),
    LOGS("logs"),
    SETTINGS("settings"),
    DISCORD_WEBHOOK("discord_webhook"),
    DEV("dev")
}

data class AppAccount(
    val id: String,
    val name: String,
    val mobile: String,
    val email: String,
    val passwordHash: String,
    val role: String = "Admin"
)

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val role: String = "Staff",
    val companyId: String = "",
    val isOwner: Boolean = false
)

data class FirebaseConfigState(
    val projectId: String = "",
    val apiKey: String = "",
    val collection: String = "users"
)

data class GeoFenceConfig(
    val lat: Double = 28.9942,
    val lng: Double = 77.1276,
    val radiusMeters: Int = 150,
    val insideSite: Boolean = false
)

data class AttendanceTemplate(
    val id: String,
    val name: String,
    val autoPresent: Boolean = false,
    val autoAbsent: Boolean = false,
    val selfieBased: Boolean = false,
    val locationBased: Boolean = true,
    val trackInOut: Boolean = true,
    val allowPreviousDays: Boolean = true,
    val maxBackdatedDays: Int = 3650,
    val shiftStart: String = "09:00",
    val shiftEnd: String = "18:00"
)

data class AdvanceEntry(
    val id: String,
    val date: String,
    val amount: Double,
    val note: String,
    val addedBy: String
)

data class StaffMember(
    val id: String,
    val uid: String = "",
    val name: String,
    val phone: String,
    val role: String,
    val dept: String = "Production",
    val salaryType: String = "salary", // salary | daily | contract
    val salary: Double = 0.0,
    val shiftStart: String = "09:00",
    val shiftEnd: String = "18:00",
    val templateId: String = "",
    val geoEnabled: Boolean = true,
    val selfieRequired: Boolean = false,
    val trackInOut: Boolean = true,
    val advances: List<AdvanceEntry> = emptyList()
)

data class AttendanceRecord(
    val status: String = "", // P | A | D | H | ""
    val ot: Double = 0.0,
    val fine: Double = 0.0,
    val note: String = "",
    val entryTime: String = "",
    val exitTime: String = "",
    val selfiePath: String = "",
    val selfieMode: String = "",
    val by: String = "",
    val time: String = ""
)

data class AdminUser(
    val id: String,
    val uid: String = "",
    val name: String,
    val phone: String,
    val role: String = "Moderator"
)

data class ApprovalRequest(
    val id: String,
    val staffId: String,
    val staffName: String,
    val type: String,
    val amount: String,
    val date: String,
    val note: String,
    val status: String = "Pending"
)

data class AuditLogEntry(
    val id: String,
    val action: String,
    val target: String,
    val actor: String,
    val date: String,
    val time: String,
    val note: String = ""
)

data class ShiftPreset(
    val id: String,
    val name: String,
    val startTime: String = "09:00",
    val endTime: String = "18:00"
)

data class WorkTask(
    val id: String,
    val title: String,
    val note: String = "",
    val date: String = "",
    val createdBy: String = "",
    val isPendingJob: Boolean = false,
    val done: Boolean = false
)

data class AppUpdateInfo(
    val versionCode: Int = 1,
    val versionName: String = "1.0",
    val downloadUrl: String = "",
    val releaseNotes: String = ""
)

enum class LivePatchPhase {
    IDLE,
    CHECKING,
    DOWNLOADING,
    READY_TO_RESTART,
    ERROR
}

data class LivePatchConfig(
    val patchVersion: Int = 0,
    val patchName: String = "",
    val releaseNotes: String = "",
    val noticeBanner: String = "",
    val noticeBannerEnabled: Boolean = false,
    val minAppVersionCode: Int = 0,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val taglineOverride: String = "",
    val builtByOverride: String = "",
    val supportUrlOverride: String = "",
    val copyOverridesJson: String = "",
    val forceRestart: Boolean = true,
    val updatedAt: Long = 0L
)

data class BroadcastMessage(
    val id: String,
    val text: String,
    val by: String,
    val time: String
)

data class DiscordWebhookConfig(
    // Logs Webhook (live event alerts channel)
    val enabled: Boolean = false,
    val webhookUrl: String = "",
    val logsUseEmbed: Boolean = true,
    val notifyAttendance: Boolean = true,
    val notifyGeoFence: Boolean = true,
    val notifyApprovals: Boolean = true,
    val notifyBroadcasts: Boolean = true,
    val notifyStaffChanges: Boolean = false,
    val notifyWorkTasks: Boolean = false,
    val includeActorName: Boolean = true,
    val includeTimestamp: Boolean = true,
    // Report Webhook (daily hazri summary channel — top section)
    val reportEnabled: Boolean = false,
    val reportWebhookUrl: String = "",
    val reportUseEmbed: Boolean = true,
    val reportEmbedColorHex: String = "#2563EB",
    val reportTitle: String = "Daily Attendance Report",
    val reportIncludeSummary: Boolean = true,
    val reportIncludeStaffList: Boolean = true,
    val reportIncludeOtFine: Boolean = true,
    val reportIncludeInOutTime: Boolean = true,
    val reportIncludeNotes: Boolean = false,
    val reportIncludeAbsentOnly: Boolean = false,
    val reportIncludeFooter: Boolean = true,
    val reportMentionEveryone: Boolean = false
)

data class StaffLocation(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val accuracyMeters: Int = 0,
    val distanceMeters: Int = -1,
    val insideSite: Boolean = false,
    val updatedAtMs: Long = 0L,
    val updatedTime: String = "",
    val source: String = "", // "GPS" | "Geofence" | "Web"
    val requestedAtMs: Long = 0L
)

data class RoleConfig(
    val id: String,
    val name: String,
    val colorHex: String = "#2563EB",
    val baseLevel: String = "Staff", // "Admin" | "Moderator" | "Staff"
    val isSystem: Boolean = false
)

val ROLE_COLOR_PALETTE: List<Pair<String, String>> = listOf(
    "#2563EB" to "Blue",
    "#4F46E5" to "Indigo",
    "#7C3AED" to "Purple",
    "#C026D3" to "Fuchsia",
    "#DB2777" to "Pink",
    "#E11D48" to "Rose",
    "#EA580C" to "Orange",
    "#D97706" to "Amber",
    "#059669" to "Emerald",
    "#0D9488" to "Teal",
    "#0284C7" to "Sky",
    "#475569" to "Slate"
)

fun defaultRoleConfigs(): List<RoleConfig> = listOf(
    RoleConfig(id = "role_admin", name = "Admin", colorHex = "#7C3AED", baseLevel = "Admin", isSystem = true),
    RoleConfig(id = "role_moderator", name = "Moderator", colorHex = "#2563EB", baseLevel = "Moderator", isSystem = true),
    RoleConfig(id = "role_staff", name = "Staff", colorHex = "#059669", baseLevel = "Staff", isSystem = true)
)

fun parseRoleColorHex(hex: String, fallback: String = "#2563EB"): Long {
    val clean = hex.trim().removePrefix("#")
    val normalized = when (clean.length) {
        6 -> "FF$clean"
        8 -> clean
        else -> "FF${fallback.removePrefix("#")}"
    }
    return normalized.toLongOrNull(16) ?: 0xFF2563EBL
}

fun roleColorHexFor(company: Company, roleName: String): String {
    val clean = roleName.trim()
    val match = company.customRoles.find { it.name.equals(clean, ignoreCase = true) }
    if (match != null && match.colorHex.isNotBlank()) return match.colorHex
    return when {
        clean.equals("Developer", ignoreCase = true) -> "#4F46E5"
        clean.equals("Admin", ignoreCase = true) -> "#7C3AED"
        clean.equals("Moderator", ignoreCase = true) -> "#2563EB"
        else -> "#059669"
    }
}

fun roleBaseLevelFor(company: Company, roleName: String): String {
    val clean = roleName.trim()
    val match = company.customRoles.find { it.name.equals(clean, ignoreCase = true) }
    if (match != null && match.baseLevel.isNotBlank()) return match.baseLevel
    return when {
        clean.equals("Admin", ignoreCase = true) -> "Admin"
        clean.equals("Moderator", ignoreCase = true) -> "Moderator"
        else -> "Staff"
    }
}

data class Company(
    val id: String,
    val name: String,
    val location: String,
    val creatorUid: String = "",
    val geoFence: GeoFenceConfig = GeoFenceConfig(),
    val templates: List<AttendanceTemplate> = defaultNamedTemplates(),
    val shiftPresets: List<ShiftPreset> = defaultShiftPresets(),
    val activeTemplateId: String = "tpl_geo_shift",
    val roleForUser: String = "Staff",
    val shifts: String = "Day / Night",
    val staff: List<StaffMember> = emptyList(),
    val attendance: Map<String, Map<String, AttendanceRecord>> = emptyMap(),
    val admins: List<AdminUser> = emptyList(),
    val moderators: List<AdminUser> = emptyList(),
    val approvals: List<ApprovalRequest> = emptyList(),
    val logs: List<AuditLogEntry> = emptyList(),
    val workTasks: List<WorkTask> = emptyList(),
    val broadcasts: List<BroadcastMessage> = emptyList(),
    val discordWebhook: DiscordWebhookConfig = DiscordWebhookConfig(),
    val staffLocations: Map<String, StaffLocation> = emptyMap(),
    val customRoles: List<RoleConfig> = defaultRoleConfigs()
)

data class PersistedAppState(
    val lang: String = "en",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingStep: OnboardingStep = OnboardingStep.AUTH,
    val firebaseConfig: FirebaseConfigState = FirebaseConfigState(projectId = FIREBASE_PROJECT_ID),
    val accounts: List<AppAccount> = emptyList(),
    val userProfile: UserProfile = UserProfile(),
    val isOwnerAdmin: Boolean = false,
    val authUid: String = "",
    val authIdToken: String = "",
    val authRefreshToken: String = "",
    val lastCompanyId: String = "",
    val lastSeenBroadcastId: String = "",
    val discordWebhookUrl: String = "",
    val accessRole: AccessRole = AccessRole.STAFF,
    val devUnlocked: Boolean = false,
    val selfStaffId: String = "",
    val companies: List<Company> = emptyList(),
    val activeCompanyId: String = "",
    val activeActor: String = "",
    val broadcasts: List<BroadcastMessage> = emptyList()
)

// --- Utility Functions ---

fun sha256Hex(raw: String): String = try {
    val md = MessageDigest.getInstance("SHA-256")
    val bytes = md.digest(raw.toByteArray(Charsets.UTF_8))
    bytes.joinToString("") { "%02x".format(it) }
} catch (_: Exception) {
    ""
}

fun normalizeMobileDigits(mobileRaw: String): String {
    val digits = mobileRaw.filter { it.isDigit() }
    return if (digits.length == 12 && digits.startsWith("91")) digits.takeLast(10) else digits
}

fun isOwnerMobile(mobileRaw: String): Boolean {
    val digits = normalizeMobileDigits(mobileRaw)
    if (digits.isEmpty()) return false
    return sha256Hex(digits) == OWNER_MOBILE_SHA256
}

fun isOwnerEmail(emailRaw: String): Boolean {
    val clean = emailRaw.trim().lowercase(Locale.ENGLISH)
    if (clean.isEmpty()) return false
    return sha256Hex(clean) == OWNER_EMAIL_SHA256
}

fun maskMobileForUi(mobileRaw: String): String {
    val digits = normalizeMobileDigits(mobileRaw)
    if (digits.isEmpty()) return "Hidden"
    if (isOwnerMobile(digits)) return "Hidden"
    return if (digits.length >= 4) "••••••${digits.takeLast(4)}" else "Hidden"
}

fun hashPasswordDemo(pwd: String): String {
    var h = 2166136261u
    for (ch in pwd) {
        h = h xor ch.code.toUInt()
        h *= 16777619u
    }
    return "fh_demo_${h.toString(16)}"
}

fun getNowTime(): String = try {
    SimpleDateFormat("hh:mm a", Locale("en", "IN")).format(Date()).uppercase(Locale.ENGLISH)
} catch (_: Exception) {
    "09:00 AM"
}

fun getTodayIso(): String = try {
    SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
} catch (_: Exception) {
    "2026-12-20"
}

fun formatDateDisplay(isoDate: String): String = try {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    val parsed = parser.parse(isoDate)
    if (parsed != null) {
        SimpleDateFormat("dd MMM yyyy", Locale("en", "IN")).format(parsed)
    } else {
        isoDate
    }
} catch (_: Exception) {
    isoDate
}

fun shiftDateIso(isoDate: String, deltaDays: Int): String = try {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
    val cal = Calendar.getInstance()
    cal.time = sdf.parse(isoDate) ?: Date()
    cal.add(Calendar.DAY_OF_MONTH, deltaDays)
    sdf.format(cal.time)
} catch (_: Exception) {
    isoDate
}

fun diffDaysIso(aIso: String, bIso: String): Int = try {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val dA = sdf.parse(aIso)?.time ?: return 0
    val dB = sdf.parse(bIso)?.time ?: return 0
    ((dA - dB) / (1000L * 60 * 60 * 24)).toInt()
} catch (_: Exception) {
    0
}

fun calculateDutyHours(startTime: String, endTime: String): Double {
    val sp = startTime.split(":").mapNotNull { it.toIntOrNull() }
    val ep = endTime.split(":").mapNotNull { it.toIntOrNull() }
    if (sp.size < 2 || ep.size < 2) return 0.0
    val startMins = sp[0] * 60 + sp[1]
    var endMins = ep[0] * 60 + ep[1]
    if (endMins <= startMins) endMins += 24 * 60
    return (((endMins - startMins) / 60.0) * 10.0).roundToInt() / 10.0
}

fun sanitizeAttendanceForStaff(rec: AttendanceRecord): AttendanceRecord = rec.copy(by = "")

fun formatInr(amount: Double): String {
    val rounded = amount.roundToInt()
    val s = kotlin.math.abs(rounded).toString()
    val formatted = if (s.length <= 3) {
        s
    } else {
        val last3 = s.takeLast(3)
        val rest = s.dropLast(3)
        val grouped = rest.reversed().chunked(2).joinToString(",").reversed()
        "$grouped,$last3"
    }
    return if (rounded < 0) "-₹$formatted" else "₹$formatted"
}

// --- Seed Data ---

fun defaultNamedTemplates(): List<AttendanceTemplate> = listOf(
    AttendanceTemplate(
        id = "tpl_auto_present",
        name = "Auto Present",
        autoPresent = true,
        autoAbsent = false,
        selfieBased = false,
        locationBased = true,
        trackInOut = true,
        allowPreviousDays = true,
        maxBackdatedDays = 3650,
        shiftStart = "09:00",
        shiftEnd = "18:00"
    ),
    AttendanceTemplate(
        id = "tpl_geo_shift",
        name = "Geo-Fence Shift",
        autoPresent = false,
        autoAbsent = false,
        selfieBased = false,
        locationBased = true,
        trackInOut = true,
        allowPreviousDays = true,
        maxBackdatedDays = 3650,
        shiftStart = "08:00",
        shiftEnd = "20:00"
    ),
    AttendanceTemplate(
        id = "tpl_selfie_inout",
        name = "Selfie + In/Out",
        autoPresent = false,
        autoAbsent = true,
        selfieBased = true,
        locationBased = true,
        trackInOut = true,
        allowPreviousDays = true,
        maxBackdatedDays = 3650,
        shiftStart = "09:30",
        shiftEnd = "18:30"
    )
)

fun defaultShiftPresets(): List<ShiftPreset> = listOf(
    ShiftPreset(id = "sh_day", name = "Day Shift", startTime = "09:00", endTime = "18:00"),
    ShiftPreset(id = "sh_night", name = "Night Shift", startTime = "20:00", endTime = "08:00")
)

fun initialAccounts(): List<AppAccount> = emptyList()

fun initialBroadcasts(): List<BroadcastMessage> = emptyList()

fun initialCompanies(): List<Company> = emptyList()

// --- JSON Serialization (Zero local data persistence for companies/staff/attendance/roles) ---

object StateJsonCodec {

    /**
     * Persists ONLY client UI preferences and the Firebase Auth session token so users stay logged in.
     * Never caches companies, staff, attendance, roles, or broadcasts locally — always fetched from Firestore.
     */
    fun encodeState(state: PersistedAppState): String {
        val root = JSONObject()
        root.put("lang", state.lang)
        root.put("themeMode", state.themeMode.id)
        root.put("discordWebhookUrl", state.discordWebhookUrl)
        root.put("authUid", state.authUid)
        root.put("authRefreshToken", state.authRefreshToken)
        root.put("lastCompanyId", state.activeCompanyId.ifBlank { state.lastCompanyId })
        root.put("lastSeenBroadcastId", state.lastSeenBroadcastId)
        root.put("userName", state.userProfile.name)
        root.put("userEmail", state.userProfile.email)
        root.put("userPhone", state.userProfile.phone)
        root.put("userEmailVerified", state.userProfile.emailVerified)
        root.put("isOwnerAdmin", state.isOwnerAdmin)
        root.put("accessRole", state.accessRole.id)
        root.put("activeActor", state.activeActor)
        return root.toString()
    }

    fun decodeState(json: String): PersistedAppState = try {
        val root = JSONObject(json)
        val uid = root.optString("authUid", "")
        val refresh = root.optString("authRefreshToken", "")
        val isOwner = root.optBoolean("isOwnerAdmin", false)
        val profile = UserProfile(
            uid = uid,
            name = root.optString("userName", ""),
            phone = root.optString("userPhone", ""),
            email = root.optString("userEmail", ""),
            emailVerified = root.optBoolean("userEmailVerified", false),
            role = if (isOwner) "admin" else "staff",
            companyId = root.optString("lastCompanyId", ""),
            isOwner = isOwner
        )
        PersistedAppState(
            lang = root.optString("lang", "en"),
            themeMode = ThemeMode.fromId(root.optString("themeMode", "system")),
            discordWebhookUrl = root.optString("discordWebhookUrl", ""),
            onboardingStep = OnboardingStep.AUTH,
            firebaseConfig = FirebaseConfigState(projectId = FIREBASE_PROJECT_ID),
            accounts = emptyList(),
            userProfile = profile,
            isOwnerAdmin = isOwner,
            authUid = uid,
            authIdToken = "",
            authRefreshToken = refresh,
            lastCompanyId = root.optString("lastCompanyId", ""),
            lastSeenBroadcastId = root.optString("lastSeenBroadcastId", ""),
            accessRole = if (isOwner) AccessRole.fromId(root.optString("accessRole", "admin")) else AccessRole.STAFF,
            devUnlocked = false,
            selfStaffId = "",
            companies = emptyList(),
            activeCompanyId = "",
            activeActor = root.optString("activeActor", ""),
            broadcasts = emptyList()
        )
    } catch (_: Exception) {
        PersistedAppState()
    }

    fun encodeCompaniesJsonPretty(companies: List<Company>): String =
        encodeCompaniesArray(companies).toString(2)

    fun decodeCompaniesJson(raw: String): List<Company>? = try {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) {
            val single = decodeCompaniesArray(JSONArray().put(JSONObject(trimmed)))
            single.ifEmpty { null }
        } else {
            val arr = JSONArray(trimmed)
            decodeCompaniesArray(arr).ifEmpty { null }
        }
    } catch (_: Exception) {
        null
    }

    private fun encodeCompaniesArray(companies: List<Company>): JSONArray = JSONArray().apply {
        companies.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("location", c.location)
                put("geoFence", JSONObject().apply {
                    put("lat", c.geoFence.lat)
                    put("lng", c.geoFence.lng)
                    put("radiusMeters", c.geoFence.radiusMeters)
                    put("insideSite", c.geoFence.insideSite)
                })
                put("templates", JSONArray().apply {
                    c.templates.forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("name", t.name)
                            put("autoPresent", t.autoPresent)
                            put("autoAbsent", t.autoAbsent)
                            put("selfieBased", t.selfieBased)
                            put("locationBased", t.locationBased)
                            put("trackInOut", t.trackInOut)
                            put("allowPreviousDays", t.allowPreviousDays)
                            put("maxBackdatedDays", t.maxBackdatedDays)
                            put("shiftStart", t.shiftStart)
                            put("shiftEnd", t.shiftEnd)
                        })
                    }
                })
                put("activeTemplateId", c.activeTemplateId)
                put("shiftPresets", JSONArray().apply {
                    c.shiftPresets.forEach { sp ->
                        put(JSONObject().apply {
                            put("id", sp.id)
                            put("name", sp.name)
                            put("startTime", sp.startTime)
                            put("endTime", sp.endTime)
                        })
                    }
                })
                put("creatorUid", c.creatorUid)
                put("roleForUser", c.roleForUser)
                put("shifts", c.shifts)
                put("staff", JSONArray().apply {
                    c.staff.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("uid", s.uid)
                            put("name", s.name)
                            put("phone", s.phone)
                            put("role", s.role)
                            put("dept", s.dept)
                            put("salaryType", s.salaryType)
                            put("salary", s.salary)
                            put("shiftStart", s.shiftStart)
                            put("shiftEnd", s.shiftEnd)
                            put("templateId", s.templateId)
                            put("geoEnabled", s.geoEnabled)
                            put("selfieRequired", s.selfieRequired)
                            put("trackInOut", s.trackInOut)
                            put("advances", JSONArray().apply {
                                s.advances.forEach { a ->
                                    put(JSONObject().apply {
                                        put("id", a.id)
                                        put("date", a.date)
                                        put("amount", a.amount)
                                        put("note", a.note)
                                        put("addedBy", a.addedBy)
                                    })
                                }
                            })
                        })
                    }
                })
                put("attendance", JSONObject().apply {
                    c.attendance.forEach { (date, staffMap) ->
                        put(date, JSONObject().apply {
                            staffMap.forEach { (sid, r) ->
                                put(sid, JSONObject().apply {
                                    put("status", r.status)
                                    put("ot", r.ot)
                                    put("fine", r.fine)
                                    put("note", r.note)
                                    put("entryTime", r.entryTime)
                                    put("exitTime", r.exitTime)
                                    put("selfiePath", r.selfiePath)
                                    put("selfieMode", r.selfieMode)
                                    put("by", r.by)
                                    put("time", r.time)
                                })
                            }
                        })
                    }
                })
                put("admins", JSONArray().apply {
                    c.admins.forEach { ad ->
                        put(JSONObject().apply {
                            put("id", ad.id)
                            put("uid", ad.uid)
                            put("name", ad.name)
                            put("phone", ad.phone)
                            put("role", ad.role)
                        })
                    }
                })
                put("moderators", JSONArray().apply {
                    c.moderators.forEach { md ->
                        put(JSONObject().apply {
                            put("id", md.id)
                            put("uid", md.uid)
                            put("name", md.name)
                            put("phone", md.phone)
                            put("role", md.role)
                        })
                    }
                })
                put("approvals", JSONArray().apply {
                    c.approvals.forEach { ap ->
                        put(JSONObject().apply {
                            put("id", ap.id)
                            put("staffId", ap.staffId)
                            put("staffName", ap.staffName)
                            put("type", ap.type)
                            put("amount", ap.amount)
                            put("date", ap.date)
                            put("note", ap.note)
                            put("status", ap.status)
                        })
                    }
                })
                put("logs", JSONArray().apply {
                    c.logs.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("action", l.action)
                            put("target", l.target)
                            put("actor", l.actor)
                            put("date", l.date)
                            put("time", l.time)
                            put("note", l.note)
                        })
                    }
                })
                put("workTasks", JSONArray().apply {
                    c.workTasks.forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("title", w.title)
                            put("note", w.note)
                            put("date", w.date)
                            put("createdBy", w.createdBy)
                            put("isPendingJob", w.isPendingJob)
                            put("done", w.done)
                        })
                    }
                })
                put("broadcasts", JSONArray().apply {
                    c.broadcasts.forEach { b ->
                        put(JSONObject().apply {
                            put("id", b.id)
                            put("text", b.text)
                            put("by", b.by)
                            put("time", b.time)
                        })
                    }
                })
                put("discordWebhook", JSONObject().apply {
                    val dw = c.discordWebhook
                    put("enabled", dw.enabled)
                    put("webhookUrl", dw.webhookUrl)
                    put("logsUseEmbed", dw.logsUseEmbed)
                    put("notifyAttendance", dw.notifyAttendance)
                    put("notifyGeoFence", dw.notifyGeoFence)
                    put("notifyApprovals", dw.notifyApprovals)
                    put("notifyBroadcasts", dw.notifyBroadcasts)
                    put("notifyStaffChanges", dw.notifyStaffChanges)
                    put("notifyWorkTasks", dw.notifyWorkTasks)
                    put("includeActorName", dw.includeActorName)
                    put("includeTimestamp", dw.includeTimestamp)
                    put("reportEnabled", dw.reportEnabled)
                    put("reportWebhookUrl", dw.reportWebhookUrl)
                    put("reportUseEmbed", dw.reportUseEmbed)
                    put("reportEmbedColorHex", dw.reportEmbedColorHex)
                    put("reportTitle", dw.reportTitle)
                    put("reportIncludeSummary", dw.reportIncludeSummary)
                    put("reportIncludeStaffList", dw.reportIncludeStaffList)
                    put("reportIncludeOtFine", dw.reportIncludeOtFine)
                    put("reportIncludeInOutTime", dw.reportIncludeInOutTime)
                    put("reportIncludeNotes", dw.reportIncludeNotes)
                    put("reportIncludeAbsentOnly", dw.reportIncludeAbsentOnly)
                    put("reportIncludeFooter", dw.reportIncludeFooter)
                    put("reportMentionEveryone", dw.reportMentionEveryone)
                })
                put("staffLocations", JSONObject().apply {
                    c.staffLocations.forEach { (sid, loc) ->
                        put(sid, JSONObject().apply {
                            put("lat", loc.lat)
                            put("lng", loc.lng)
                            put("accuracyMeters", loc.accuracyMeters)
                            put("distanceMeters", loc.distanceMeters)
                            put("insideSite", loc.insideSite)
                            put("updatedAtMs", loc.updatedAtMs)
                            put("updatedTime", loc.updatedTime)
                            put("source", loc.source)
                            put("requestedAtMs", loc.requestedAtMs)
                        })
                    }
                })
                put("customRoles", JSONArray().apply {
                    c.customRoles.forEach { rc ->
                        put(JSONObject().apply {
                            put("id", rc.id)
                            put("name", rc.name)
                            put("colorHex", rc.colorHex)
                            put("baseLevel", rc.baseLevel)
                            put("isSystem", rc.isSystem)
                        })
                    }
                })
            })
        }
    }

    private fun decodeCompaniesArray(arr: JSONArray): List<Company> =
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val g = o.optJSONObject("geoFence")
            val tpls = o.optJSONArray("templates")?.let { ta ->
                (0 until ta.length()).mapNotNull { ti ->
                    ta.optJSONObject(ti)?.let { to ->
                        AttendanceTemplate(
                            id = to.optString("id", "tpl_$ti"),
                            name = to.optString("name", "Template ${ti + 1}"),
                            autoPresent = to.optBoolean("autoPresent", false),
                            autoAbsent = to.optBoolean("autoAbsent", false),
                            selfieBased = to.optBoolean("selfieBased", false),
                            locationBased = to.optBoolean("locationBased", true),
                            trackInOut = to.optBoolean("trackInOut", true),
                            allowPreviousDays = true,
                            maxBackdatedDays = 3650,
                            shiftStart = to.optString("shiftStart", "09:00"),
                            shiftEnd = to.optString("shiftEnd", "18:00")
                        )
                    }
                }
            }?.ifEmpty { defaultNamedTemplates() } ?: defaultNamedTemplates()

            val staff = o.optJSONArray("staff")?.let { sa ->
                (0 until sa.length()).mapNotNull { si ->
                    sa.optJSONObject(si)?.let { so ->
                        val advs = so.optJSONArray("advances")?.let { aa ->
                            (0 until aa.length()).mapNotNull { ai ->
                                aa.optJSONObject(ai)?.let { ao ->
                                    AdvanceEntry(
                                        id = ao.optString("id", "adv_$ai"),
                                        date = ao.optString("date", getTodayIso()),
                                        amount = ao.optDouble("amount", 0.0),
                                        note = ao.optString("note", ""),
                                        addedBy = ao.optString("addedBy", "")
                                    )
                                }
                            }
                        } ?: emptyList()
                        StaffMember(
                            id = so.optString("id", "s_$si"),
                            uid = so.optString("uid", ""),
                            name = so.optString("name", "Staff"),
                            phone = so.optString("phone", ""),
                            role = so.optString("role", "Operator"),
                            dept = so.optString("dept", "Production"),
                            salaryType = so.optString("salaryType", "salary"),
                            salary = so.optDouble("salary", 0.0),
                            shiftStart = so.optString("shiftStart", "09:00"),
                            shiftEnd = so.optString("shiftEnd", "18:00"),
                            templateId = so.optString("templateId", ""),
                            geoEnabled = so.optBoolean("geoEnabled", true),
                            selfieRequired = so.optBoolean("selfieRequired", false),
                            trackInOut = so.optBoolean("trackInOut", true),
                            advances = advs
                        )
                    }
                }
            } ?: emptyList()

            val attMap = mutableMapOf<String, Map<String, AttendanceRecord>>()
            o.optJSONObject("attendance")?.let { attObj ->
                val dateKeys = attObj.keys()
                while (dateKeys.hasNext()) {
                    val dk = dateKeys.next()
                    val dayObj = attObj.optJSONObject(dk) ?: continue
                    val staffRecs = mutableMapOf<String, AttendanceRecord>()
                    val sKeys = dayObj.keys()
                    while (sKeys.hasNext()) {
                        val sk = sKeys.next()
                        val ro = dayObj.optJSONObject(sk) ?: continue
                        staffRecs[sk] = AttendanceRecord(
                            status = ro.optString("status", ""),
                            ot = ro.optDouble("ot", 0.0),
                            fine = ro.optDouble("fine", 0.0),
                            note = ro.optString("note", ""),
                            entryTime = ro.optString("entryTime", ""),
                            exitTime = ro.optString("exitTime", ""),
                            selfiePath = ro.optString("selfiePath", ro.optString("selfieUrl", "")),
                            selfieMode = ro.optString("selfieMode", ""),
                            by = ro.optString("by", ""),
                            time = ro.optString("time", "")
                        )
                    }
                    attMap[dk] = staffRecs
                }
            }

            val admins = o.optJSONArray("admins")?.let { aa ->
                (0 until aa.length()).mapNotNull { ai ->
                    aa.optJSONObject(ai)?.let { ao ->
                        AdminUser(
                            id = ao.optString("id", "ad_$ai"),
                            uid = ao.optString("uid", ""),
                            name = ao.optString("name", "Admin"),
                            phone = ao.optString("phone", ""),
                            role = ao.optString("role", "Admin")
                        )
                    }
                }
            } ?: emptyList()

            val moderators = o.optJSONArray("moderators")?.let { ma ->
                (0 until ma.length()).mapNotNull { mi ->
                    ma.optJSONObject(mi)?.let { mo ->
                        AdminUser(
                            id = mo.optString("id", "mod_$mi"),
                            uid = mo.optString("uid", ""),
                            name = mo.optString("name", "Moderator"),
                            phone = mo.optString("phone", ""),
                            role = mo.optString("role", "Moderator")
                        )
                    }
                }
            } ?: emptyList()

            val approvals = o.optJSONArray("approvals")?.let { apa ->
                (0 until apa.length()).mapNotNull { api ->
                    apa.optJSONObject(api)?.let { apo ->
                        ApprovalRequest(
                            id = apo.optString("id", "ap_$api"),
                            staffId = apo.optString("staffId", ""),
                            staffName = apo.optString("staffName", ""),
                            type = apo.optString("type", "Advance Request"),
                            amount = apo.optString("amount", ""),
                            date = apo.optString("date", ""),
                            note = apo.optString("note", ""),
                            status = apo.optString("status", "Pending")
                        )
                    }
                }
            } ?: emptyList()

            val logs = o.optJSONArray("logs")?.let { la ->
                (0 until la.length()).mapNotNull { li ->
                    la.optJSONObject(li)?.let { lo ->
                        AuditLogEntry(
                            id = lo.optString("id", "l_$li"),
                            action = lo.optString("action", ""),
                            target = lo.optString("target", ""),
                            actor = lo.optString("actor", ""),
                            date = lo.optString("date", ""),
                            time = lo.optString("time", ""),
                            note = lo.optString("note", "")
                        )
                    }
                }
            } ?: emptyList()

            val shiftPresets = o.optJSONArray("shiftPresets")?.let { spa ->
                (0 until spa.length()).mapNotNull { si ->
                    spa.optJSONObject(si)?.let { so ->
                        ShiftPreset(
                            id = so.optString("id", "sh_$si"),
                            name = so.optString("name", "Shift ${si + 1}"),
                            startTime = so.optString("startTime", "09:00"),
                            endTime = so.optString("endTime", "18:00")
                        )
                    }
                }
            }?.ifEmpty { defaultShiftPresets() } ?: defaultShiftPresets()

            val workTasks = o.optJSONArray("workTasks")?.let { wa ->
                (0 until wa.length()).mapNotNull { wi ->
                    wa.optJSONObject(wi)?.let { wo ->
                        WorkTask(
                            id = wo.optString("id", "wt_$wi"),
                            title = wo.optString("title", ""),
                            note = wo.optString("note", ""),
                            date = wo.optString("date", getTodayIso()),
                            createdBy = wo.optString("createdBy", ""),
                            isPendingJob = wo.optBoolean("isPendingJob", false),
                            done = wo.optBoolean("done", false)
                        )
                    }
                }
            } ?: emptyList()

            val broadcasts = o.optJSONArray("broadcasts")?.let { ba ->
                (0 until ba.length()).mapNotNull { bi ->
                    ba.optJSONObject(bi)?.let { bo ->
                        BroadcastMessage(
                            id = bo.optString("id", "bc_$bi"),
                            text = bo.optString("text", ""),
                            by = bo.optString("by", ""),
                            time = bo.optString("time", "")
                        )
                    }
                }
            } ?: emptyList()

            val dwObj = o.optJSONObject("discordWebhook")
            val discordWebhook = if (dwObj != null) {
                DiscordWebhookConfig(
                    enabled = dwObj.optBoolean("enabled", false),
                    webhookUrl = dwObj.optString("webhookUrl", ""),
                    logsUseEmbed = dwObj.optBoolean("logsUseEmbed", true),
                    notifyAttendance = dwObj.optBoolean("notifyAttendance", true),
                    notifyGeoFence = dwObj.optBoolean("notifyGeoFence", true),
                    notifyApprovals = dwObj.optBoolean("notifyApprovals", true),
                    notifyBroadcasts = dwObj.optBoolean("notifyBroadcasts", true),
                    notifyStaffChanges = dwObj.optBoolean("notifyStaffChanges", false),
                    notifyWorkTasks = dwObj.optBoolean("notifyWorkTasks", false),
                    includeActorName = dwObj.optBoolean("includeActorName", true),
                    includeTimestamp = dwObj.optBoolean("includeTimestamp", true),
                    reportEnabled = dwObj.optBoolean("reportEnabled", false),
                    reportWebhookUrl = dwObj.optString("reportWebhookUrl", ""),
                    reportUseEmbed = dwObj.optBoolean("reportUseEmbed", true),
                    reportEmbedColorHex = dwObj.optString("reportEmbedColorHex", "#2563EB"),
                    reportTitle = dwObj.optString("reportTitle", "Daily Attendance Report"),
                    reportIncludeSummary = dwObj.optBoolean("reportIncludeSummary", true),
                    reportIncludeStaffList = dwObj.optBoolean("reportIncludeStaffList", true),
                    reportIncludeOtFine = dwObj.optBoolean("reportIncludeOtFine", true),
                    reportIncludeInOutTime = dwObj.optBoolean("reportIncludeInOutTime", true),
                    reportIncludeNotes = dwObj.optBoolean("reportIncludeNotes", false),
                    reportIncludeAbsentOnly = dwObj.optBoolean("reportIncludeAbsentOnly", false),
                    reportIncludeFooter = dwObj.optBoolean("reportIncludeFooter", true),
                    reportMentionEveryone = dwObj.optBoolean("reportMentionEveryone", false)
                )
            } else DiscordWebhookConfig()

            val staffLocations = mutableMapOf<String, StaffLocation>()
            o.optJSONObject("staffLocations")?.let { slObj ->
                val keys = slObj.keys()
                while (keys.hasNext()) {
                    val sid = keys.next()
                    val lo = slObj.optJSONObject(sid) ?: continue
                    staffLocations[sid] = StaffLocation(
                        lat = lo.optDouble("lat", 0.0),
                        lng = lo.optDouble("lng", 0.0),
                        accuracyMeters = lo.optInt("accuracyMeters", 0),
                        distanceMeters = lo.optInt("distanceMeters", -1),
                        insideSite = lo.optBoolean("insideSite", false),
                        updatedAtMs = lo.optLong("updatedAtMs", 0L),
                        updatedTime = lo.optString("updatedTime", ""),
                        source = lo.optString("source", ""),
                        requestedAtMs = lo.optLong("requestedAtMs", 0L)
                    )
                }
            }

            val customRoles = o.optJSONArray("customRoles")?.let { ra ->
                (0 until ra.length()).mapNotNull { ri ->
                    ra.optJSONObject(ri)?.let { ro ->
                        RoleConfig(
                            id = ro.optString("id", "role_$ri"),
                            name = ro.optString("name", "Role"),
                            colorHex = ro.optString("colorHex", "#2563EB"),
                            baseLevel = ro.optString("baseLevel", "Staff"),
                            isSystem = ro.optBoolean("isSystem", false)
                        )
                    }
                }
            }?.ifEmpty { defaultRoleConfigs() } ?: defaultRoleConfigs()

            Company(
                id = o.optString("id", "comp_$i"),
                name = o.optString("name", "Company"),
                location = o.optString("location", ""),
                creatorUid = o.optString("creatorUid", ""),
                geoFence = GeoFenceConfig(
                    lat = g?.optDouble("lat", 28.9942) ?: 28.9942,
                    lng = g?.optDouble("lng", 77.1276) ?: 77.1276,
                    radiusMeters = g?.optInt("radiusMeters", 150) ?: 150,
                    insideSite = g?.optBoolean("insideSite", false) ?: false
                ),
                templates = tpls,
                shiftPresets = shiftPresets,
                activeTemplateId = o.optString("activeTemplateId", tpls.first().id),
                roleForUser = o.optString("roleForUser", "Staff"),
                shifts = o.optString("shifts", "Day / Night"),
                staff = staff,
                attendance = attMap,
                admins = admins,
                moderators = moderators,
                approvals = approvals,
                logs = logs,
                workTasks = workTasks,
                broadcasts = broadcasts,
                discordWebhook = discordWebhook,
                staffLocations = staffLocations,
                customRoles = customRoles
            )
        }
}

// --- Report Export Builders ---

fun buildAttendanceCsv(company: Company): String {
    val sb = StringBuilder()
    sb.appendLine("Date,Staff,Role,Status,OT Hours,Fine (INR),Entry Time,Exit Time,Note,Marked By")
    val dates = company.attendance.keys.sortedDescending()
    dates.forEach { dt ->
        val day = company.attendance[dt].orEmpty()
        company.staff.forEach { st ->
            val rec = day[st.id]
            if (rec != null && rec.status.isNotEmpty()) {
                val safeNote = rec.note.replace("\"", "\"\"")
                sb.appendLine("$dt,\"${st.name}\",\"${st.role}\",${rec.status},${rec.ot},${rec.fine},\"${rec.entryTime}\",\"${rec.exitTime}\",\"$safeNote\",\"${rec.by}\"")
            }
        }
    }
    return sb.toString()
}

fun buildSalarySlipSummary(company: Company): String {
    val sb = StringBuilder()
    sb.appendLine("Factory Hazri - Salary Slip Summary")
    sb.appendLine("Company: ${company.name} (${company.location})")
    sb.appendLine("Generated: ${formatDateDisplay(getTodayIso())} ${getNowTime()}")
    sb.appendLine("--------------------------------------------------")
    company.staff.forEach { st ->
        var p = 0; var oneHalf = 0; var d = 0; var h = 0; var ot = 0.0; var fine = 0.0
        company.attendance.values.forEach { day ->
            val rec = day[st.id] ?: return@forEach
            when (rec.status) {
                "P" -> p++
                "1.5", "1½" -> oneHalf++
                "D" -> d++
                "H" -> h++
            }
            ot += rec.ot
            fine += rec.fine
        }
        val adv = st.advances.sumOf { it.amount }
        val shiftHrs = calculateDutyHours(st.shiftStart, st.shiftEnd).coerceAtLeast(1.0)
        val units = p + oneHalf * 1.5 + d * 2.0 + h * 0.5
        val earned: Double
        val otPay: Double
        if (st.salaryType == "daily") {
            earned = units * st.salary
            otPay = ot * (st.salary / shiftHrs)
        } else {
            val perDay = (st.salary / 30.0).roundToInt().toDouble()
            earned = units * perDay
            otPay = ot * (perDay / shiftHrs).roundToInt()
        }
        val net = (earned + otPay - fine - adv).coerceAtLeast(0.0)
        sb.appendLine("${st.name} (${st.role})")
        sb.appendLine("  P:$p  1½:$oneHalf  D:$d  H:$h  OT:${ot}h | Earned: ${formatInr(earned)} + OT: ${formatInr(otPay)} - Fine: ${formatInr(fine)} - Adv: ${formatInr(adv)}")
        sb.appendLine("  Net Payable: ${formatInr(net)}")
    }
    return sb.toString()
}

fun buildGeoFenceLogReport(company: Company): String {
    val sb = StringBuilder()
    sb.appendLine("Date,Time,Action,Target,Actor,Details")
    company.logs.filter { it.action.contains("GEO", ignoreCase = true) || it.action.contains("SELFIE", ignoreCase = true) }
        .forEach { l ->
            val note = l.note.replace("\"", "\"\"")
            sb.appendLine("\"${l.date}\",\"${l.time}\",\"${l.action}\",\"${l.target}\",\"${l.actor}\",\"$note\"")
        }
    return sb.toString()
}
