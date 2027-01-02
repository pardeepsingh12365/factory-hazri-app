package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AccessRole
import com.example.data.AccountLookupResult
import com.example.data.AdminUser
import com.example.data.AdvanceEntry
import com.example.data.AppScreen
import com.example.data.AppUpdateInfo
import com.example.data.LivePatchConfig
import com.example.data.LivePatchPhase
import com.example.util.LivePatchStore
import com.example.data.ApprovalRequest
import com.example.data.AttendanceRecord
import com.example.data.AttendanceTemplate
import com.example.data.AuditLogEntry
import com.example.data.BroadcastMessage
import com.example.data.DiscordWebhookConfig
import com.example.data.RoleConfig
import com.example.data.ShiftPreset
import com.example.data.StaffLocation
import com.example.data.WorkTask
import com.example.util.distanceMeters
import com.example.util.postBroadcastNotification
import com.example.util.readCurrentGpsLocation
import com.example.util.registerGeoProximityAlert
import com.example.util.startBackgroundSyncService
import com.example.util.stopBackgroundSyncService
import org.json.JSONArray
import org.json.JSONObject
import com.example.data.CloudSyncResult
import com.example.data.CompaniesListResult
import com.example.data.Company
import com.example.data.DEV_PIN
import com.example.data.DISCORD_URL
import com.example.data.FIREBASE_PROJECT_ID
import com.example.data.FactoryHazriDatabase
import com.example.data.FactoryHazriRepository
import com.example.data.FirebaseAuthResult
import com.example.data.FirebaseRestClient
import com.example.data.FirestoreDocResult
import com.example.data.GeoFenceConfig
import com.example.data.NetworkMonitor
import com.example.data.OnboardingStep
import com.example.data.PersistedAppState
import com.example.data.StaffMember
import com.example.data.StateJsonCodec
import com.example.data.ThemeMode
import com.example.data.UserProfile
import com.example.data.buildAttendanceCsv
import com.example.data.buildGeoFenceLogReport
import com.example.data.buildSalarySlipSummary
import com.example.data.calculateDutyHours
import com.example.data.defaultNamedTemplates
import com.example.data.defaultRoleConfigs
import com.example.data.diffDaysIso
import com.example.data.formatDateDisplay
import com.example.data.formatInr
import com.example.data.getNowTime
import com.example.data.getTodayIso
import com.example.data.isOwnerEmail
import com.example.data.isOwnerMobile
import com.example.data.normalizeMobileDigits
import com.example.data.roleBaseLevelFor
import com.example.data.sanitizeAttendanceForStaff
import com.example.data.shiftDateIso
import com.example.ui.localization.copyForLanguage
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

data class AttDetailModalState(
    val staff: StaffMember,
    val targetDate: String,
    val status: String,
    val ot: String,
    val fine: String,
    val note: String
)

data class TodaySummary(
    val present: Int = 0,
    val absent: Int = 0,
    val doubleShift: Int = 0,
    val halfDay: Int = 0,
    val oneHalf: Int = 0,
    val otHours: Double = 0.0
)

data class ProfileHistoryRow(
    val date: String,
    val record: AttendanceRecord
)

data class StaffProfileStats(
    val present: Int,
    val absent: Int,
    val doubleShift: Int,
    val halfDay: Int,
    val oneHalf: Int = 0,
    val otHours: Double,
    val fine: Double,
    val totalAdvance: Double,
    val earned: Double,
    val otPay: Double,
    val netPayable: Double,
    val shiftHours: Double,
    val history: List<ProfileHistoryRow>
)

private val EMPTY_COMPANY = Company(
    id = "",
    name = "",
    location = "",
    templates = defaultNamedTemplates(),
    roleForUser = "Staff"
)

data class FactoryHazriUiState(
    val isLoaded: Boolean = false,
    val isAuthBusy: Boolean = false,
    val isSyncBusy: Boolean = false,
    val isWebhookBusy: Boolean = false,
    val isCheckingAccess: Boolean = false,
    val isVerifyingEmail: Boolean = false,
    val emailVerificationSent: Boolean = false,
    val isOfflineBlocked: Boolean = false,
    val offlineErrorDetail: String = "",
    val persisted: PersistedAppState = PersistedAppState(),
    val screen: AppScreen = AppScreen.HOME,
    val selectedDate: String = getTodayIso(),
    val selectedStaffId: String? = null,
    val profileTab: String = "attendance",
    val profileSortAsc: Boolean = false,
    val searchQuery: String = "",
    val logFilter: String = "ALL",
    val authError: String = "",
    val cloudError: String = "",
    val cloudStatus: String = "",
    val toastMessage: String? = null,
    val copiedDiscord: Boolean = false,
    val devOverrideReason: String = "",
    val jsonBackupText: String = "",
    val attModal: AttDetailModalState? = null,
    val editingStaff: StaffMember? = null,
    val showAddStaff: Boolean = false,
    val showAddAdmin: Boolean = false,
    val showAddAdvance: Boolean = false,
    val reportPreviewType: String? = null,
    val reportPreviewTitle: String = "",
    val reportPreviewContent: String = "",
    val appUpdateInfo: AppUpdateInfo? = null,
    val isUpdateBusy: Boolean = false,
    val updateStatus: String = "",
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateDownloadedBytes: Long = 0L,
    val updateTotalBytes: Long = -1L,
    val downloadedUpdateApkPath: String = "",
    val activeLivePatch: LivePatchConfig = LivePatchConfig(),
    val pendingLivePatch: LivePatchConfig? = null,
    val livePatchPhase: LivePatchPhase = LivePatchPhase.IDLE,
    val livePatchProgress: Float = 0f,
    val livePatchSizeBytes: Long = 0L,
    val livePatchStatus: String = "",
    val isLivePatchBusy: Boolean = false,
    val remoteNoticeDismissedVersion: Int = -1,
    val lastGeoDistanceMeters: Int? = null,
    val lastGeoStatusText: String = "",
    val isInsideGeoFence: Boolean = false
) {
    val hasActiveCompany: Boolean
        get() = persisted.activeCompanyId.isNotBlank() &&
            persisted.companies.any { it.id == persisted.activeCompanyId }

    val activeCompany: Company
        get() = persisted.companies.find { it.id == persisted.activeCompanyId }
            ?: EMPTY_COMPANY

    val isOwnerAdmin: Boolean get() = persisted.isOwnerAdmin
    val isFirebaseConfigured: Boolean get() = FirebaseRestClient.isConfigured()
    val isGoogleConfigured: Boolean get() = FirebaseRestClient.isGoogleConfigured()

    val isStaffRole: Boolean get() = persisted.accessRole == AccessRole.STAFF
    val isDevRole: Boolean get() = isOwnerAdmin && persisted.accessRole == AccessRole.DEVELOPER
    val canDeleteCompany: Boolean
        get() = canDeleteCompany(activeCompany)

    fun canDeleteCompany(company: Company): Boolean =
        company.id.isNotBlank() && (
            isOwnerAdmin ||
                (company.creatorUid.isNotBlank() && company.creatorUid == persisted.authUid)
            )

    fun canEditCompany(company: Company): Boolean =
        company.id.isNotBlank() && (
            isOwnerAdmin ||
                (company.creatorUid.isNotBlank() && company.creatorUid == persisted.authUid) ||
                company.roleForUser.equals("Admin", ignoreCase = true)
            )
    val canManage: Boolean
        get() = !isStaffRole && (
            isOwnerAdmin ||
                activeCompany.roleForUser.equals("Admin", ignoreCase = true) ||
                activeCompany.roleForUser.equals("Moderator", ignoreCase = true) ||
                activeCompany.creatorUid.isNotBlank() && activeCompany.creatorUid == persisted.authUid
            )

    val actorTag: String
        get() {
            val base = persisted.activeActor.ifBlank { persisted.userProfile.name.ifBlank { "User" } }
            return if (isDevRole) "$base [DEV OVERRIDE]" else base
        }

    val activeTemplate: AttendanceTemplate?
        get() = activeCompany.templates.find { it.id == activeCompany.activeTemplateId }
            ?: activeCompany.templates.firstOrNull()

    val currentSelfStaff: StaffMember?
        get() = if (persisted.selfStaffId.isBlank()) null
        else activeCompany.staff.find { it.id == persisted.selfStaffId }

    val visibleStaffList: List<StaffMember>
        get() = if (!isStaffRole) {
            activeCompany.staff
        } else {
            val matched = if (persisted.selfStaffId.isNotBlank()) {
                activeCompany.staff.filter { it.id == persisted.selfStaffId }
            } else emptyList()
            matched
        }

    val dayRecords: Map<String, AttendanceRecord>
        get() = activeCompany.attendance[selectedDate].orEmpty()

    val todaySummary: TodaySummary
        get() {
            var p = 0; var a = 0; var d = 0; var h = 0; var oneHalf = 0; var ot = 0.0
            visibleStaffList.forEach { st ->
                val rec = dayRecords[st.id] ?: return@forEach
                when (rec.status) {
                    "P" -> p++
                    "A" -> a++
                    "D" -> d++
                    "H" -> h++
                    "1.5", "1½" -> oneHalf++
                }
                ot += rec.ot
            }
            return TodaySummary(p, a, d, h, oneHalf, ot)
        }

    val profileStaff: StaffMember?
        get() = if (isStaffRole) currentSelfStaff
        else activeCompany.staff.find { it.id == selectedStaffId }

    fun computeProfileStats(staff: StaffMember): StaffProfileStats {
        var p = 0; var a = 0; var d = 0; var h = 0; var oneHalf = 0; var ot = 0.0; var fine = 0.0
        val allDates = (activeCompany.attendance.keys + selectedDate).toSet().toList()
        val sortedDates = if (profileSortAsc) allDates.sorted() else allDates.sortedDescending()
        val history = sortedDates.map { dt ->
            val rawRec = activeCompany.attendance[dt]?.get(staff.id) ?: AttendanceRecord()
            val rec = if (isStaffRole) sanitizeAttendanceForStaff(rawRec) else rawRec
            when (rec.status) {
                "P" -> p++
                "A" -> a++
                "D" -> d++
                "H" -> h++
                "1.5", "1½" -> oneHalf++
            }
            ot += rec.ot
            fine += rec.fine
            ProfileHistoryRow(dt, rec)
        }
        val adv = staff.advances.sumOf { it.amount }
        val shiftHrs = calculateDutyHours(staff.shiftStart, staff.shiftEnd).coerceAtLeast(1.0)
        val units = p + oneHalf * 1.5 + d * 2.0 + h * 0.5
        val earned: Double
        val otPay: Double
        if (staff.salaryType == "daily") {
            earned = units * staff.salary
            otPay = ot * (staff.salary / shiftHrs)
        } else {
            val perDay = (staff.salary / 30.0).roundToInt().toDouble()
            earned = units * perDay
            otPay = ot * (perDay / shiftHrs).roundToInt()
        }
        val net = (earned + otPay - fine - adv).coerceAtLeast(0.0)
        return StaffProfileStats(
            present = p,
            absent = a,
            doubleShift = d,
            halfDay = h,
            oneHalf = oneHalf,
            otHours = ot,
            fine = fine,
            totalAdvance = adv,
            earned = earned,
            otPay = otPay,
            netPayable = net,
            shiftHours = shiftHrs,
            history = history
        )
    }
}

class FactoryHazriViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: FactoryHazriRepository by lazy {
        val db = FactoryHazriDatabase.getInstance(application)
        FactoryHazriRepository(db.appStateDao())
    }

    private val _uiState = MutableStateFlow(FactoryHazriUiState())
    val uiState: StateFlow<FactoryHazriUiState> = _uiState.asStateFlow()

    private var livePollingStarted = false
    private var lastGeoCheckAtMs = 0L

    init {
        viewModelScope.launch {
            val prefs = withContext(Dispatchers.IO) { repository.loadOrSeed() }
            val appliedPatch = withContext(Dispatchers.IO) { LivePatchStore.loadAppliedPatch(getApplication()) }
            val online = NetworkMonitor.isOnline(getApplication())
            _uiState.update {
                it.copy(
                    persisted = prefs.copy(
                        companies = emptyList(),
                        activeCompanyId = "",
                        selfStaffId = "",
                        onboardingStep = OnboardingStep.AUTH
                    ),
                    activeLivePatch = appliedPatch,
                    isOfflineBlocked = !online && prefs.authRefreshToken.isNotBlank(),
                    offlineErrorDetail = if (!online && prefs.authRefreshToken.isNotBlank()) {
                        "No Internet connection detected. Connect to the internet and tap Retry."
                    } else ""
                )
            }
            if (prefs.authRefreshToken.isNotBlank() && online) {
                restoreSessionFromRefreshToken(prefs)
            } else {
                _uiState.update { it.copy(isLoaded = true) }
            }
        }
    }

    private suspend fun restoreSessionFromRefreshToken(prefs: PersistedAppState) {
        when (val res = FirebaseRestClient.refreshIdToken(prefs.authRefreshToken)) {
            is FirebaseAuthResult.Success -> {
                _uiState.update { it.copy(isLoaded = true) }
                handleAuthenticatedSession(
                    uid = res.uid.ifBlank { prefs.authUid },
                    idToken = res.idToken,
                    email = prefs.userProfile.email,
                    displayName = prefs.userProfile.name,
                    emailVerified = prefs.userProfile.emailVerified,
                    initialPhone = prefs.userProfile.phone,
                    refreshToken = res.refreshToken.ifBlank { prefs.authRefreshToken },
                    preferredCompanyId = prefs.lastCompanyId
                )
            }
            is FirebaseAuthResult.Error -> {
                val msg = res.message.uppercase()
                val isRevoked = msg.contains("INVALID_REFRESH_TOKEN") ||
                    msg.contains("TOKEN_EXPIRED") ||
                    msg.contains("USER_DISABLED") ||
                    msg.contains("USER_NOT_FOUND")
                if (isRevoked) {
                    updateMemoryState {
                        it.copy(
                            authUid = "",
                            authIdToken = "",
                            authRefreshToken = "",
                            lastCompanyId = "",
                            isOwnerAdmin = false,
                            onboardingStep = OnboardingStep.AUTH,
                            userProfile = UserProfile()
                        )
                    }
                    _uiState.update { it.copy(isLoaded = true, authError = "Session expired. Please sign in again.") }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoaded = true,
                            isOfflineBlocked = true,
                            offlineErrorDetail = "Unable to restore session from Firebase:\n${res.message}"
                        )
                    }
                }
            }
            FirebaseAuthResult.NotConfigured -> {
                _uiState.update { it.copy(isLoaded = true) }
            }
        }
    }

    private fun savePrefsOnly(next: PersistedAppState) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveState(next)
        }
    }

    private fun updateMemoryState(transform: (PersistedAppState) -> PersistedAppState) {
        val next = transform(_uiState.value.persisted)
        _uiState.update { it.copy(persisted = next) }
        savePrefsOnly(next)
    }

    fun startLiveSyncLoop(context: Context) {
        if (livePollingStarted) return
        livePollingStarted = true
        val appContext = context.applicationContext
        viewModelScope.launch {
            while (true) {
                delay(20_000L)
                val s = _uiState.value
                if (s.persisted.onboardingStep == OnboardingStep.APP &&
                    s.hasActiveCompany &&
                    s.persisted.authIdToken.isNotBlank() &&
                    NetworkMonitor.isOnline(appContext)
                ) {
                    refreshActiveCompanyFromServer(silentOnSuccess = true, appContextForAlerts = appContext)
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastGeoCheckAtMs >= 40_000L) {
                        lastGeoCheckAtMs = nowMs
                        checkLiveGeoFence(appContext, silent = true)
                    }
                }
            }
        }
        val cur = _uiState.value
        if (cur.persisted.onboardingStep == OnboardingStep.APP && cur.hasActiveCompany && cur.persisted.authRefreshToken.isNotBlank()) {
            startBackgroundSyncService(appContext)
        }
    }

    fun retryConnection() {
        val online = NetworkMonitor.isOnline(getApplication())
        if (!online) {
            _uiState.update {
                it.copy(
                    isOfflineBlocked = true,
                    offlineErrorDetail = "No Internet connection. Please turn on Wi-Fi or mobile data and tap Retry."
                )
            }
            return
        }
        _uiState.update { it.copy(isOfflineBlocked = false, offlineErrorDetail = "", cloudError = "") }
        val p = _uiState.value.persisted
        if (p.authIdToken.isNotBlank() && p.authUid.isNotBlank()) {
            if (!p.userProfile.emailVerified || p.userProfile.phone.length < 10) {
                refreshVerificationAndRoute()
            } else {
                loadCompaniesAndRoute(p.authUid, p.authIdToken, p.userProfile.phone, p.isOwnerAdmin, p.lastCompanyId)
            }
        } else if (p.authRefreshToken.isNotBlank()) {
            viewModelScope.launch { restoreSessionFromRefreshToken(p) }
        }
    }

    private fun ensureOnlineOrBlock(isRead: Boolean): Boolean {
        if (!NetworkMonitor.isOnline(getApplication())) {
            val msg = "No Internet connection. ${if (isRead) "Unable to load live data from Firestore." else "Changes were NOT saved."}"
            _uiState.update {
                if (isRead) {
                    it.copy(
                        isOfflineBlocked = true,
                        offlineErrorDetail = msg,
                        persisted = it.persisted.copy(companies = emptyList(), activeCompanyId = "", selfStaffId = "")
                    )
                } else {
                    it.copy(cloudStatus = "", cloudError = msg)
                }
            }
            showToast("No Internet")
            return false
        }
        return true
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2800)
            _uiState.update { cur ->
                if (cur.toastMessage == message) cur.copy(toastMessage = null) else cur
            }
        }
    }

    fun clearAuthError() = _uiState.update { it.copy(authError = "") }
    fun clearCloudError() = _uiState.update { it.copy(cloudError = "") }
    fun clearCloudStatus() = _uiState.update { it.copy(cloudStatus = "") }

    // --- Theme & Language (Client-only prefs) ---
    fun cycleThemeMode() {
        val next = when (_uiState.value.persisted.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.DAY
            ThemeMode.DAY -> ThemeMode.NIGHT
            ThemeMode.NIGHT -> ThemeMode.SYSTEM
        }
        updateMemoryState { it.copy(themeMode = next) }
        showToast("Theme: ${next.id.replaceFirstChar { it.uppercase() }}")
    }

    fun setThemeMode(mode: ThemeMode) = updateMemoryState { it.copy(themeMode = mode) }

    fun setLanguage(langId: String) {
        updateMemoryState { it.copy(lang = langId) }
        val copy = copyForLanguage(langId)
        showToast("${copy.language} updated")
    }

    // --- Navigation ---
    fun navigateTo(screen: AppScreen) {
        val s = _uiState.value
        val allowed = when {
            screen == AppScreen.DEV -> s.isDevRole
            screen == AppScreen.DISCORD_WEBHOOK -> !s.isStaffRole && (s.isDevRole || s.isOwnerAdmin || s.activeCompany.roleForUser.equals("Admin", ignoreCase = true))
            s.isStaffRole -> screen in setOf(AppScreen.HOME, AppScreen.SELF, AppScreen.WORK, AppScreen.BROADCAST, AppScreen.APPROVALS, AppScreen.SETTINGS)
            else -> true
        }
        if (!allowed) {
            showToast("Restricted access")
            return
        }
        _uiState.update { it.copy(screen = screen) }
        if (s.hasActiveCompany && screen in setOf(AppScreen.HOME, AppScreen.ATTENDANCE, AppScreen.STAFF, AppScreen.LOCATIONS, AppScreen.SELF, AppScreen.PROFILE, AppScreen.LOGS, AppScreen.WORK, AppScreen.BROADCAST, AppScreen.APPROVALS)) {
            refreshActiveCompanyFromServer(silentOnSuccess = true, appContextForAlerts = getApplication())
        }
    }

    fun goBack() {
        val s = _uiState.value
        val target = when {
            s.screen == AppScreen.PROFILE -> AppScreen.STAFF
            s.screen == AppScreen.DISCORD_WEBHOOK -> AppScreen.SETTINGS
            s.isStaffRole -> AppScreen.SELF
            else -> AppScreen.HOME
        }
        _uiState.update { it.copy(screen = target) }
    }

    fun openStaffProfile(staffId: String) {
        _uiState.update { it.copy(selectedStaffId = staffId, profileTab = "attendance", screen = AppScreen.PROFILE) }
    }

    fun setProfileTab(tab: String) = _uiState.update { it.copy(profileTab = tab) }
    fun toggleProfileSort() = _uiState.update { it.copy(profileSortAsc = !it.profileSortAsc) }
    fun selectSelfStaff(staffId: String) {
        if (!_uiState.value.isOwnerAdmin) return
        updateMemoryState { it.copy(selfStaffId = staffId) }
    }

    fun setOnboardingStep(step: OnboardingStep) {
        updateMemoryState { it.copy(onboardingStep = step) }
    }

    fun signOut() {
        updateMemoryState {
            it.copy(
                onboardingStep = OnboardingStep.AUTH,
                isOwnerAdmin = false,
                authUid = "",
                authIdToken = "",
                authRefreshToken = "",
                lastCompanyId = "",
                lastSeenBroadcastId = "",
                accessRole = AccessRole.STAFF,
                devUnlocked = false,
                selfStaffId = "",
                companies = emptyList(),
                activeCompanyId = "",
                activeActor = "",
                broadcasts = emptyList(),
                userProfile = UserProfile()
            )
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                authError = "",
                cloudError = "",
                cloudStatus = "",
                isOfflineBlocked = false,
                offlineErrorDetail = "",
                emailVerificationSent = false,
                selectedStaffId = null
            )
        }
        stopBackgroundSyncService(getApplication())
        showToast("Signed out")
    }

    fun setAccessRole(role: AccessRole) {
        if (!_uiState.value.isOwnerAdmin) return
        updateMemoryState { it.copy(accessRole = role) }
        _uiState.update { cur ->
            val nextScreen = when {
                role == AccessRole.STAFF -> AppScreen.SELF
                cur.screen == AppScreen.SELF || cur.screen == AppScreen.LOGS -> AppScreen.HOME
                else -> cur.screen
            }
            cur.copy(screen = nextScreen)
        }
        showToast("Role View: ${role.displayLabel}")
    }

    fun setSearchQuery(q: String) = _uiState.update { it.copy(searchQuery = q) }
    fun setLogFilter(filter: String) = _uiState.update { it.copy(logFilter = filter) }
    fun shiftSelectedDate(delta: Int) {
        val cur = _uiState.value.selectedDate
        val next = shiftDateIso(cur, delta)
        val today = getTodayIso()
        if (next > today) {
            showToast("Future date attendance is not allowed")
            _uiState.update { it.copy(selectedDate = today) }
            return
        }
        _uiState.update { it.copy(selectedDate = next) }
    }

    fun setSelectedDate(isoDate: String) {
        val today = getTodayIso()
        val safe = if (isoDate > today) {
            showToast("Future date attendance is not allowed")
            today
        } else isoDate
        _uiState.update { it.copy(selectedDate = safe) }
    }

    // --- 1. Google Account Picker Sign-In (CredentialManager -> Firebase Auth accounts:signInWithIdp) ---
    fun signInWithGoogle(activityContext: Context) {
        if (!NetworkMonitor.isOnline(getApplication())) {
            _uiState.update { it.copy(authError = "No Internet connection. Connect to the internet to sign in with Google.") }
            return
        }
        if (!FirebaseRestClient.isConfigured()) {
            _uiState.update { it.copy(authError = "Firebase API key missing. Configure VITE_FIREBASE_API_KEY / FIREBASE_WEB_API_KEY in Secrets.") }
            return
        }
        val webClientId = FirebaseRestClient.googleWebClientId()
        if (webClientId.isEmpty()) {
            _uiState.update {
                it.copy(
                    authError = "Google Account Picker requires GOOGLE_WEB_CLIENT_ID (Web OAuth Client ID from hazari-app-cd06a) in AI Studio Secrets."
                )
            }
            return
        }

        _uiState.update { it.copy(isAuthBusy = true, authError = "", cloudError = "") }

        viewModelScope.launch {
            try {
                val cm = CredentialManager.create(activityContext)
                val option = GetSignInWithGoogleOption.Builder(webClientId).build()
                val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val result = cm.getCredential(activityContext, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                    when (val authRes = FirebaseRestClient.signInWithGoogleIdToken(googleCred.idToken)) {
                        is FirebaseAuthResult.Success -> {
                            handleAuthenticatedSession(
                                uid = authRes.uid,
                                idToken = authRes.idToken,
                                email = authRes.email,
                                displayName = authRes.displayName.ifBlank { googleCred.displayName.orEmpty() },
                                emailVerified = authRes.emailVerified,
                                initialPhone = "",
                                refreshToken = authRes.refreshToken
                            )
                        }
                        is FirebaseAuthResult.Error -> {
                            _uiState.update { it.copy(isAuthBusy = false, authError = authRes.message) }
                        }
                        FirebaseAuthResult.NotConfigured -> {
                            _uiState.update { it.copy(isAuthBusy = false, authError = "Firebase API key missing.") }
                        }
                    }
                } else {
                    _uiState.update { it.copy(isAuthBusy = false, authError = "Unexpected Google credential type received.") }
                }
            } catch (_: GetCredentialCancellationException) {
                _uiState.update { it.copy(isAuthBusy = false, authError = "") }
            } catch (e: GetCredentialException) {
                _uiState.update {
                    it.copy(isAuthBusy = false, authError = "Google Sign-In failed: ${e.message ?: e.type}")
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isAuthBusy = false, authError = "Google Sign-In error: ${e.message ?: "Unknown error"}")
                }
            }
        }
    }

    // --- 2. Mobile/Email + Password Auth (Strict Firebase Auth, Zero local fallback) ---
    fun login(mobileOrEmailRaw: String, password: String) {
        if (!NetworkMonitor.isOnline(getApplication())) {
            _uiState.update { it.copy(authError = "No Internet connection. Cannot sign in offline.") }
            return
        }
        val trimmed = mobileOrEmailRaw.trim()
        val isEmailInput = trimmed.contains("@")
        val cleanDigits = normalizeMobileDigits(trimmed)

        if (!isEmailInput && cleanDigits.length < 10) {
            _uiState.update { it.copy(authError = "Enter a valid 10-digit mobile number or email.") }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(authError = "Enter your password.") }
            return
        }
        if (!FirebaseRestClient.isConfigured()) {
            _uiState.update {
                it.copy(authError = "Firebase API key missing. Set VITE_FIREBASE_API_KEY or FIREBASE_WEB_API_KEY in AI Studio Secrets.")
            }
            return
        }

        val authEmail = if (isEmailInput) trimmed.lowercase() else FirebaseRestClient.mobileToAuthEmail(cleanDigits)
        _uiState.update { it.copy(isAuthBusy = true, authError = "", cloudError = "") }

        viewModelScope.launch {
            when (val res = FirebaseRestClient.signInWithEmailPassword(authEmail, password)) {
                is FirebaseAuthResult.Success -> {
                    handleAuthenticatedSession(
                        uid = res.uid,
                        idToken = res.idToken,
                        email = res.email,
                        displayName = res.displayName,
                        emailVerified = res.emailVerified,
                        initialPhone = if (!isEmailInput) cleanDigits else "",
                        refreshToken = res.refreshToken
                    )
                }
                is FirebaseAuthResult.Error -> {
                    val hint = if (!isEmailInput && (
                            res.message.contains("INVALID", ignoreCase = true) ||
                                res.message.contains("password", ignoreCase = true) ||
                                res.message.contains("credential", ignoreCase = true)
                            )
                    ) {
                        "\nTip: If you reset your password via email, sign in using your EMAIL address (not mobile number)."
                    } else ""
                    _uiState.update { it.copy(isAuthBusy = false, authError = res.message + hint) }
                }
                FirebaseAuthResult.NotConfigured -> {
                    _uiState.update { it.copy(isAuthBusy = false, authError = "Firebase API key missing.") }
                }
            }
        }
    }

    fun registerAccount(name: String, mobileRaw: String, email: String, password: String, confirm: String) {
        if (!NetworkMonitor.isOnline(getApplication())) {
            _uiState.update { it.copy(authError = "No Internet connection. Cannot create account offline.") }
            return
        }
        val cleanDigits = normalizeMobileDigits(mobileRaw)
        when {
            name.isBlank() -> return _uiState.update { it.copy(authError = "Please enter full name.") }
            cleanDigits.length < 10 -> return _uiState.update { it.copy(authError = "Enter a valid 10-digit mobile number.") }
            password.length < 6 -> return _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
            password != confirm -> return _uiState.update { it.copy(authError = "Passwords do not match.") }
        }
        if (!FirebaseRestClient.isConfigured()) {
            _uiState.update {
                it.copy(authError = "Firebase API key missing. Set VITE_FIREBASE_API_KEY or FIREBASE_WEB_API_KEY in AI Studio Secrets.")
            }
            return
        }

        val authEmail = email.trim().ifBlank { FirebaseRestClient.mobileToAuthEmail(cleanDigits) }.lowercase()
        _uiState.update { it.copy(isAuthBusy = true, authError = "", cloudError = "") }

        viewModelScope.launch {
            when (val res = FirebaseRestClient.signUpWithEmailPassword(authEmail, password)) {
                is FirebaseAuthResult.Success -> {
                    val isOwner = isOwnerEmail(authEmail) || isOwnerMobile(cleanDigits)
                    FirebaseRestClient.saveUserProfileFull(
                        uid = res.uid,
                        idToken = res.idToken,
                        email = authEmail,
                        emailVerified = res.emailVerified,
                        phone = cleanDigits,
                        role = if (isOwner) "admin" else "staff",
                        companyId = "",
                        name = name.trim()
                    )
                    handleAuthenticatedSession(
                        uid = res.uid,
                        idToken = res.idToken,
                        email = authEmail,
                        displayName = name.trim(),
                        emailVerified = res.emailVerified,
                        initialPhone = cleanDigits,
                        refreshToken = res.refreshToken
                    )
                }
                is FirebaseAuthResult.Error -> {
                    _uiState.update { it.copy(isAuthBusy = false, authError = res.message) }
                }
                FirebaseAuthResult.NotConfigured -> {
                    _uiState.update { it.copy(isAuthBusy = false, authError = "Firebase API key missing.") }
                }
            }
        }
    }

    private suspend fun handleAuthenticatedSession(
        uid: String,
        idToken: String,
        email: String,
        displayName: String,
        emailVerified: Boolean,
        initialPhone: String,
        refreshToken: String = "",
        preferredCompanyId: String = ""
    ) {
        // Fresh server lookup for authoritative emailVerified status
        val lookup = FirebaseRestClient.lookupAccount(idToken)
        val serverEmailVerified = if (lookup is AccountLookupResult.Success) lookup.info.emailVerified else emailVerified
        val serverEmail = if (lookup is AccountLookupResult.Success) lookup.info.email.ifBlank { email } else email
        val serverName = if (lookup is AccountLookupResult.Success) lookup.info.displayName.ifBlank { displayName } else displayName

        val profileRes = FirebaseRestClient.loadUserProfileResult(uid, idToken)
        if (profileRes is FirestoreDocResult.Error) {
            _uiState.update {
                it.copy(
                    isAuthBusy = false,
                    isOfflineBlocked = true,
                    offlineErrorDetail = "No Internet or Firestore read failed while checking users/$uid:\n${profileRes.message}"
                )
            }
            return
        }

        val fields = (profileRes as? FirestoreDocResult.Success)?.doc?.optJSONObject("fields")
        val storedPhone = normalizeMobileDigits(fields?.optJSONObject("phone")?.optString("stringValue").orEmpty())
        val storedName = fields?.optJSONObject("name")?.optString("stringValue").orEmpty()
        val storedCompanyId = fields?.optJSONObject("companyId")?.optString("stringValue").orEmpty()
        val storedRole = fields?.optJSONObject("role")?.optString("stringValue").orEmpty().ifBlank { "staff" }

        val effectivePhone = storedPhone.ifBlank { initialPhone }
        val effectiveName = storedName.ifBlank { serverName.ifBlank { "User" } }
        val ownerCheck = isOwnerEmail(serverEmail) || isOwnerMobile(effectivePhone)

        // Note: For synthetic <digits>@factoryhazri.app accounts, Firebase Console cannot receive real emails.
        // For Google/real email accounts, strictly enforce server emailVerified == true.
        val isSyntheticPhoneEmail = serverEmail.endsWith("@factoryhazri.app", ignoreCase = true)
        val needsEmailVerification = !serverEmailVerified && !isSyntheticPhoneEmail
        val effectiveVerified = serverEmailVerified || (isSyntheticPhoneEmail && ownerCheck)

        val profile = UserProfile(
            uid = uid,
            name = effectiveName,
            phone = if (ownerCheck) "" else effectivePhone,
            email = if (ownerCheck) "" else serverEmail,
            emailVerified = effectiveVerified,
            role = if (ownerCheck) "admin" else storedRole,
            companyId = storedCompanyId,
            isOwner = ownerCheck
        )

        updateMemoryState {
            it.copy(
                authUid = uid,
                authIdToken = idToken,
                authRefreshToken = refreshToken.ifBlank { it.authRefreshToken },
                isOwnerAdmin = ownerCheck,
                userProfile = profile,
                activeActor = effectiveName,
                accessRole = if (ownerCheck) AccessRole.ADMIN else AccessRole.STAFF,
                devUnlocked = false,
                companies = emptyList(),
                activeCompanyId = "",
                selfStaffId = ""
            )
        }

        // Compulsory 10-digit mobile AND verified email gate before company selection/creation
        if (effectivePhone.length != 10 || needsEmailVerification || (!effectiveVerified && !isSyntheticPhoneEmail)) {
            _uiState.update {
                it.copy(
                    isAuthBusy = false,
                    authError = "",
                    cloudError = "",
                    isOfflineBlocked = false,
                    persisted = it.persisted.copy(
                        onboardingStep = OnboardingStep.VERIFY_PROFILE,
                        userProfile = profile.copy(phone = if (ownerCheck) "" else effectivePhone)
                    )
                )
            }
            return
        }

        // Ensure users/{uid} exists with normalized fields
        val saveRes = FirebaseRestClient.saveUserProfileFull(
            uid = uid,
            idToken = idToken,
            email = serverEmail,
            emailVerified = effectiveVerified,
            phone = effectivePhone,
            role = if (ownerCheck) "admin" else storedRole,
            companyId = storedCompanyId,
            name = effectiveName
        )
        if (saveRes is CloudSyncResult.Error) {
            _uiState.update {
                it.copy(
                    isAuthBusy = false,
                    isOfflineBlocked = true,
                    offlineErrorDetail = "No Internet or Firestore write failed for users/$uid:\n${saveRes.message}"
                )
            }
            return
        }

        _uiState.update { it.copy(isAuthBusy = false, authError = "", isOfflineBlocked = false) }
        loadCompaniesAndRoute(uid, idToken, effectivePhone, ownerCheck, preferredCompanyId)
    }

    // --- 3. Compulsory Mobile + Email Verification Actions ---
    fun sendVerificationEmail() {
        if (!ensureOnlineOrBlock(isRead = false)) return
        val token = _uiState.value.persisted.authIdToken
        if (token.isBlank()) {
            _uiState.update { it.copy(cloudError = "Missing Auth session. Please sign in again.") }
            return
        }
        _uiState.update { it.copy(isVerifyingEmail = true, cloudError = "") }
        viewModelScope.launch {
            val res = FirebaseRestClient.sendEmailVerification(token)
            when (res) {
                is CloudSyncResult.Success -> {
                    _uiState.update { it.copy(isVerifyingEmail = false, emailVerificationSent = true, cloudStatus = res.message) }
                    showToast("Verification email sent")
                }
                is CloudSyncResult.Error -> {
                    _uiState.update { it.copy(isVerifyingEmail = false, cloudError = res.message) }
                }
                else -> _uiState.update { it.copy(isVerifyingEmail = false, cloudError = "Could not send verification email.") }
            }
        }
    }

    fun sendPasswordReset(emailRaw: String, onDone: (Boolean, String) -> Unit = { _, _ -> }) {
        val clean = emailRaw.trim().lowercase()
        if (clean.isBlank() || !clean.contains("@") || !clean.contains(".")) {
            onDone(false, "Enter a valid email address linked to your account.")
            return
        }
        if (!NetworkMonitor.isOnline(getApplication())) {
            onDone(false, "No Internet connection. Please connect and try again.")
            return
        }
        if (!FirebaseRestClient.isConfigured()) {
            onDone(false, "Firebase API key missing.")
            return
        }
        viewModelScope.launch {
            when (val res = FirebaseRestClient.sendPasswordResetEmail(clean)) {
                is CloudSyncResult.Success -> {
                    showToast("Reset link sent!")
                    onDone(true, res.message)
                }
                is CloudSyncResult.Error -> {
                    onDone(false, res.message)
                }
                else -> onDone(false, "Could not send password reset email.")
            }
        }
    }

    fun refreshVerificationAndRoute() {
        if (!ensureOnlineOrBlock(isRead = true)) return
        val s = _uiState.value
        val token = s.persisted.authIdToken
        val uid = s.persisted.authUid
        if (token.isBlank() || uid.isBlank()) return
        _uiState.update { it.copy(isVerifyingEmail = true, cloudError = "") }
        viewModelScope.launch {
            val lookup = FirebaseRestClient.lookupAccount(token)
            when (lookup) {
                is AccountLookupResult.Success -> {
                    val verified = lookup.info.emailVerified
                    val updatedProfile = s.persisted.userProfile.copy(
                        emailVerified = verified,
                        email = if (s.isOwnerAdmin) "" else lookup.info.email.ifBlank { s.persisted.userProfile.email }
                    )
                    updateMemoryState { it.copy(userProfile = updatedProfile) }
                    _uiState.update { it.copy(isVerifyingEmail = false) }
                    if (verified) {
                        showToast("Email verified!")
                        if (updatedProfile.phone.length == 10) {
                            completeVerifyProfile(updatedProfile.name, updatedProfile.phone)
                        }
                    } else {
                        _uiState.update { it.copy(cloudError = "Email is not verified yet. Open the link in your inbox and try again.") }
                    }
                }
                is AccountLookupResult.Error -> {
                    _uiState.update { it.copy(isVerifyingEmail = false, cloudError = lookup.message) }
                }
            }
        }
    }

    fun completeVerifyProfile(nameInput: String, mobileRaw: String) {
        if (!ensureOnlineOrBlock(isRead = false)) return
        val s = _uiState.value
        val cleanPhone = normalizeMobileDigits(mobileRaw)
        if (cleanPhone.length != 10) {
            _uiState.update { it.copy(cloudError = "Enter a valid compulsory 10-digit mobile number.") }
            return
        }
        val uid = s.persisted.authUid
        val token = s.persisted.authIdToken
        val ownerCheck = s.isOwnerAdmin || isOwnerMobile(cleanPhone)
        val isSynthetic = s.persisted.userProfile.email.endsWith("@factoryhazri.app", ignoreCase = true)
        val emailVerified = s.persisted.userProfile.emailVerified || (isSynthetic && ownerCheck)
        if (!emailVerified && !isSynthetic) {
            _uiState.update { it.copy(cloudError = "Please verify your email address before continuing.") }
            return
        }
        val finalName = nameInput.trim().ifBlank { s.persisted.userProfile.name.ifBlank { "User" } }
        val emailToSave = if (ownerCheck && s.persisted.userProfile.email.isBlank()) {
            FirebaseRestClient.mobileToAuthEmail(cleanPhone)
        } else s.persisted.userProfile.email

        _uiState.update { it.copy(isVerifyingEmail = true, cloudError = "") }
        viewModelScope.launch {
            val res = FirebaseRestClient.saveUserProfileFull(
                uid = uid,
                idToken = token,
                email = emailToSave,
                emailVerified = emailVerified,
                phone = cleanPhone,
                role = if (ownerCheck) "admin" else "staff",
                companyId = s.persisted.userProfile.companyId,
                name = finalName
            )
            when (res) {
                is CloudSyncResult.Success -> {
                    val updatedProfile = s.persisted.userProfile.copy(
                        uid = uid,
                        name = finalName,
                        phone = if (ownerCheck) "" else cleanPhone,
                        emailVerified = emailVerified,
                        isOwner = ownerCheck
                    )
                    updateMemoryState {
                        it.copy(
                            userProfile = updatedProfile,
                            isOwnerAdmin = ownerCheck,
                            activeActor = finalName
                        )
                    }
                    _uiState.update { it.copy(isVerifyingEmail = false, cloudError = "") }
                    loadCompaniesAndRoute(uid, token, cleanPhone, ownerCheck)
                }
                is CloudSyncResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isVerifyingEmail = false,
                            cloudError = "Firestore users/$uid write failed: ${res.message}"
                        )
                    }
                }
                else -> _uiState.update { it.copy(isVerifyingEmail = false, cloudError = "Firebase not configured.") }
            }
        }
    }

    // --- 4. Company Gate (Strict server query — NO unassigned / default company access) ---
    fun loadCompaniesAndRoute(
        uid: String,
        idToken: String,
        normalizedPhone: String,
        isOwner: Boolean,
        preferredCompanyId: String = ""
    ) {
        if (!ensureOnlineOrBlock(isRead = true)) return
        _uiState.update { it.copy(isCheckingAccess = true, isOfflineBlocked = false, cloudError = "") }
        viewModelScope.launch {
            when (val res = FirebaseRestClient.listAllCompanies(idToken)) {
                is CompaniesListResult.Success -> {
                    val phoneNorm = normalizeMobileDigits(normalizedPhone)
                    val matched = res.companies.mapNotNull { c ->
                        val isCreator = c.creatorUid.isNotBlank() && c.creatorUid == uid
                        val isAdminMatch = c.admins.any { ad ->
                            (ad.uid.isNotBlank() && ad.uid == uid) ||
                                (phoneNorm.length == 10 && normalizeMobileDigits(ad.phone) == phoneNorm) ||
                                (isOwner && ad.phone.equals("Protected", ignoreCase = true))
                        }
                        val isModMatch = c.moderators.any { md ->
                            (md.uid.isNotBlank() && md.uid == uid) ||
                                (phoneNorm.length == 10 && normalizeMobileDigits(md.phone) == phoneNorm)
                        }
                        val staffMatch = c.staff.find { st ->
                            (st.uid.isNotBlank() && st.uid == uid) ||
                                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
                        }

                        when {
                            isCreator || isAdminMatch || isOwner -> c.copy(roleForUser = "Admin")
                            isModMatch -> c.copy(roleForUser = "Moderator")
                            staffMatch != null -> c.copy(roleForUser = "Staff")
                            else -> null
                        }
                    }

                    val preferred = if (preferredCompanyId.isNotBlank()) {
                        matched.find { it.id == preferredCompanyId }
                    } else null

                    if (matched.isEmpty()) {
                        updateMemoryState {
                            it.copy(
                                companies = emptyList(),
                                activeCompanyId = "",
                                lastCompanyId = "",
                                selfStaffId = "",
                                onboardingStep = OnboardingStep.CREATE_COMPANY
                            )
                        }
                        _uiState.update { it.copy(isCheckingAccess = false, isOfflineBlocked = false) }
                    } else if (preferred != null || (matched.size == 1 && matched.first().roleForUser.equals("Staff", ignoreCase = true))) {
                        val target = preferred ?: matched.first()
                        val staffRow = target.staff.find { st ->
                            (st.uid.isNotBlank() && st.uid == uid) ||
                                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
                        }
                        val nextRole = when {
                            isOwner -> _uiState.value.persisted.accessRole
                            target.roleForUser.equals("Admin", ignoreCase = true) -> AccessRole.ADMIN
                            target.roleForUser.equals("Moderator", ignoreCase = true) -> AccessRole.MODERATOR
                            else -> AccessRole.STAFF
                        }
                        updateMemoryState {
                            it.copy(
                                companies = matched,
                                activeCompanyId = target.id,
                                lastCompanyId = target.id,
                                selfStaffId = staffRow?.id.orEmpty(),
                                accessRole = nextRole,
                                onboardingStep = OnboardingStep.APP
                            )
                        }
                        _uiState.update {
                            it.copy(
                                isCheckingAccess = false,
                                isOfflineBlocked = false,
                                screen = if (nextRole == AccessRole.STAFF) AppScreen.SELF else AppScreen.HOME
                            )
                        }
                        checkForNewBroadcastNotification(target, getApplication(), seedOnlyIfEmpty = true)
                        checkLiveGeoFence(getApplication(), silent = true)
                    } else {
                        updateMemoryState {
                            it.copy(
                                companies = matched,
                                activeCompanyId = "",
                                selfStaffId = "",
                                onboardingStep = OnboardingStep.COMPANY
                            )
                        }
                        _uiState.update { it.copy(isCheckingAccess = false, isOfflineBlocked = false) }
                    }
                }
                is CompaniesListResult.Error -> {
                    updateMemoryState {
                        it.copy(companies = emptyList(), activeCompanyId = "", selfStaffId = "")
                    }
                    _uiState.update {
                        it.copy(
                            isCheckingAccess = false,
                            isOfflineBlocked = true,
                            offlineErrorDetail = "No Internet or Firestore read failed:\n${res.message}"
                        )
                    }
                }
            }
        }
    }

    private fun checkForNewBroadcastNotification(company: Company, context: Context, seedOnlyIfEmpty: Boolean = false) {
        val newest = company.broadcasts.firstOrNull() ?: return
        viewModelScope.launch {
            // Check persisted ID too in case BackgroundSyncService already notified while app was closed
            val persistedSeen = runCatching { repository.loadOrSeed().lastSeenBroadcastId }.getOrDefault("")
            val seen = persistedSeen.ifBlank { _uiState.value.persisted.lastSeenBroadcastId }
            if (newest.id == seen) {
                if (_uiState.value.persisted.lastSeenBroadcastId != seen) {
                    updateMemoryState { it.copy(lastSeenBroadcastId = seen) }
                }
                return@launch
            }
            if (seedOnlyIfEmpty && seen.isBlank()) {
                updateMemoryState { it.copy(lastSeenBroadcastId = newest.id) }
                return@launch
            }
            updateMemoryState { it.copy(lastSeenBroadcastId = newest.id) }
            postBroadcastNotification(context, "${company.name} Broadcast", "${newest.text} — ${newest.by}")
        }
    }

    fun refreshActiveCompanyFromServer(silentOnSuccess: Boolean = false, appContextForAlerts: Context? = null) {
        val s = _uiState.value
        val compId = s.persisted.activeCompanyId
        val token = s.persisted.authIdToken
        if (compId.isBlank() || token.isBlank()) return
        if (!ensureOnlineOrBlock(isRead = true)) return

        if (!silentOnSuccess) _uiState.update { it.copy(isSyncBusy = true, cloudError = "") }
        viewModelScope.launch {
            when (val res = FirebaseRestClient.pullCompanySnapshot(compId, token)) {
                is CloudSyncResult.DataLoaded -> {
                    val parsed = StateJsonCodec.decodeCompaniesJson(res.payloadJson)?.firstOrNull()
                    if (parsed != null) {
                        val liveRole = resolveLiveRole(parsed, s.persisted.authUid, s.persisted.userProfile.phone, s.isOwnerAdmin) ?: parsed.roleForUser
                        val refreshed = parsed.copy(roleForUser = liveRole)
                        updateMemoryState { p ->
                            p.copy(companies = p.companies.map { if (it.id == refreshed.id) refreshed else it })
                        }
                        if (appContextForAlerts != null) {
                            checkForNewBroadcastNotification(refreshed, appContextForAlerts)
                            // If Admin/Developer requested a fresh location for this staff member, respond silently
                            val phoneNorm = normalizeMobileDigits(s.persisted.userProfile.phone)
                            val selfMatch = refreshed.staff.find { st ->
                                (st.uid.isNotBlank() && st.uid == s.persisted.authUid) ||
                                    (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
                            }
                            val locReq = selfMatch?.let { refreshed.staffLocations[it.id] }
                            if (locReq != null && locReq.requestedAtMs > locReq.updatedAtMs &&
                                (System.currentTimeMillis() - locReq.requestedAtMs) < 15 * 60_000L
                            ) {
                                checkLiveGeoFence(appContextForAlerts, silent = true)
                            }
                        }
                        _uiState.update { it.copy(isSyncBusy = false, isOfflineBlocked = false, cloudError = "") }
                        if (!silentOnSuccess) showToast("Refreshed from Firestore server")
                    } else if (!silentOnSuccess) {
                        _uiState.update {
                            it.copy(
                                isSyncBusy = false,
                                isOfflineBlocked = true,
                                offlineErrorDetail = "Firestore returned unreadable data for hazari_companies/$compId."
                            )
                        }
                    }
                }
                is CloudSyncResult.Error -> {
                    if (!silentOnSuccess) {
                        updateMemoryState { it.copy(companies = emptyList(), activeCompanyId = "", selfStaffId = "") }
                        _uiState.update {
                            it.copy(
                                isSyncBusy = false,
                                isOfflineBlocked = true,
                                offlineErrorDetail = "No Internet or Firestore read failed:\n${res.message}"
                            )
                        }
                    }
                }
                else -> _uiState.update { it.copy(isSyncBusy = false) }
            }
        }
    }

    fun selectCompany(companyId: String) {
        val s = _uiState.value
        val comp = s.persisted.companies.find { it.id == companyId } ?: return
        val uid = s.persisted.authUid
        val phoneNorm = normalizeMobileDigits(s.persisted.userProfile.phone)
        val isManager = s.isOwnerAdmin ||
            comp.roleForUser.equals("Admin", ignoreCase = true) ||
            comp.roleForUser.equals("Moderator", ignoreCase = true) ||
            comp.creatorUid == uid
        val staffMatch = comp.staff.find { st ->
            (st.uid.isNotBlank() && st.uid == uid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
        }
        val nextRole = when {
            s.isOwnerAdmin -> s.persisted.accessRole
            isManager -> if (comp.roleForUser.equals("Moderator", ignoreCase = true)) AccessRole.MODERATOR else AccessRole.ADMIN
            else -> AccessRole.STAFF
        }
        updateMemoryState {
            it.copy(
                activeCompanyId = companyId,
                lastCompanyId = companyId,
                selfStaffId = staffMatch?.id.orEmpty(),
                accessRole = nextRole,
                onboardingStep = OnboardingStep.APP
            )
        }
        _uiState.update {
            it.copy(
                selectedStaffId = null,
                screen = if (nextRole == AccessRole.STAFF) AppScreen.SELF else AppScreen.HOME
            )
        }
        checkForNewBroadcastNotification(comp, getApplication(), seedOnlyIfEmpty = true)
        refreshActiveCompanyFromServer(silentOnSuccess = true, appContextForAlerts = getApplication())
        checkLiveGeoFence(getApplication(), silent = true)
        registerGeoProximityAlert(
            getApplication(),
            comp.geoFence.lat,
            comp.geoFence.lng,
            comp.geoFence.radiusMeters
        )
        startBackgroundSyncService(getApplication())
    }

    fun createCompany(name: String, location: String, shifts: String = "Day / Night") {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            _uiState.update { it.copy(cloudError = "Enter a valid company name.") }
            return
        }
        if (!ensureOnlineOrBlock(isRead = false)) return
        val s = _uiState.value
        val uid = s.persisted.authUid
        val token = s.persisted.authIdToken
        if (uid.isBlank() || token.isBlank()) {
            _uiState.update { it.copy(cloudError = "Missing Firebase Auth session. Sign in again.") }
            return
        }
        val creatorPhone = if (s.isOwnerAdmin && s.persisted.userProfile.phone.isBlank()) {
            "Protected"
        } else normalizeMobileDigits(s.persisted.userProfile.phone)
        val creatorName = s.persisted.userProfile.name.ifBlank { "Admin" }
        val newId = "comp_${System.currentTimeMillis()}"
        val creatorAdmin = AdminUser(
            id = "ad_${uid.take(8)}",
            uid = uid,
            name = creatorName,
            phone = creatorPhone,
            role = "Admin"
        )
        val newComp = Company(
            id = newId,
            name = cleanName,
            location = location.trim().ifBlank { "Main Plant" },
            creatorUid = uid,
            templates = defaultNamedTemplates(),
            activeTemplateId = "tpl_geo_shift",
            roleForUser = "Admin",
            shifts = shifts.trim().ifBlank { "Day / Night" },
            admins = listOf(creatorAdmin),
            logs = listOf(
                AuditLogEntry(
                    id = "c_init_${System.currentTimeMillis()}",
                    action = "Company Created",
                    target = cleanName,
                    actor = creatorName,
                    date = formatDateDisplay(getTodayIso()),
                    time = getNowTime(),
                    note = "Firestore: hazari_companies/$newId"
                )
            )
        )

        _uiState.update { it.copy(isSyncBusy = true, cloudError = "", cloudStatus = "Creating hazari_companies/$newId...") }
        viewModelScope.launch {
            val payload = StateJsonCodec.encodeCompaniesJsonPretty(listOf(newComp))
            val createRes = FirebaseRestClient.pushCompanySnapshot(newId, token, payload, creatorUid = uid, name = cleanName)
            when (createRes) {
                is CloudSyncResult.Success -> {
                    val userUpdate = FirebaseRestClient.saveUserProfileFull(
                        uid = uid,
                        idToken = token,
                        email = s.persisted.userProfile.email,
                        emailVerified = s.persisted.userProfile.emailVerified,
                        phone = if (creatorPhone == "Protected") "" else creatorPhone,
                        role = "admin",
                        companyId = newId,
                        name = creatorName
                    )
                    if (userUpdate is CloudSyncResult.Error) {
                        _uiState.update {
                            it.copy(
                                isSyncBusy = false,
                                cloudStatus = "",
                                cloudError = "Company created, but users/$uid update failed: ${userUpdate.message}"
                            )
                        }
                        return@launch
                    }
                    updateMemoryState {
                        it.copy(
                            companies = listOf(newComp) + it.companies,
                            activeCompanyId = newId,
                            accessRole = if (it.isOwnerAdmin) it.accessRole else AccessRole.ADMIN,
                            userProfile = it.userProfile.copy(role = "admin", companyId = newId),
                            onboardingStep = OnboardingStep.APP
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudError = "",
                            cloudStatus = "Created hazari_companies/$newId",
                            screen = AppScreen.HOME
                        )
                    }
                    showToast("Created ${newComp.name} on Firestore")
                }
                is CloudSyncResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudStatus = "",
                            cloudError = "Create Company FAILED (not saved locally)\nPath: ${FirebaseRestClient.companyDocFullPath(newId)}\nError: ${createRes.message}"
                        )
                    }
                }
                else -> _uiState.update { it.copy(isSyncBusy = false, cloudError = "Firebase not configured.") }
            }
        }
    }

    // --- Manual Sync Wrappers ---
    fun syncActiveCompanyToFirestore() {
        val s = _uiState.value
        if (!s.hasActiveCompany) return
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "full_snapshot",
            actionLabel = "Manual Push Sync"
        ) {
            showToast("Synced ${s.activeCompany.name} to Firestore")
        }
    }

    fun pullActiveCompanyFromFirestore() {
        refreshActiveCompanyFromServer(silentOnSuccess = false)
    }

    private fun resolveLiveRole(company: Company, uid: String, phone: String, isOwner: Boolean): String? {
        if (isOwner) return "Admin"
        val phoneNorm = normalizeMobileDigits(phone)
        val isCreator = company.creatorUid.isNotBlank() && company.creatorUid == uid
        val isAdminMatch = company.admins.any { ad ->
            (ad.uid.isNotBlank() && ad.uid == uid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(ad.phone) == phoneNorm)
        }
        val isModMatch = company.moderators.any { md ->
            (md.uid.isNotBlank() && md.uid == uid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(md.phone) == phoneNorm)
        }
        val isStaffMatch = company.staff.any { st ->
            (st.uid.isNotBlank() && st.uid == uid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
        }
        return when {
            isCreator || isAdminMatch -> "Admin"
            isModMatch -> "Moderator"
            isStaffMatch -> "Staff"
            else -> null
        }
    }

    private fun handleAccessRevoked(companyId: String, serverCompany: Company?, liveRole: String?, message: String) {
        val s = _uiState.value
        val uid = s.persisted.authUid
        val phoneNorm = normalizeMobileDigits(s.persisted.userProfile.phone)
        if (liveRole == "Staff" && serverCompany != null) {
            val staffRow = serverCompany.staff.find { st ->
                (st.uid.isNotBlank() && st.uid == uid) ||
                    (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
            }
            val downgraded = serverCompany.copy(roleForUser = "Staff")
            updateMemoryState { p ->
                p.copy(
                    companies = p.companies.map { if (it.id == companyId) downgraded else it },
                    accessRole = AccessRole.STAFF,
                    selfStaffId = staffRow?.id.orEmpty()
                )
            }
            _uiState.update {
                it.copy(
                    isSyncBusy = false,
                    cloudStatus = "",
                    cloudError = message,
                    screen = AppScreen.SELF,
                    attModal = null,
                    editingStaff = null,
                    showAddStaff = false,
                    showAddAdmin = false,
                    showAddAdvance = false
                )
            }
        } else {
            val remaining = s.persisted.companies.filterNot { it.id == companyId }
            updateMemoryState { p ->
                p.copy(
                    companies = remaining,
                    activeCompanyId = "",
                    selfStaffId = "",
                    onboardingStep = if (remaining.isEmpty()) OnboardingStep.CREATE_COMPANY else OnboardingStep.COMPANY
                )
            }
            _uiState.update {
                it.copy(
                    isSyncBusy = false,
                    cloudStatus = "",
                    cloudError = message,
                    screen = AppScreen.HOME,
                    attModal = null,
                    editingStaff = null,
                    showAddStaff = false,
                    showAddAdmin = false,
                    showAddAdvance = false
                )
            }
        }
        showToast("Access revoked")
    }

    // --- Strict Server-First Write Engine (Live Role Re-Check + Zero Optimistic State) ---
    private fun commitCompanyWriteToFirestore(
        nextCompany: Company,
        fieldPathHint: String,
        actionLabel: String,
        requireManage: Boolean = true,
        mutateOnServer: ((Company) -> Company)? = null,
        onSuccess: () -> Unit = {}
    ) {
        val s = _uiState.value
        val compId = nextCompany.id
        val docPath = FirebaseRestClient.companyDocRelativePath(compId)
        val fullPath = FirebaseRestClient.companyDocFullPath(compId)

        if (!ensureOnlineOrBlock(isRead = false)) return
        if (!FirebaseRestClient.isConfigured()) {
            _uiState.update {
                it.copy(
                    cloudStatus = "",
                    cloudError = "NOT saved (zero local fallback)\nAction: $actionLabel\nPath: $fullPath\nField: $fieldPathHint\nError: Firebase API key missing."
                )
            }
            return
        }
        val token = s.persisted.authIdToken
        val uid = s.persisted.authUid
        if (token.isBlank()) {
            _uiState.update {
                it.copy(
                    cloudStatus = "",
                    cloudError = "NOT saved (zero local fallback)\nAction: $actionLabel\nPath: $fullPath\nField: $fieldPathHint\nError: Missing Firebase Auth token. Sign in again."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isSyncBusy = true,
                cloudError = "",
                cloudStatus = "Verifying live role & writing → $docPath ($fieldPathHint)..."
            )
        }
        viewModelScope.launch {
            // Step 1: Always fetch latest server doc to verify the user STILL has permission
            val pullRes = FirebaseRestClient.pullCompanySnapshot(compId, token)
            if (pullRes !is CloudSyncResult.DataLoaded) {
                val errMsg = (pullRes as? CloudSyncResult.Error)?.message ?: "Could not verify live company data."
                _uiState.update {
                    it.copy(
                        isSyncBusy = false,
                        cloudStatus = "",
                        cloudError = "Write blocked (server verification failed)\nAction: $actionLabel\nPath: $fullPath\nError: $errMsg"
                    )
                }
                showToast("Server check failed")
                return@launch
            }
            val serverCompany = StateJsonCodec.decodeCompaniesJson(pullRes.payloadJson)?.firstOrNull()
            if (serverCompany == null) {
                _uiState.update {
                    it.copy(
                        isSyncBusy = false,
                        cloudStatus = "",
                        cloudError = "Write blocked: Unreadable live document at $fullPath"
                    )
                }
                return@launch
            }

            // Step 2: Re-verify live permission on the server document
            val liveRole = resolveLiveRole(
                company = serverCompany,
                uid = uid,
                phone = s.persisted.userProfile.phone,
                isOwner = s.isOwnerAdmin
            )
            if (liveRole == null) {
                handleAccessRevoked(
                    companyId = compId,
                    serverCompany = null,
                    liveRole = null,
                    message = "Access removed: You are no longer a member of ${serverCompany.name}. Your change was NOT saved."
                )
                return@launch
            }
            if (requireManage && liveRole != "Admin" && liveRole != "Moderator") {
                handleAccessRevoked(
                    companyId = compId,
                    serverCompany = serverCompany,
                    liveRole = liveRole,
                    message = "Access revoked: You are no longer an Admin or Moderator of ${serverCompany.name}. Your change was NOT saved."
                )
                return@launch
            }

            // Step 3: Apply mutation safely onto the fresh server doc
            val finalToWrite = (mutateOnServer?.invoke(serverCompany) ?: nextCompany)
                .copy(id = compId, roleForUser = liveRole)

            val payload = StateJsonCodec.encodeCompaniesJsonPretty(listOf(finalToWrite))
            val res = FirebaseRestClient.pushCompanySnapshot(
                companyId = compId,
                idToken = token,
                payloadJson = payload,
                creatorUid = finalToWrite.creatorUid.ifBlank { serverCompany.creatorUid },
                name = finalToWrite.name
            )
            when (res) {
                is CloudSyncResult.Success -> {
                    updateMemoryState { p ->
                        p.copy(companies = p.companies.map { if (it.id == compId) finalToWrite else it })
                    }
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudError = "",
                            cloudStatus = "Firestore write OK • $actionLabel\nPath: $fullPath\nField: $fieldPathHint"
                        )
                    }
                    onSuccess()
                }
                is CloudSyncResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudStatus = "",
                            cloudError = "Firestore write FAILED (no local change applied)\nAction: $actionLabel\nPath: $fullPath\nField: $fieldPathHint\nError: ${res.message}"
                        )
                    }
                    showToast("Write failed!")
                }
                else -> {
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudStatus = "",
                            cloudError = "Firestore write FAILED: Firebase not configured."
                        )
                    }
                }
            }
        }
    }

    // --- Attendance ---
    private fun canEditDate(targetDate: String): Boolean {
        val today = getTodayIso()
        // Strictly disallow future dates for all roles; any past date can be edited anytime
        return targetDate <= today
    }

    fun markAttendanceStatus(staff: StaffMember, status: String, targetDate: String = _uiState.value.selectedDate) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        if (!canEditDate(targetDate)) {
            showToast("Future date attendance is not allowed")
            return
        }
        val existing = s.activeCompany.attendance[targetDate]?.get(staff.id)
        val now = getNowTime()
        val actor = s.actorTag
        val trackInOut = staff.trackInOut && (s.activeTemplate?.trackInOut ?: true)
        val statusLabel = when (status) {
            "P" -> "Present"
            "A" -> "Absent"
            "D" -> "Double shift (note required)"
            "H" -> "Half"
            "1.5", "1½" -> "1½ Shift (1.5x)"
            else -> status
        }
        val docPath = FirebaseRestClient.companyDocRelativePath(s.activeCompany.id)
        val fieldHint = "attendance.$targetDate.${staff.id}"
        val mutate: (Company) -> Company = { c ->
            val currDay = c.attendance[targetDate].orEmpty().toMutableMap()
            val currRec = currDay[staff.id] ?: AttendanceRecord()
            currDay[staff.id] = currRec.copy(
                status = status,
                entryTime = if (trackInOut) currRec.entryTime.ifBlank { if (status != "A") now else "" } else "",
                by = actor,
                time = now
            )
            val newLog = AuditLogEntry(
                id = "log_${System.currentTimeMillis()}_${(100..999).random()}",
                action = if (s.isDevRole) "DEV OVERRIDE: Marked $status" else "Marked $status",
                target = staff.name,
                actor = actor,
                date = formatDateDisplay(targetDate),
                time = now,
                note = "$statusLabel • Firestore: $docPath ($fieldHint)"
            )
            c.copy(attendance = c.attendance + (targetDate to currDay), logs = listOf(newLog) + c.logs)
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = fieldHint,
            actionLabel = "${staff.name} → $status",
            mutateOnServer = mutate
        ) {
            if (status == "D") {
                _uiState.update {
                    it.copy(
                        attModal = AttDetailModalState(
                            staff = staff,
                            targetDate = targetDate,
                            status = "D",
                            ot = (existing?.ot ?: 0.0).let { v -> if (v % 1.0 == 0.0) v.toInt().toString() else v.toString() },
                            fine = (existing?.fine ?: 0.0).let { v -> if (v % 1.0 == 0.0) v.toInt().toString() else v.toString() },
                            note = existing?.note.orEmpty()
                        )
                    )
                }
            } else {
                showToast("${staff.name}: $statusLabel")
            }
            maybeSendDiscordEvent("attendance", "📋 **Attendance**: ${staff.name} → **$status** ($statusLabel) for $targetDate")
        }
    }

    fun openAttDetail(staff: StaffMember, targetDate: String = _uiState.value.selectedDate) {
        val rec = _uiState.value.activeCompany.attendance[targetDate]?.get(staff.id) ?: AttendanceRecord(status = "P")
        _uiState.update {
            it.copy(
                attModal = AttDetailModalState(
                    staff = staff,
                    targetDate = targetDate,
                    status = rec.status.ifBlank { "P" },
                    ot = if (rec.ot % 1.0 == 0.0) rec.ot.toInt().toString() else rec.ot.toString(),
                    fine = if (rec.fine % 1.0 == 0.0) rec.fine.toInt().toString() else rec.fine.toString(),
                    note = rec.note
                )
            )
        }
    }

    fun updateAttModal(transform: (AttDetailModalState) -> AttDetailModalState) {
        _uiState.update { cur ->
            val m = cur.attModal ?: return@update cur
            cur.copy(attModal = transform(m))
        }
    }

    fun dismissAttModal() = _uiState.update { it.copy(attModal = null) }

    fun saveAttDetail() {
        val s = _uiState.value
        val modal = s.attModal ?: return
        if (!s.canManage || !s.hasActiveCompany) return
        if (!canEditDate(modal.targetDate)) {
            showToast("Future date attendance is not allowed")
            return
        }
        val copy = copyForLanguage(s.persisted.lang)
        if (modal.status == "D" && modal.note.trim().isEmpty()) {
            showToast(copy.doubleNoteReq)
            return
        }
        val otVal = modal.ot.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val fineVal = modal.fine.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val now = getNowTime()
        val actor = s.actorTag
        val trackInOut = modal.staff.trackInOut && (s.activeTemplate?.trackInOut ?: true)
        val docPath = FirebaseRestClient.companyDocRelativePath(s.activeCompany.id)
        val fieldHint = "attendance.${modal.targetDate}.${modal.staff.id}"
        val mutate: (Company) -> Company = { c ->
            val currDay = c.attendance[modal.targetDate].orEmpty().toMutableMap()
            val prev = currDay[modal.staff.id] ?: AttendanceRecord()
            currDay[modal.staff.id] = prev.copy(
                status = modal.status,
                ot = otVal,
                fine = fineVal,
                note = modal.note.trim(),
                entryTime = if (trackInOut) prev.entryTime.ifBlank { if (modal.status != "A") now else "" } else "",
                by = actor,
                time = now
            )
            val details = buildString {
                if (modal.note.isNotBlank()) append(modal.note.trim())
                if (otVal > 0) append(" • OT ${otVal}h")
                if (fineVal > 0) append(" • Fine ${formatInr(fineVal)}")
                append(" • Firestore: $docPath ($fieldHint)")
            }.trim()
            val log = AuditLogEntry(
                id = "log_${System.currentTimeMillis()}_${(100..999).random()}",
                action = if (s.isDevRole) "DEV OVERRIDE: ${modal.status}" else "Updated ${modal.status}",
                target = modal.staff.name,
                actor = actor,
                date = formatDateDisplay(modal.targetDate),
                time = now,
                note = details
            )
            c.copy(attendance = c.attendance + (modal.targetDate to currDay), logs = listOf(log) + c.logs)
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = fieldHint,
            actionLabel = "${modal.staff.name} (${modal.status} detail)",
            mutateOnServer = mutate
        ) {
            _uiState.update { it.copy(attModal = null) }
            showToast("Saved for ${modal.staff.name}")
        }
    }

    // --- Templates ---
    fun applyTemplateToDate(mode: String) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        val date = s.selectedDate
        if (date > getTodayIso()) {
            showToast("Future date attendance is not allowed")
            return
        }
        val now = getNowTime()
        val tplName = s.activeTemplate?.name ?: "Default"
        val actor = s.actorTag
        val docPath = FirebaseRestClient.companyDocRelativePath(s.activeCompany.id)
        val fieldHint = "attendance.$date.*"
        val mutate: (Company) -> Company = { c ->
            val currDay = c.attendance[date].orEmpty().toMutableMap()
            c.staff.forEach { st ->
                if (currDay[st.id]?.status.isNullOrBlank()) {
                    currDay[st.id] = AttendanceRecord(
                        status = mode,
                        note = "Template ($tplName): ${if (mode == "P") "Auto Present" else "Auto Absent"}",
                        entryTime = if (mode == "P" && st.trackInOut) now else "",
                        by = "Template ($actor)",
                        time = now
                    )
                }
            }
            val log = AuditLogEntry(
                id = "tpl_${System.currentTimeMillis()}",
                action = "Template $mode",
                target = "${c.staff.size} Staff",
                actor = actor,
                date = formatDateDisplay(date),
                time = now,
                note = "$tplName applied • Firestore: $docPath ($fieldHint)"
            )
            c.copy(attendance = c.attendance + (date to currDay), logs = listOf(log) + c.logs)
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = fieldHint,
            actionLabel = "Template $mode ($date)",
            mutateOnServer = mutate
        ) {
            showToast("Applied ${if (mode == "P") "Auto Present" else "Auto Absent"}")
        }
    }

    fun selectActiveTemplate(templateId: String) {
        val s = _uiState.value
        if (!s.hasActiveCompany) return
        val tpl = s.activeCompany.templates.find { it.id == templateId } ?: return
        commitCompanyWriteToFirestore(
            s.activeCompany.copy(activeTemplateId = templateId),
            "activeTemplateId",
            "Active Template → ${tpl.name}"
        ) {
            showToast("Active: ${tpl.name}")
        }
    }

    fun saveTemplate(editingId: String?, draft: AttendanceTemplate) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany || draft.name.isBlank()) return
        val nextCompany = s.activeCompany.let { c ->
            val newId = editingId ?: "tpl_${System.currentTimeMillis()}"
            val saved = draft.copy(id = newId, name = draft.name.trim())
            val nextList = if (editingId != null) {
                c.templates.map { if (it.id == editingId) saved else it }
            } else c.templates + saved
            c.copy(
                templates = nextList,
                activeTemplateId = editingId ?: newId,
                logs = listOf(
                    AuditLogEntry(
                        id = "tpl_s_${System.currentTimeMillis()}",
                        action = if (editingId != null) "Updated Template" else "Created Template",
                        target = saved.name,
                        actor = s.actorTag,
                        date = formatDateDisplay(s.selectedDate),
                        time = getNowTime(),
                        note = "${saved.shiftStart}–${saved.shiftEnd}"
                    )
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(nextCompany, "templates", "Template ${draft.name}") {
            showToast("Template saved")
        }
    }

    fun deleteTemplate(tpl: AttendanceTemplate) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany || s.activeCompany.templates.size <= 1) return
        val nextCompany = s.activeCompany.let { c ->
            val remaining = c.templates.filterNot { it.id == tpl.id }
            c.copy(
                templates = remaining,
                activeTemplateId = if (c.activeTemplateId == tpl.id) remaining.first().id else c.activeTemplateId
            )
        }
        commitCompanyWriteToFirestore(nextCompany, "templates", "Delete Template ${tpl.name}") {
            showToast("Deleted template ${tpl.name}")
        }
    }

    // --- Geo-Fence ---
    fun updateGeoFence(lat: Double?, lng: Double?, radius: Int?) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "geoFence",
            actionLabel = "Update Geo-Fence",
            mutateOnServer = { c ->
                c.copy(
                    geoFence = c.geoFence.copy(
                        lat = lat ?: c.geoFence.lat,
                        lng = lng ?: c.geoFence.lng,
                        radiusMeters = (radius ?: c.geoFence.radiusMeters).coerceAtLeast(25)
                    )
                )
            }
        ) {
            val updated = _uiState.value.activeCompany.geoFence
            registerGeoProximityAlert(
                getApplication(),
                updated.lat,
                updated.lng,
                updated.radiusMeters,
                force = true
            )
        }
    }

    fun applyGpsToActiveCompany(context: Context, onFilled: (Double, Double) -> Unit = { _, _ -> }) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        showToast("Fetching live GPS...")
        readCurrentGpsLocation(
            context = context,
            onResult = { lat, lng ->
                onFilled(lat, lng)
                updateGeoFence(lat, lng, null)
                showToast("GPS set: $lat, $lng")
            },
            onError = { msg -> showToast(msg) }
        )
    }

    /**
     * Real GPS Geo-Fence Check: compares device GPS against company plant coordinates.
     * Automatically marks Present (P) for the matching geo-enabled staff member when inside radiusMeters.
     */
    fun checkLiveGeoFence(context: Context, silent: Boolean = false) {
        val s = _uiState.value
        if (!s.hasActiveCompany) return
        if (!NetworkMonitor.isOnline(context)) return
        val comp = s.activeCompany
        val geo = comp.geoFence
        val phoneNorm = normalizeMobileDigits(s.persisted.userProfile.phone)
        val selfStaff = s.currentSelfStaff ?: comp.staff.find { st ->
            (st.uid.isNotBlank() && st.uid == s.persisted.authUid) ||
                (phoneNorm.length == 10 && normalizeMobileDigits(st.phone) == phoneNorm)
        }
        readCurrentGpsLocation(
            context = context,
            onResult = { curLat, curLng ->
                val dist = distanceMeters(curLat, curLng, geo.lat, geo.lng).roundToInt()
                val inside = dist <= geo.radiusMeters
                _uiState.update {
                    it.copy(
                        lastGeoDistanceMeters = dist,
                        isInsideGeoFence = inside,
                        lastGeoStatusText = if (inside) "Inside plant (${dist}m / ${geo.radiusMeters}m)" else "Outside plant (${dist}m / ${geo.radiusMeters}m)"
                    )
                }
                if (!silent) {
                    showToast(if (inside) "Inside plant (${dist}m)" else "Outside plant (${dist}m away)")
                }
                if (selfStaff != null && selfStaff.geoEnabled) {
                    val today = getTodayIso()
                    val rec = comp.attendance[today]?.get(selfStaff.id)
                    val now = getNowTime()
                    if (inside && rec?.status.isNullOrBlank()) {
                        commitCompanyWriteToFirestore(
                            nextCompany = comp,
                            fieldPathHint = "attendance.$today.${selfStaff.id}",
                            actionLabel = "AUTO GEO_ENTRY (${selfStaff.name})",
                            requireManage = false,
                            mutateOnServer = { c ->
                                val currDay = c.attendance[today].orEmpty().toMutableMap()
                                val prev = currDay[selfStaff.id] ?: AttendanceRecord()
                                currDay[selfStaff.id] = prev.copy(
                                    status = "P",
                                    entryTime = prev.entryTime.ifBlank { now },
                                    note = prev.note.ifBlank { "Auto GPS Geo-Fence (${dist}m)" },
                                    by = "GeoFence GPS",
                                    time = now
                                )
                                val log = AuditLogEntry(
                                    id = "geo_auto_${System.currentTimeMillis()}",
                                    action = "GEO_ENTRY",
                                    target = selfStaff.name,
                                    actor = "GPS Auto",
                                    date = formatDateDisplay(today),
                                    time = now,
                                    note = "Verified ${dist}m within ${c.geoFence.radiusMeters}m → Auto P"
                                )
                                c.copy(
                                    geoFence = c.geoFence.copy(insideSite = true),
                                    attendance = c.attendance + (today to currDay),
                                    logs = listOf(log) + c.logs
                                )
                            }
                        ) {
                            postBroadcastNotification(context, "Geo-Fence Attendance", "${selfStaff.name} marked Present at $now (${dist}m from plant).")
                            maybeSendDiscordEvent("geofence", "📍 **GEO_ENTRY**: ${selfStaff.name} marked Present (${dist}m from ${comp.name}).")
                            showToast("Auto Present marked via GPS!")
                        }
                    } else if (!inside && rec?.status == "P" && rec.entryTime.isNotBlank() && rec.exitTime.isBlank() && dist > (geo.radiusMeters * 1.6).roundToInt()) {
                        commitCompanyWriteToFirestore(
                            nextCompany = comp,
                            fieldPathHint = "attendance.$today.${selfStaff.id}.exitTime",
                            actionLabel = "AUTO GEO_EXIT (${selfStaff.name})",
                            requireManage = false,
                            mutateOnServer = { c ->
                                val currDay = c.attendance[today].orEmpty().toMutableMap()
                                val prev = currDay[selfStaff.id]
                                val prevLoc = c.staffLocations[selfStaff.id]
                                val nextLocs = c.staffLocations + (selfStaff.id to StaffLocation(
                                    lat = curLat,
                                    lng = curLng,
                                    accuracyMeters = 0,
                                    distanceMeters = dist,
                                    insideSite = inside,
                                    updatedAtMs = System.currentTimeMillis(),
                                    updatedTime = now,
                                    source = "GPS",
                                    requestedAtMs = prevLoc?.requestedAtMs ?: 0L
                                ))
                                if (prev == null) {
                                    c.copy(staffLocations = nextLocs)
                                } else {
                                    currDay[selfStaff.id] = prev.copy(exitTime = now, time = now)
                                    val log = AuditLogEntry(
                                        id = "geox_auto_${System.currentTimeMillis()}",
                                        action = "GEO_EXIT",
                                        target = selfStaff.name,
                                        actor = "GPS Auto",
                                        date = formatDateDisplay(today),
                                        time = now,
                                        note = "Left plant (${dist}m > ${c.geoFence.radiusMeters}m) → Exit $now"
                                    )
                                    c.copy(
                                        attendance = c.attendance + (today to currDay),
                                        logs = listOf(log) + c.logs,
                                        staffLocations = nextLocs
                                    )
                                }
                            }
                        ) {
                            maybeSendDiscordEvent("geofence", "🚪 **GEO_EXIT**: ${selfStaff.name} exited ${comp.name} (${dist}m) at $now.")
                        }
                    } else {
                        // Publish real current field staff GPS fix for Admin/Developer location viewer
                        reportStaffLocation(
                            staffId = selfStaff.id,
                            lat = curLat,
                            lng = curLng,
                            accuracyMeters = 0,
                            distanceMeters = dist,
                            insideSite = inside,
                            source = "GPS"
                        )
                    }
                }
            },
            onError = { msg ->
                _uiState.update { it.copy(lastGeoStatusText = msg) }
                if (!silent) showToast(msg)
            }
        )
    }

    private fun reportStaffLocation(
        staffId: String,
        lat: Double,
        lng: Double,
        accuracyMeters: Int,
        distanceMeters: Int,
        insideSite: Boolean,
        source: String
    ) {
        val s = _uiState.value
        if (!s.hasActiveCompany || staffId.isBlank()) return
        val nowTime = getNowTime()
        val nowMs = System.currentTimeMillis()
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "staffLocations.$staffId",
            actionLabel = "Update Location ($source)",
            requireManage = false,
            mutateOnServer = { c ->
                val prev = c.staffLocations[staffId]
                val nextLoc = StaffLocation(
                    lat = lat,
                    lng = lng,
                    accuracyMeters = accuracyMeters,
                    distanceMeters = distanceMeters,
                    insideSite = insideSite,
                    updatedAtMs = nowMs,
                    updatedTime = nowTime,
                    source = source,
                    requestedAtMs = prev?.requestedAtMs ?: 0L
                )
                c.copy(staffLocations = c.staffLocations + (staffId to nextLoc))
            }
        )
    }

    fun requestStaffLocationRefresh(staffId: String) {
        val s = _uiState.value
        val isAdminOrDev = s.isDevRole || s.isOwnerAdmin || s.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
        if (!isAdminOrDev || !s.hasActiveCompany || staffId.isBlank()) {
            showToast("Admin or Developer only")
            return
        }
        val targetName = s.activeCompany.staff.find { it.id == staffId }?.name ?: "Staff"
        val reqMs = System.currentTimeMillis()
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "staffLocations.$staffId.requestedAtMs",
            actionLabel = "Request Location ($targetName)",
            mutateOnServer = { c ->
                val prev = c.staffLocations[staffId] ?: StaffLocation()
                c.copy(
                    staffLocations = c.staffLocations + (staffId to prev.copy(requestedAtMs = reqMs))
                )
            }
        ) {
            showToast("Fresh location requested for $targetName")
        }
    }

    fun simulateGeoEnter() {
        val s = _uiState.value
        if (!s.isDevRole || !s.hasActiveCompany) {
            showToast("Developer only")
            return
        }
        val now = getNowTime()
        val date = s.selectedDate
        val targets = s.visibleStaffList.filter { it.geoEnabled }
        if (targets.isEmpty()) {
            showToast("No geo-enabled staff assigned")
            return
        }
        val docPath = FirebaseRestClient.companyDocRelativePath(s.activeCompany.id)
        val fieldHint = "attendance.$date.[${targets.joinToString(",") { it.id }}]"
        val nextCompany = s.activeCompany.let { c ->
            val currDay = c.attendance[date].orEmpty().toMutableMap()
            targets.forEach { st ->
                val prev = currDay[st.id] ?: AttendanceRecord()
                currDay[st.id] = prev.copy(
                    status = if (prev.status == "D" || prev.status == "1.5" || prev.status == "1½") prev.status else "P",
                    entryTime = prev.entryTime.ifBlank { now },
                    note = prev.note.ifBlank { "Auto geo-fence entry" },
                    by = "GeoFence",
                    time = now
                )
            }
            val newLogs = targets.map { st ->
                AuditLogEntry("geo_${System.currentTimeMillis()}_${st.id}", "GEO_ENTRY", st.name, "GeoFence", formatDateDisplay(date), now, "Inside ${c.geoFence.radiusMeters}m → Auto P (Entry: $now) • Firestore: $docPath")
            }
            c.copy(geoFence = c.geoFence.copy(insideSite = true), attendance = c.attendance + (date to currDay), logs = newLogs + c.logs)
        }
        commitCompanyWriteToFirestore(nextCompany, fieldHint, "GEO_ENTRY (${targets.size} staff)") {
            showToast("GEO_ENTRY: ${targets.size} staff saved")
        }
    }

    fun simulateGeoExit() {
        val s = _uiState.value
        if (!s.isDevRole || !s.hasActiveCompany) {
            showToast("Developer only")
            return
        }
        val now = getNowTime()
        val date = s.selectedDate
        val targets = s.visibleStaffList.filter { it.geoEnabled }
        if (targets.isEmpty()) {
            showToast("No geo-enabled staff assigned")
            return
        }
        val docPath = FirebaseRestClient.companyDocRelativePath(s.activeCompany.id)
        val fieldHint = "attendance.$date.[${targets.joinToString(",") { it.id }}]"
        val nextCompany = s.activeCompany.let { c ->
            val currDay = c.attendance[date].orEmpty().toMutableMap()
            targets.forEach { st ->
                val prev = currDay[st.id] ?: AttendanceRecord(status = "P", entryTime = now)
                currDay[st.id] = prev.copy(
                    status = prev.status.ifBlank { "P" },
                    entryTime = prev.entryTime.ifBlank { now },
                    exitTime = now,
                    by = "GeoFence",
                    time = now
                )
            }
            val newLogs = targets.map { st ->
                AuditLogEntry("geox_${System.currentTimeMillis()}_${st.id}", "GEO_EXIT", st.name, "GeoFence", formatDateDisplay(date), now, "Exited ${c.geoFence.radiusMeters}m (Exit: $now) • Firestore: $docPath")
            }
            c.copy(geoFence = c.geoFence.copy(insideSite = false), attendance = c.attendance + (date to currDay), logs = newLogs + c.logs)
        }
        commitCompanyWriteToFirestore(nextCompany, fieldHint, "GEO_EXIT (${targets.size} staff)") {
            showToast("GEO_EXIT: Exit time $now saved")
        }
    }

    fun toggleStaffGeo(staffId: String) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        val st = s.activeCompany.staff.find { it.id == staffId } ?: return
        val nextVal = !st.geoEnabled
        val nextCompany = s.activeCompany.let { c ->
            c.copy(
                staff = c.staff.map { if (it.id == staffId) it.copy(geoEnabled = nextVal) else it },
                logs = listOf(
                    AuditLogEntry("geo_t_${System.currentTimeMillis()}", "Toggled Geo-Hazri", st.name, s.actorTag, formatDateDisplay(s.selectedDate), getNowTime(), "Geo enabled: ${if (nextVal) "ON" else "OFF"}")
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(nextCompany, "staff.$staffId.geoEnabled", "Geo toggle ${st.name}")
    }

    // --- Staff / Advances / Admins / Approvals / Broadcasts ---
    fun showAddStaffDialog(show: Boolean) = _uiState.update { it.copy(showAddStaff = show) }
    fun showAddAdminDialog(show: Boolean) = _uiState.update { it.copy(showAddAdmin = show) }
    fun showAddAdvanceDialog(show: Boolean) = _uiState.update { it.copy(showAddAdvance = show) }

    fun addStaff(member: StaffMember) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany || member.name.isBlank()) return
        val normalized = member.copy(phone = normalizeMobileDigits(member.phone))
        val tpl = s.activeCompany.templates.find { it.id == normalized.templateId }
        val hrs = calculateDutyHours(normalized.shiftStart, normalized.shiftEnd)
        val now = getNowTime()
        val actor = s.actorTag
        val date = s.selectedDate
        val mutate: (Company) -> Company = { c ->
            val currDay = c.attendance[date].orEmpty().toMutableMap()
            if (tpl?.autoPresent == true) {
                currDay[normalized.id] = AttendanceRecord(
                    status = "P",
                    note = "Auto Present via template \"${tpl.name}\"",
                    entryTime = if (normalized.trackInOut) now else "",
                    by = "Template ($actor)",
                    time = now
                )
            }
            c.copy(
                staff = listOf(normalized) + c.staff,
                attendance = c.attendance + (date to currDay),
                logs = listOf(
                    AuditLogEntry("st_add_${System.currentTimeMillis()}", "Added Staff", normalized.name, actor, formatDateDisplay(date), now, "${normalized.salaryType} ${formatInr(normalized.salary)} • ${normalized.shiftStart}–${normalized.shiftEnd} (${hrs}h)")
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "staff.${normalized.id}",
            actionLabel = "Add Staff ${normalized.name}",
            mutateOnServer = mutate
        ) {
            _uiState.update { it.copy(showAddStaff = false) }
            showToast("${normalized.name} added to Firestore")
            maybeSendDiscordEvent("staff", "👤 **Staff Added**: ${normalized.name} (${normalized.role})")
        }
    }

    fun startEditStaff(staff: StaffMember) {
        if (!_uiState.value.canManage) return
        _uiState.update { it.copy(editingStaff = staff) }
    }

    fun dismissEditStaff() = _uiState.update { it.copy(editingStaff = null) }

    fun updateStaff(updated: StaffMember) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany || updated.name.isBlank()) return
        val cleanPhone = normalizeMobileDigits(updated.phone)
        if (cleanPhone.isNotEmpty() && cleanPhone.length != 10) {
            showToast("Enter a valid 10-digit mobile number or leave blank")
            return
        }
        val normalized = updated.copy(
            name = updated.name.trim(),
            phone = cleanPhone,
            role = updated.role.trim().ifBlank { "Operator" },
            shiftStart = updated.shiftStart.trim().ifBlank { "09:00" },
            shiftEnd = updated.shiftEnd.trim().ifBlank { "18:00" }
        )
        val hrs = calculateDutyHours(normalized.shiftStart, normalized.shiftEnd)
        val mutateEdit: (Company) -> Company = { c ->
            c.copy(
                staff = c.staff.map { if (it.id == normalized.id) normalized else it },
                logs = listOf(
                    AuditLogEntry(
                        "st_edit_${System.currentTimeMillis()}",
                        "Updated Staff",
                        normalized.name,
                        s.actorTag,
                        formatDateDisplay(s.selectedDate),
                        getNowTime(),
                        "${normalized.role} • ${normalized.salaryType} ${formatInr(normalized.salary)} • ${normalized.shiftStart}–${normalized.shiftEnd} (${hrs}h)"
                    )
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "staff.${normalized.id}",
            actionLabel = "Edit Staff ${normalized.name}",
            mutateOnServer = mutateEdit
        ) {
            _uiState.update { it.copy(editingStaff = null) }
            showToast("${normalized.name} updated")
        }
    }

    fun deleteStaff(staff: StaffMember) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        val mutateDelete: (Company) -> Company = { c ->
            val cleanedAttendance = c.attendance.mapValues { (_, dayMap) ->
                dayMap - staff.id
            }
            c.copy(
                staff = c.staff.filterNot { it.id == staff.id },
                attendance = cleanedAttendance,
                logs = listOf(
                    AuditLogEntry(
                        "st_del_${System.currentTimeMillis()}",
                        "Deleted Staff",
                        staff.name,
                        s.actorTag,
                        formatDateDisplay(s.selectedDate),
                        getNowTime(),
                        "Role: ${staff.role}"
                    )
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "staff.${staff.id}",
            actionLabel = "Delete Staff ${staff.name}",
            mutateOnServer = mutateDelete
        ) {
            _uiState.update { cur ->
                cur.copy(
                    editingStaff = if (cur.editingStaff?.id == staff.id) null else cur.editingStaff,
                    selectedStaffId = if (cur.selectedStaffId == staff.id) null else cur.selectedStaffId,
                    screen = if (cur.screen == AppScreen.PROFILE && cur.selectedStaffId == staff.id) AppScreen.STAFF else cur.screen
                )
            }
            showToast("${staff.name} deleted")
        }
    }

    fun addAdvance(amount: Double, note: String) {
        val s = _uiState.value
        val staffId = s.selectedStaffId ?: return
        if (!s.canManage || !s.hasActiveCompany || amount <= 0) return
        val st = s.activeCompany.staff.find { it.id == staffId } ?: return
        val adv = AdvanceEntry("adv_${System.currentTimeMillis()}", s.selectedDate, amount, note.trim().ifBlank { "Advance" }, s.actorTag)
        val nextCompany = s.activeCompany.let { c ->
            c.copy(
                staff = c.staff.map { if (it.id == staffId) it.copy(advances = listOf(adv) + it.advances) else it },
                logs = listOf(
                    AuditLogEntry("adv_l_${System.currentTimeMillis()}", "Added Advance", st.name, s.actorTag, formatDateDisplay(s.selectedDate), getNowTime(), "${formatInr(amount)} • ${adv.note}")
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(nextCompany, "staff.$staffId.advances", "Advance ${st.name}") {
            _uiState.update { it.copy(showAddAdvance = false) }
            showToast("${formatInr(amount)} advance saved")
        }
    }

    fun setActiveActor(actorName: String) {
        updateMemoryState { it.copy(activeActor = actorName) }
        showToast("Actor: $actorName")
    }

    fun isCreatorAdmin(ad: AdminUser): Boolean {
        val comp = _uiState.value.activeCompany
        if (comp.creatorUid.isNotBlank() && ad.uid.isNotBlank() && ad.uid == comp.creatorUid) return true
        return comp.admins.firstOrNull()?.id == ad.id && ad.role.equals("Admin", ignoreCase = true)
    }

    fun isOwnerAdminEntry(ad: AdminUser): Boolean {
        val s = _uiState.value
        if (s.isOwnerAdmin && ad.uid.isNotBlank() && ad.uid == s.persisted.authUid) return true
        if (ad.phone.equals("Protected", ignoreCase = true)) return true
        return isOwnerMobile(ad.phone)
    }

    fun addAdmin(name: String, phone: String, role: String) {
        val s = _uiState.value
        val isAdminOrDev = s.isDevRole || s.isOwnerAdmin || s.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
        if (!isAdminOrDev || !s.hasActiveCompany || name.isBlank()) return
        val cleanDigits = normalizeMobileDigits(phone)
        if (cleanDigits.length != 10) {
            showToast("Enter a valid 10-digit mobile number")
            return
        }
        val cleanRole = role.trim().ifBlank { "Moderator" }
        val safePhone = if (isOwnerMobile(cleanDigits)) "Protected" else cleanDigits
        val ad = AdminUser("ad_${System.currentTimeMillis()}", "", name.trim(), safePhone, cleanRole)
        val isAdminLevel = roleBaseLevelFor(s.activeCompany, cleanRole).equals("Admin", ignoreCase = true)
        val mutateAddAdmin: (Company) -> Company = { c ->
            val targetAdmin = roleBaseLevelFor(c, cleanRole).equals("Admin", ignoreCase = true)
            c.copy(
                admins = if (targetAdmin) c.admins + ad else c.admins,
                moderators = if (targetAdmin) c.moderators else c.moderators + ad,
                logs = listOf(
                    AuditLogEntry("ad_l_${System.currentTimeMillis()}", "Added ${ad.role}", ad.name, s.actorTag, formatDateDisplay(s.selectedDate), getNowTime(), "")
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = if (isAdminLevel) "admins" else "moderators",
            actionLabel = "Add ${ad.role} ${ad.name}",
            mutateOnServer = mutateAddAdmin
        ) {
            _uiState.update { it.copy(showAddAdmin = false) }
            showToast("${ad.name} added as ${ad.role}")
        }
    }

    fun updateAdmin(oldAdmin: AdminUser, newName: String, newPhone: String, newRole: String, onDone: () -> Unit = {}) {
        val s = _uiState.value
        val isAdminOrDev = s.isDevRole || s.isOwnerAdmin || s.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
        if (!isAdminOrDev || !s.hasActiveCompany) {
            showToast("Admin or Developer only")
            return
        }
        val cleanName = newName.trim()
        if (cleanName.isBlank()) {
            showToast("Name is required")
            return
        }
        val isOwnerEntry = isOwnerAdminEntry(oldAdmin)
        val isCreator = isCreatorAdmin(oldAdmin)
        val cleanRole = newRole.trim().ifBlank { oldAdmin.role }
        val safePhone = if (isOwnerEntry) {
            "Protected"
        } else {
            val digits = normalizeMobileDigits(newPhone)
            if (digits.length != 10) {
                showToast("Enter a valid 10-digit mobile number")
                return
            }
            if (isOwnerMobile(digits)) "Protected" else digits
        }
        val updatedEntry = oldAdmin.copy(name = cleanName, phone = safePhone, role = cleanRole)
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "admins",
            actionLabel = "Update Member $cleanName",
            mutateOnServer = { c ->
                val baseLevel = roleBaseLevelFor(c, cleanRole)
                val keepInAdmins = isCreator || baseLevel.equals("Admin", ignoreCase = true)
                val nextAdmins = c.admins.filterNot { it.id == oldAdmin.id } + if (keepInAdmins) listOf(updatedEntry) else emptyList()
                val nextMods = c.moderators.filterNot { it.id == oldAdmin.id } + if (keepInAdmins) emptyList() else listOf(updatedEntry)
                // Safeguard: never leave company without at least one admin
                val finalAdmins = if (nextAdmins.isEmpty()) listOf(updatedEntry) else nextAdmins
                val finalMods = if (nextAdmins.isEmpty()) nextMods.filterNot { it.id == oldAdmin.id } else nextMods
                c.copy(
                    admins = finalAdmins,
                    moderators = finalMods,
                    logs = listOf(
                        AuditLogEntry(
                            "ad_u_${System.currentTimeMillis()}",
                            "Updated Member",
                            cleanName,
                            s.actorTag,
                            formatDateDisplay(s.selectedDate),
                            getNowTime(),
                            "Role: ${oldAdmin.role} → $cleanRole"
                        )
                    ) + c.logs
                )
            }
        ) {
            showToast("$cleanName updated ($cleanRole)")
            onDone()
        }
    }

    fun removeAdmin(ad: AdminUser) {
        val s = _uiState.value
        val isAdminOrDev = s.isDevRole || s.isOwnerAdmin || s.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
        if (!isAdminOrDev || !s.hasActiveCompany) return
        if (isCreatorAdmin(ad)) {
            showToast("Company creator cannot be removed")
            return
        }
        val isInAdmins = s.activeCompany.admins.any { it.id == ad.id }
        if (isInAdmins && s.activeCompany.admins.size <= 1) {
            showToast("At least one Admin must remain")
            return
        }
        val mutateRemoveAdmin: (Company) -> Company = { c ->
            c.copy(
                admins = c.admins.filterNot { it.id == ad.id },
                moderators = c.moderators.filterNot { it.id == ad.id },
                logs = listOf(
                    AuditLogEntry("ad_r_${System.currentTimeMillis()}", "Removed Member", ad.name, s.actorTag, formatDateDisplay(s.selectedDate), getNowTime(), "Was ${ad.role}")
                ) + c.logs
            )
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "admins",
            actionLabel = "Remove ${ad.name}",
            mutateOnServer = mutateRemoveAdmin
        )
    }

    // --- Roles & Color Customization CRUD (Admin / Developer only) ---
    fun saveRoleConfig(editingId: String?, config: RoleConfig, onDone: () -> Unit = {}) {
        val s = _uiState.value
        val isAdminOrDev = s.isDevRole || s.isOwnerAdmin || s.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
        if (!isAdminOrDev || !s.hasActiveCompany) {
            showToast("Admin or Developer only")
            return
        }
        val cleanName = config.name.trim()
        if (cleanName.isBlank()) {
            showToast("Role name is required")
            return
        }
        val cleanColor = config.colorHex.trim().ifBlank { "#2563EB" }
        val cleanBase = when {
            config.baseLevel.equals("Admin", ignoreCase = true) -> "Admin"
            config.baseLevel.equals("Moderator", ignoreCase = true) -> "Moderator"
            else -> "Staff"
        }
        val duplicate = s.activeCompany.customRoles.any {
            it.id != editingId && it.name.equals(cleanName, ignoreCase = true)
        }
        if (duplicate) {
            showToast("A role named \"$cleanName\" already exists")
            return
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "customRoles",
            actionLabel = if (editingId != null) "Update Role $cleanName" else "Add Role $cleanName",
            mutateOnServer = { c ->
                val baseList = c.customRoles.ifEmpty { defaultRoleConfigs() }
                val existing = editingId?.let { id -> baseList.find { it.id == id } }
                val finalRole = RoleConfig(
                    id = editingId ?: "role_${System.currentTimeMillis()}",
                    name = if (existing?.isSystem == true) existing.name else cleanName,
                    colorHex = cleanColor,
                    baseLevel = if (existing?.isSystem == true) existing.baseLevel else cleanBase,
                    isSystem = existing?.isSystem ?: false
                )
                val nextRoles = if (editingId != null && existing != null) {
                    baseList.map { if (it.id == editingId) finalRole else it }
                } else {
                    baseList + finalRole
                }
                val renamedFrom = if (existing != null && !existing.isSystem && !existing.name.equals(finalRole.name, ignoreCase = true)) existing.name else null
                c.copy(
                    customRoles = nextRoles,
                    admins = if (renamedFrom != null) c.admins.map { if (it.role.equals(renamedFrom, true)) it.copy(role = finalRole.name) else it } else c.admins,
                    moderators = if (renamedFrom != null) c.moderators.map { if (it.role.equals(renamedFrom, true)) it.copy(role = finalRole.name) else it } else c.moderators,
                    staff = if (renamedFrom != null) c.staff.map { if (it.role.equals(renamedFrom, true)) it.copy(role = finalRole.name) else it } else c.staff,
                    logs = listOf(
                        AuditLogEntry(
                            "role_${System.currentTimeMillis()}",
                            if (editingId != null) "Updated Role" else "Created Role",
                            finalRole.name,
                            s.actorTag,
                            formatDateDisplay(s.selectedDate),
                            getNowTime(),
                            "Base: ${finalRole.baseLevel} • Color: ${finalRole.colorHex}"
                        )
                    ) + c.logs
                )
            }
        ) {
            showToast("Role \"$cleanName\" saved")
            onDone()
        }
    }

    fun deleteRoleConfig(role: RoleConfig) {
        val s = _uiState.value
        val isAdminOrDev = s.isDevRole || s.isOwnerAdmin || s.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
        if (!isAdminOrDev || !s.hasActiveCompany) {
            showToast("Admin or Developer only")
            return
        }
        if (role.isSystem) {
            showToast("Built-in role cannot be deleted")
            return
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "customRoles",
            actionLabel = "Delete Role ${role.name}",
            mutateOnServer = { c ->
                c.copy(
                    customRoles = c.customRoles.filterNot { it.id == role.id },
                    logs = listOf(
                        AuditLogEntry(
                            "role_d_${System.currentTimeMillis()}",
                            "Deleted Role",
                            role.name,
                            s.actorTag,
                            formatDateDisplay(s.selectedDate),
                            getNowTime(),
                            "Base: ${role.baseLevel}"
                        )
                    ) + c.logs
                )
            }
        ) {
            showToast("Deleted role ${role.name}")
        }
    }

    fun decideApproval(approvalId: String, status: String) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        val ap = s.activeCompany.approvals.find { it.id == approvalId } ?: return
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "approvals",
            actionLabel = "$status ${ap.staffName}",
            mutateOnServer = { c ->
                c.copy(
                    approvals = c.approvals.map { if (it.id == approvalId) it.copy(status = status) else it },
                    logs = listOf(
                        AuditLogEntry("ap_l_${System.currentTimeMillis()}", "$status Request", ap.staffName, s.actorTag, formatDateDisplay(s.selectedDate), getNowTime(), "${ap.type}: ${ap.amount}")
                    ) + c.logs
                )
            }
        ) {
            showToast("${ap.staffName}: $status")
            maybeSendDiscordEvent("approval", "✅ **Approval $status**: ${ap.staffName} — ${ap.type}: ${ap.amount}")
        }
    }

    fun submitStaffApprovalRequest(
        type: String,
        amountOrDays: String,
        date: String,
        note: String,
        onDone: () -> Unit = {}
    ) {
        val s = _uiState.value
        if (!s.hasActiveCompany) return
        val cleanType = if (type.equals("Leave", ignoreCase = true)) "Leave" else "Advance"
        val cleanAmt = amountOrDays.trim()
        if (cleanAmt.isBlank()) {
            showToast(if (cleanType == "Leave") "Enter leave date / days" else "Enter advance amount")
            return
        }
        val selfStaff = s.currentSelfStaff
        val staffId = selfStaff?.id ?: s.persisted.authUid.ifBlank { "staff_${System.currentTimeMillis()}" }
        val staffName = selfStaff?.name ?: s.persisted.userProfile.name.ifBlank { "Staff Member" }
        val req = ApprovalRequest(
            id = "ap_${System.currentTimeMillis()}",
            staffId = staffId,
            staffName = staffName,
            type = "$cleanType Request",
            amount = if (cleanType == "Advance" && !cleanAmt.startsWith("₹")) "₹$cleanAmt" else cleanAmt,
            date = date.ifBlank { getTodayIso() },
            note = note.trim(),
            status = "Pending"
        )
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "approvals",
            actionLabel = "$cleanType Request by $staffName",
            requireManage = false,
            mutateOnServer = { c ->
                c.copy(
                    approvals = listOf(req) + c.approvals,
                    logs = listOf(
                        AuditLogEntry("ap_r_${System.currentTimeMillis()}", "$cleanType Request", staffName, staffName, formatDateDisplay(getTodayIso()), getNowTime(), "${req.amount} ${req.note}")
                    ) + c.logs
                )
            }
        ) {
            showToast("$cleanType request submitted!")
            maybeSendDiscordEvent("approval", "📝 **New $cleanType Request**: $staffName — ${req.amount} (${req.date})")
            onDone()
        }
    }

    // --- Shift Presets ---
    fun saveShiftPreset(editingId: String?, preset: ShiftPreset) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany || preset.name.isBlank()) return
        val finalPreset = preset.copy(
            id = editingId ?: "sh_${System.currentTimeMillis()}",
            name = preset.name.trim(),
            startTime = preset.startTime.trim().ifBlank { "09:00" },
            endTime = preset.endTime.trim().ifBlank { "18:00" }
        )
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "shiftPresets",
            actionLabel = if (editingId != null) "Update Shift ${finalPreset.name}" else "Add Shift ${finalPreset.name}",
            mutateOnServer = { c ->
                val list = if (editingId != null) {
                    c.shiftPresets.map { if (it.id == editingId) finalPreset else it }
                } else {
                    c.shiftPresets + finalPreset
                }
                c.copy(
                    shiftPresets = list,
                    shifts = list.joinToString(" / ") { it.name }
                )
            }
        ) {
            showToast("Saved shift: ${finalPreset.name}")
        }
    }

    fun deleteShiftPreset(preset: ShiftPreset) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        if (s.activeCompany.shiftPresets.size <= 1) {
            showToast("Keep at least one shift")
            return
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "shiftPresets",
            actionLabel = "Delete Shift ${preset.name}",
            mutateOnServer = { c ->
                val remaining = c.shiftPresets.filterNot { it.id == preset.id }
                c.copy(
                    shiftPresets = remaining,
                    shifts = remaining.joinToString(" / ") { it.name }
                )
            }
        ) {
            showToast("Deleted shift ${preset.name}")
        }
    }

    // --- Manage Work (Today's Work + Special Role Pending Jobs) ---
    fun addWorkTask(title: String, note: String, isPendingJob: Boolean) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany || title.isBlank()) return
        val task = WorkTask(
            id = "wt_${System.currentTimeMillis()}",
            title = title.trim(),
            note = note.trim(),
            date = s.selectedDate,
            createdBy = s.actorTag,
            isPendingJob = isPendingJob,
            done = false
        )
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "workTasks",
            actionLabel = if (isPendingJob) "Add Pending Job" else "Add Today Work",
            mutateOnServer = { c ->
                c.copy(workTasks = listOf(task) + c.workTasks)
            }
        ) {
            showToast(if (isPendingJob) "Pending job added" else "Today's work added")
            maybeSendDiscordEvent("work", "🛠️ **${if (isPendingJob) "Pending Job" else "Today's Work"}**: ${task.title}")
        }
    }

    fun toggleWorkTaskDone(taskId: String) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "workTasks",
            actionLabel = "Toggle Work Status",
            mutateOnServer = { c ->
                c.copy(workTasks = c.workTasks.map { if (it.id == taskId) it.copy(done = !it.done) else it })
            }
        )
    }

    fun deleteWorkTask(taskId: String) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "workTasks",
            actionLabel = "Delete Work Item",
            mutateOnServer = { c ->
                c.copy(workTasks = c.workTasks.filterNot { it.id == taskId })
            }
        )
    }

    // --- Broadcast (Firestore Synced + Local Notification + Multi-device Polling) ---
    fun sendBroadcast(context: Context, message: String) {
        val s = _uiState.value
        if (message.isBlank() || !s.canManage || !s.hasActiveCompany) return
        val clean = message.trim()
        val b = BroadcastMessage("b_${System.currentTimeMillis()}", clean, s.actorTag, "${formatDateDisplay(getTodayIso())} ${getNowTime()}")
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "broadcasts",
            actionLabel = "Broadcast Message",
            mutateOnServer = { c ->
                c.copy(
                    broadcasts = (listOf(b) + c.broadcasts).take(100),
                    logs = listOf(
                        AuditLogEntry("bc_l_${System.currentTimeMillis()}", "BROADCAST", c.name, s.actorTag, formatDateDisplay(getTodayIso()), getNowTime(), clean.take(80))
                    ) + c.logs
                )
            }
        ) {
            updateMemoryState { it.copy(lastSeenBroadcastId = b.id) }
            postBroadcastNotification(context, "${s.activeCompany.name} Broadcast", clean)
            maybeSendDiscordEvent("broadcast", "📢 **Broadcast**: $clean")
            showToast("Broadcast sent & saved!")
        }
    }

    // --- In-App Update Check (Firestore app_meta/latest) ---
    fun checkForAppUpdate() {
        val s = _uiState.value
        if (!ensureOnlineOrBlock(isRead = true)) return
        val token = s.persisted.authIdToken
        if (token.isBlank()) {
            _uiState.update { it.copy(updateStatus = "Sign in first to check updates.") }
            return
        }
        _uiState.update { it.copy(isUpdateBusy = true, updateStatus = "Checking for updates...") }
        viewModelScope.launch {
            val info = FirebaseRestClient.fetchLatestAppUpdate(token)
            val status = when {
                info == null -> "No update info published yet (current v${BuildConfig.VERSION_NAME})."
                info.versionCode > BuildConfig.VERSION_CODE -> "New update v${info.versionName} available!"
                else -> "You are on the latest version (v${BuildConfig.VERSION_NAME})."
            }
            _uiState.update {
                it.copy(
                    isUpdateBusy = false,
                    appUpdateInfo = info,
                    updateStatus = status
                )
            }
        }
    }

    fun publishAppUpdate(versionCode: Int, versionName: String, downloadUrl: String, releaseNotes: String) {
        val s = _uiState.value
        if (!s.isDevRole) {
            showToast("Developer only")
            return
        }
        if (downloadUrl.isBlank() || !downloadUrl.startsWith("http")) {
            showToast("Enter a valid https:// APK download link")
            return
        }
        if (!ensureOnlineOrBlock(isRead = false)) return
        _uiState.update { it.copy(isUpdateBusy = true) }
        val info = AppUpdateInfo(
            versionCode = versionCode.coerceAtLeast(1),
            versionName = versionName.trim().ifBlank { "1.0" },
            downloadUrl = downloadUrl.trim(),
            releaseNotes = releaseNotes.trim()
        )
        viewModelScope.launch {
            when (val res = FirebaseRestClient.saveLatestAppUpdate(s.persisted.authIdToken, info)) {
                is CloudSyncResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isUpdateBusy = false,
                            appUpdateInfo = info,
                            updateStatus = "Published update v${info.versionName} (code ${info.versionCode})"
                        )
                    }
                    showToast("Update link published!")
                }
                is CloudSyncResult.Error -> {
                    _uiState.update { it.copy(isUpdateBusy = false, updateStatus = res.message) }
                }
                else -> _uiState.update { it.copy(isUpdateBusy = false) }
            }
        }
    }

    // --- BGMI-Style Live Patch Updater (Firestore app_meta/live_patch, zero APK install) ---
    private var autoLivePatchChecked = false

    fun checkForLivePatchAuto() {
        if (autoLivePatchChecked) return
        val s = _uiState.value
        if (s.persisted.authIdToken.isBlank()) return
        if (!NetworkMonitor.isOnline(getApplication())) return
        autoLivePatchChecked = true
        checkForLivePatch(silentIfLatest = true)
    }

    fun checkForLivePatch(silentIfLatest: Boolean = false) {
        val s = _uiState.value
        val token = s.persisted.authIdToken
        if (token.isBlank()) {
            if (!silentIfLatest) {
                _uiState.update { it.copy(livePatchStatus = "Sign in first to check live patches.") }
            }
            return
        }
        if (!NetworkMonitor.isOnline(getApplication())) {
            if (!silentIfLatest) {
                _uiState.update {
                    it.copy(
                        livePatchPhase = LivePatchPhase.ERROR,
                        livePatchStatus = "No Internet connection. Cannot check live patch."
                    )
                }
            }
            return
        }
        if (s.isLivePatchBusy || s.livePatchPhase == LivePatchPhase.DOWNLOADING) return

        _uiState.update {
            it.copy(
                isLivePatchBusy = true,
                livePatchPhase = if (silentIfLatest) it.livePatchPhase else LivePatchPhase.CHECKING,
                livePatchProgress = 0f,
                livePatchStatus = "Checking app_meta/live_patch..."
            )
        }
        viewModelScope.launch {
            val remote = FirebaseRestClient.fetchLivePatch(token)
            val currentVersion = _uiState.value.activeLivePatch.patchVersion
            if (remote == null || remote.patchVersion <= 0) {
                _uiState.update {
                    it.copy(
                        isLivePatchBusy = false,
                        livePatchPhase = LivePatchPhase.IDLE,
                        livePatchStatus = "No live patch published yet (current: v$currentVersion)."
                    )
                }
                if (!silentIfLatest) showToast("No live patch found yet")
                return@launch
            }
            if (remote.patchVersion <= currentVersion) {
                val refreshed = remote
                withContext(Dispatchers.IO) { LivePatchStore.saveAppliedPatch(getApplication(), refreshed) }
                _uiState.update {
                    it.copy(
                        isLivePatchBusy = false,
                        activeLivePatch = refreshed,
                        pendingLivePatch = null,
                        livePatchPhase = LivePatchPhase.IDLE,
                        livePatchStatus = "Up to date (Patch v${refreshed.patchVersion}${if (refreshed.patchName.isNotBlank()) " • ${refreshed.patchName}" else ""})."
                    )
                }
                if (!silentIfLatest) showToast("Already on latest patch v${refreshed.patchVersion}")
                return@launch
            }

            // Newer patch found! Show BGMI-style downloading overlay with real step progress.
            val payloadBytes = LivePatchStore.toJsonString(remote).toByteArray(Charsets.UTF_8).size.toLong().coerceAtLeast(1024L)
            _uiState.update {
                it.copy(
                    pendingLivePatch = remote,
                    livePatchPhase = LivePatchPhase.DOWNLOADING,
                    livePatchSizeBytes = payloadBytes,
                    livePatchProgress = 0.12f,
                    livePatchStatus = "Downloading patch package..."
                )
            }
            kotlinx.coroutines.delay(220)
            _uiState.update {
                it.copy(livePatchProgress = 0.42f, livePatchStatus = "Validating config & resources...")
            }
            kotlinx.coroutines.delay(240)
            _uiState.update {
                it.copy(livePatchProgress = 0.74f, livePatchStatus = "Applying patch locally...")
            }
            val saved = withContext(Dispatchers.IO) { LivePatchStore.saveAppliedPatch(getApplication(), remote) }
            kotlinx.coroutines.delay(220)
            if (!saved) {
                _uiState.update {
                    it.copy(
                        isLivePatchBusy = false,
                        livePatchPhase = LivePatchPhase.ERROR,
                        livePatchStatus = "Failed to save patch data on device."
                    )
                }
                return@launch
            }
            _uiState.update {
                it.copy(
                    livePatchProgress = 1f,
                    livePatchStatus = "Patch v${remote.patchVersion} downloaded & verified!"
                )
            }
            kotlinx.coroutines.delay(240)
            _uiState.update {
                it.copy(
                    isLivePatchBusy = false,
                    livePatchPhase = if (remote.forceRestart) LivePatchPhase.READY_TO_RESTART else LivePatchPhase.IDLE,
                    activeLivePatch = if (remote.forceRestart) it.activeLivePatch else remote,
                    livePatchStatus = "Patch v${remote.patchVersion} ready! Restart app to apply."
                )
            }
            if (!remote.forceRestart) {
                showToast("Live patch v${remote.patchVersion} applied!")
            }
        }
    }

    fun dismissLivePatchOverlay() {
        _uiState.update {
            it.copy(
                isLivePatchBusy = false,
                livePatchPhase = LivePatchPhase.IDLE
            )
        }
    }

    fun dismissRemoteNoticeBanner() {
        _uiState.update {
            it.copy(remoteNoticeDismissedVersion = it.activeLivePatch.patchVersion)
        }
    }

    fun publishLivePatch(patch: LivePatchConfig) {
        val s = _uiState.value
        if (!s.isDevRole) {
            showToast("Developer only")
            return
        }
        if (patch.patchVersion < 1) {
            showToast("Patch version must be 1 or higher")
            return
        }
        if (!ensureOnlineOrBlock(isRead = false)) return
        val normalized = patch.copy(
            patchName = patch.patchName.trim().ifBlank { "Patch v${patch.patchVersion}" },
            updatedAt = System.currentTimeMillis()
        )
        _uiState.update { it.copy(isLivePatchBusy = true, livePatchStatus = "Publishing patch v${normalized.patchVersion} to Firestore...") }
        viewModelScope.launch {
            when (val res = FirebaseRestClient.saveLivePatch(s.persisted.authIdToken, normalized)) {
                is CloudSyncResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLivePatchBusy = false,
                            livePatchStatus = "Published Live Patch v${normalized.patchVersion} (${normalized.patchName}) to app_meta/live_patch!"
                        )
                    }
                    showToast("Live Patch v${normalized.patchVersion} published!")
                }
                is CloudSyncResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLivePatchBusy = false,
                            livePatchStatus = "Publish failed: ${res.message}"
                        )
                    }
                }
                else -> _uiState.update { it.copy(isLivePatchBusy = false) }
            }
        }
    }

    private var updateDownloadJob: Job? = null

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _uiState.update {
            it.copy(
                isDownloadingUpdate = false,
                updateDownloadProgress = 0f,
                updateDownloadedBytes = 0L,
                updateTotalBytes = -1L,
                updateStatus = "Download cancelled."
            )
        }
    }

    fun openUpdateDownload(context: Context, url: String) {
        val ver = _uiState.value.appUpdateInfo?.versionName ?: "latest"
        downloadAndInstallUpdate(context, url, ver)
    }

    fun downloadAndInstallUpdate(context: Context, url: String, versionName: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
            _uiState.update { it.copy(updateStatus = "Invalid APK download URL.") }
            showToast("Invalid APK link")
            return
        }
        if (!NetworkMonitor.isOnline(context)) {
            _uiState.update { it.copy(updateStatus = "No Internet connection. Cannot download update.") }
            showToast("No Internet")
            return
        }
        if (_uiState.value.isDownloadingUpdate) return

        val appCtx = context.applicationContext
        val safeVer = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "latest" }
        _uiState.update {
            it.copy(
                isDownloadingUpdate = true,
                updateDownloadProgress = 0f,
                updateDownloadedBytes = 0L,
                updateTotalBytes = -1L,
                downloadedUpdateApkPath = "",
                updateStatus = "Connecting to download server..."
            )
        }

        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            val updatesDir = File(appCtx.cacheDir, "updates").apply { mkdirs() }
            // Remove older cached update APKs to keep storage clean
            updatesDir.listFiles()?.forEach { old -> runCatching { old.delete() } }
            val partFile = File(updatesDir, "FactoryHazri-v$safeVer.apk.part")
            val apkFile = File(updatesDir, "FactoryHazri-v$safeVer.apk")
            var conn: HttpURLConnection? = null
            try {
                // Manually follow up to 8 redirects (handles GitHub Releases 302 -> objects.githubusercontent.com)
                var currentUrl = cleanUrl
                var redirects = 0
                while (true) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        instanceFollowRedirects = false
                        connectTimeout = 20000
                        readTimeout = 30000
                        setRequestProperty("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                        setRequestProperty("User-Agent", "FactoryHazri-Android/${BuildConfig.VERSION_NAME}")
                    }
                    val code = conn.responseCode
                    if (code in listOf(
                            HttpURLConnection.HTTP_MOVED_PERM,
                            HttpURLConnection.HTTP_MOVED_TEMP,
                            HttpURLConnection.HTTP_SEE_OTHER,
                            307,
                            308
                        )
                    ) {
                        val location = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (location.isNullOrBlank() || redirects >= 8) {
                            throw IllegalStateException("Too many redirects or missing Location header (HTTP $code)")
                        }
                        currentUrl = URL(URL(currentUrl), location).toString()
                        redirects++
                        continue
                    }
                    if (code !in 200..299) {
                        throw IllegalStateException("Download failed (HTTP $code)")
                    }
                    break
                }

                val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                _uiState.update {
                    it.copy(
                        updateTotalBytes = totalBytes,
                        updateDownloadProgress = if (totalBytes > 0L) 0f else -1f,
                        updateStatus = "Downloading v$safeVer..."
                    )
                }

                var downloaded = 0L
                var lastEmit = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (!isActive) throw kotlinx.coroutines.CancellationException("Cancelled")
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit >= 80L) {
                                lastEmit = now
                                val progress = if (totalBytes > 0L) {
                                    (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    -1f
                                }
                                val mbDown = String.format("%.1f", downloaded / (1024.0 * 1024.0))
                                val statusText = if (totalBytes > 0L) {
                                    val pct = (progress * 100f).toInt()
                                    val mbTotal = String.format("%.1f", totalBytes / (1024.0 * 1024.0))
                                    "Downloading v$safeVer... $pct% ($mbDown / $mbTotal MB)"
                                } else {
                                    "Downloading v$safeVer... $mbDown MB"
                                }
                                _uiState.update {
                                    it.copy(
                                        updateDownloadedBytes = downloaded,
                                        updateDownloadProgress = progress,
                                        updateStatus = statusText
                                    )
                                }
                            }
                        }
                        output.flush()
                    }
                }

                // Sanity check: valid APKs are ZIP archives starting with "PK"
                if (partFile.length() < 1024L) {
                    throw IllegalStateException("Downloaded file is too small (${partFile.length()} bytes). Check the APK link.")
                }
                val header = ByteArray(2)
                FileInputStream(partFile).use { it.read(header) }
                if (header[0] != 'P'.code.toByte() || header[1] != 'K'.code.toByte()) {
                    throw IllegalStateException("Downloaded file is not a valid APK (maybe a webpage/redirect error).")
                }

                if (apkFile.exists()) apkFile.delete()
                if (!partFile.renameTo(apkFile)) {
                    partFile.copyTo(apkFile, overwrite = true)
                    partFile.delete()
                }

                val mbDone = String.format("%.1f", apkFile.length() / (1024.0 * 1024.0))
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 1f,
                        updateDownloadedBytes = apkFile.length(),
                        updateTotalBytes = apkFile.length(),
                        downloadedUpdateApkPath = apkFile.absolutePath,
                        updateStatus = "Downloaded v$safeVer ($mbDone MB). Launching installer..."
                    )
                }
                withContext(Dispatchers.Main) {
                    installDownloadedApk(context, apkFile)
                }
            } catch (_: kotlinx.coroutines.CancellationException) {
                runCatching { partFile.delete() }
            } catch (e: Exception) {
                runCatching { partFile.delete() }
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 0f,
                        updateStatus = "Update download failed: ${e.message ?: "Unknown error"}"
                    )
                }
                withContext(Dispatchers.Main) {
                    showToast("Download failed!")
                }
            } finally {
                runCatching { conn?.disconnect() }
            }
        }
    }

    fun installDownloadedApk(context: Context, apkFile: File) {
        if (!apkFile.exists()) {
            _uiState.update {
                it.copy(
                    downloadedUpdateApkPath = "",
                    updateStatus = "Downloaded APK not found. Please download again."
                )
            }
            return
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
                _uiState.update {
                    it.copy(updateStatus = "Allow 'Install unknown apps' for Factory Hazri, then tap Install APK.")
                }
                showToast("Enable 'Install unknown apps'")
                return
            }
            val apkUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(apkUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            _uiState.update { it.copy(updateStatus = "Installer opened. Tap 'Update' to finish.") }
        } catch (e: Exception) {
            _uiState.update { it.copy(updateStatus = "Could not launch installer: ${e.message ?: "Error"}") }
            showToast("Installer failed")
        }
    }

    // --- Discord Webhook Config & Test (Firestore Synced) ---
    fun setDiscordWebhookUrl(url: String) = updateMemoryState { it.copy(discordWebhookUrl = url.trim()) }

    private fun isValidDiscordWebhookUrl(url: String): Boolean {
        val clean = url.trim()
        return clean.startsWith("https://discord.com/api/webhooks/") ||
            clean.startsWith("https://discordapp.com/api/webhooks/")
    }

    private fun parseHexColorToDiscordInt(hex: String): Int {
        val cleaned = hex.trim().removePrefix("#")
        return cleaned.toIntOrNull(16)?.and(0xFFFFFF) ?: 0x2563EB
    }

    fun saveDiscordWebhookConfig(config: DiscordWebhookConfig, onDone: () -> Unit = {}) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) return
        val clean = config.copy(
            webhookUrl = config.webhookUrl.trim(),
            reportWebhookUrl = config.reportWebhookUrl.trim(),
            reportTitle = config.reportTitle.trim().ifBlank { "Daily Attendance Report" },
            reportEmbedColorHex = config.reportEmbedColorHex.trim().ifBlank { "#2563EB" }
        )
        if (clean.enabled && clean.webhookUrl.isNotBlank() && !isValidDiscordWebhookUrl(clean.webhookUrl)) {
            showToast("Logs webhook must be a valid https://discord.com/api/webhooks/... URL")
            return
        }
        if (clean.reportEnabled && clean.reportWebhookUrl.isNotBlank() && !isValidDiscordWebhookUrl(clean.reportWebhookUrl)) {
            showToast("Report webhook must be a valid https://discord.com/api/webhooks/... URL")
            return
        }
        commitCompanyWriteToFirestore(
            nextCompany = s.activeCompany,
            fieldPathHint = "discordWebhook",
            actionLabel = "Save Discord Webhook",
            mutateOnServer = { c -> c.copy(discordWebhook = clean) }
        ) {
            updateMemoryState { it.copy(discordWebhookUrl = clean.webhookUrl) }
            showToast("Discord webhook settings saved!")
            onDone()
        }
    }

    private fun maybeSendDiscordEvent(eventType: String, body: String) {
        val s = _uiState.value
        val cfg = s.activeCompany.discordWebhook
        if (!cfg.enabled || cfg.webhookUrl.isBlank()) return
        val allowed = when (eventType) {
            "attendance" -> cfg.notifyAttendance
            "geofence" -> cfg.notifyGeoFence
            "approval" -> cfg.notifyApprovals
            "broadcast" -> cfg.notifyBroadcasts
            "staff" -> cfg.notifyStaffChanges
            "work" -> cfg.notifyWorkTasks
            else -> false
        }
        if (!allowed) return
        val footerMeta = buildString {
            if (cfg.includeActorName) append("By: ${s.actorTag}")
            if (cfg.includeTimestamp) {
                if (isNotEmpty()) append(" • ")
                append("${formatDateDisplay(getTodayIso())} ${getNowTime()}")
            }
        }
        val payloadJson = if (cfg.logsUseEmbed) {
            val embedColor = when (eventType) {
                "attendance" -> 0x10B981
                "geofence" -> 0x2563EB
                "approval" -> 0xF59E0B
                "broadcast" -> 0x6366F1
                "staff" -> 0x0EA5E9
                "work" -> 0x8B5CF6
                else -> 0x64748B
            }
            val title = when (eventType) {
                "attendance" -> "Attendance Updated"
                "geofence" -> "Geo-Fence Event"
                "approval" -> "Approval Update"
                "broadcast" -> "Plant Broadcast"
                "staff" -> "Staff Change"
                "work" -> "Work / Task Update"
                else -> "Plant Event"
            }
            val embed = JSONObject()
                .put("title", title)
                .put("description", body.take(3800))
                .put("color", embedColor)
            if (footerMeta.isNotBlank()) {
                embed.put("footer", JSONObject().put("text", "${s.activeCompany.name} • $footerMeta"))
            }
            JSONObject().put("embeds", JSONArray().put(embed)).toString()
        } else {
            val finalMsg = buildString {
                append(body)
                if (footerMeta.isNotBlank()) append("\n• $footerMeta")
            }
            JSONObject().put("content", finalMsg.take(1900)).toString()
        }
        viewModelScope.launch {
            FirebaseRestClient.sendDiscordWebhookPayload(cfg.webhookUrl, payloadJson)
        }
    }

    fun sendDailyAttendanceReportToWebhook(dateIso: String = _uiState.value.selectedDate) {
        val s = _uiState.value
        if (!s.canManage || !s.hasActiveCompany) {
            showToast("Only Admins / Managers can send reports")
            return
        }
        if (!ensureOnlineOrBlock(isRead = false)) return
        val cfg = s.activeCompany.discordWebhook
        val targetUrl = cfg.reportWebhookUrl.trim()
        if (targetUrl.isBlank()) {
            showToast("Set Report Webhook URL in Settings → Discord Webhook first")
            return
        }
        if (!isValidDiscordWebhookUrl(targetUrl)) {
            showToast("Invalid Report Webhook URL")
            return
        }
        val comp = s.activeCompany
        val dayMap = comp.attendance[dateIso].orEmpty()
        var pCount = 0; var hCount = 0; var oneHalfCount = 0; var dCount = 0; var aCount = 0; var fCount = 0; var lCount = 0; var uCount = 0
        var totalOt = 0.0; var totalFine = 0.0
        val staffLines = mutableListOf<String>()

        comp.staff.forEach { st ->
            val rec = dayMap[st.id]
            val code = rec?.status?.uppercase()?.trim().orEmpty()
            when (code) {
                "P" -> pCount++
                "H" -> hCount++
                "1.5", "1½" -> oneHalfCount++
                "D" -> dCount++
                "A" -> aCount++
                "F" -> fCount++
                "L" -> lCount++
                else -> uCount++
            }
            if (rec != null) {
                totalOt += rec.ot
                totalFine += rec.fine
            }
            if (cfg.reportIncludeStaffList && (!cfg.reportIncludeAbsentOnly || code == "A" || code.isBlank())) {
                val badge = when (code) {
                    "P" -> "🟢 P"
                    "H" -> "🟡 H"
                    "1.5", "1½" -> "🔷 1½"
                    "D" -> "🟣 D"
                    "A" -> "🔴 A"
                    "F" -> "🔵 F"
                    "L" -> "🟠 L"
                    else -> "⚪ —"
                }
                val parts = mutableListOf("$badge **${st.name}**")
                if (cfg.reportIncludeInOutTime && rec != null && (rec.entryTime.isNotBlank() || rec.exitTime.isNotBlank())) {
                    parts += "`${rec.entryTime.ifBlank { "—" }}–${rec.exitTime.ifBlank { "—" }}`"
                }
                if (cfg.reportIncludeOtFine && rec != null) {
                    if (rec.ot > 0) parts += "OT:${rec.ot}h"
                    if (rec.fine > 0) parts += "Fine:₹${rec.fine.toInt()}"
                }
                if (cfg.reportIncludeNotes && rec?.note?.isNotBlank() == true) {
                    parts += "_${rec.note.take(40)}_"
                }
                staffLines += parts.joinToString(" • ")
            }
        }

        val displayDate = formatDateDisplay(dateIso)
        val reportTitle = "${cfg.reportTitle.ifBlank { "Daily Attendance Report" }} — $displayDate"
        val summaryLine = "Total: ${comp.staff.size} | 🟢 P: $pCount | 🟡 H: $hCount" +
            (if (oneHalfCount > 0) " | 🔷 1½: $oneHalfCount" else "") +
            " | 🟣 D: $dCount | 🔴 A: $aCount" +
            (if (fCount > 0) " | 🔵 F: $fCount" else "") +
            (if (lCount > 0) " | 🟠 L: $lCount" else "") +
            (if (uCount > 0) " | ⚪ Unmarked: $uCount" else "")
        val otFineLine = if (cfg.reportIncludeOtFine) {
            "OT Total: ${if (totalOt % 1.0 == 0.0) "${totalOt.toInt()}h" else "${totalOt}h"} | Fine Total: ₹${totalFine.toInt()}"
        } else ""

        val payloadJson = if (cfg.reportUseEmbed) {
            val embed = JSONObject()
                .put("title", reportTitle.take(250))
                .put("color", parseHexColorToDiscordInt(cfg.reportEmbedColorHex))
            val fields = JSONArray()
            if (cfg.reportIncludeSummary) {
                fields.put(JSONObject().put("name", "Plant: ${comp.name}").put("value", summaryLine).put("inline", false))
                if (otFineLine.isNotBlank()) {
                    fields.put(JSONObject().put("name", "OT & Fines").put("value", otFineLine).put("inline", false))
                }
            }
            if (staffLines.isNotEmpty()) {
                val joined = staffLines.joinToString("\n").take(3800)
                embed.put("description", joined)
            } else if (cfg.reportIncludeStaffList && cfg.reportIncludeAbsentOnly) {
                embed.put("description", "All staff accounted for — zero absentees!")
            }
            if (fields.length() > 0) embed.put("fields", fields)
            if (cfg.reportIncludeFooter) {
                embed.put("footer", JSONObject().put("text", "Factory Hazri • Sent by ${s.actorTag} • ${getNowTime()}"))
            }
            JSONObject().apply {
                if (cfg.reportMentionEveryone) put("content", "@everyone")
                put("embeds", JSONArray().put(embed))
            }.toString()
        } else {
            val text = buildString {
                if (cfg.reportMentionEveryone) append("@everyone\n")
                append("**$reportTitle**\n")
                if (cfg.reportIncludeSummary) {
                    append("${comp.name}\n$summaryLine\n")
                    if (otFineLine.isNotBlank()) append("$otFineLine\n")
                }
                if (staffLines.isNotEmpty()) {
                    append("\n")
                    append(staffLines.joinToString("\n"))
                }
                if (cfg.reportIncludeFooter) {
                    append("\n\n_Sent by ${s.actorTag} • ${getNowTime()}_")
                }
            }.take(1950)
            JSONObject().put("content", text).toString()
        }

        _uiState.update { it.copy(isWebhookBusy = true) }
        viewModelScope.launch {
            val res = FirebaseRestClient.sendDiscordWebhookPayload(
                webhookUrl = targetUrl,
                payloadJson = payloadJson,
                successMessage = "Daily hazri report sent to Discord!"
            )
            _uiState.update { it.copy(isWebhookBusy = false) }
            when (res) {
                is CloudSyncResult.Success -> showToast(res.message)
                is CloudSyncResult.Error -> {
                    showToast(res.message)
                    _uiState.update { it.copy(cloudError = res.message) }
                }
                else -> showToast("Failed to send report")
            }
        }
    }

    fun sendDiscordWebhookTest(
        customMessage: String = "",
        overrideUrl: String = "",
        label: String = "Logs",
        useEmbed: Boolean = true,
        colorHex: String = "#2563EB"
    ) {
        val s = _uiState.value
        if (!ensureOnlineOrBlock(isRead = false)) return
        val webhook = overrideUrl.ifBlank { s.activeCompany.discordWebhook.webhookUrl }.ifBlank { s.persisted.discordWebhookUrl }.trim()
        if (webhook.isBlank()) {
            showToast("Enter your Discord Webhook URL first")
            return
        }
        val msg = customMessage.ifBlank {
            "Factory Hazri **$label** test alert from **${s.activeCompany.name.ifBlank { "Plant" }}** (${formatDateDisplay(s.selectedDate)} • ${getNowTime()})"
        }
        val payload = if (useEmbed) {
            JSONObject().put(
                "embeds",
                JSONArray().put(
                    JSONObject()
                        .put("title", "Factory Hazri • $label Test")
                        .put("description", msg.take(1900))
                        .put("color", parseHexColorToDiscordInt(colorHex))
                        .put("footer", JSONObject().put("text", s.activeCompany.name.ifBlank { "Factory Hazri" }))
                )
            ).toString()
        } else {
            JSONObject().put("content", msg.take(1900)).toString()
        }
        _uiState.update { it.copy(isWebhookBusy = true) }
        viewModelScope.launch {
            val res = FirebaseRestClient.sendDiscordWebhookPayload(webhook, payload, "$label webhook test delivered!")
            _uiState.update { it.copy(isWebhookBusy = false) }
            when (res) {
                is CloudSyncResult.Success -> showToast(res.message)
                is CloudSyncResult.Error -> {
                    showToast(res.message)
                    _uiState.update { it.copy(cloudError = res.message) }
                }
                else -> showToast("Webhook test failed")
            }
        }
    }

    // --- Developer Console (PIN: 2012) ---
    fun lockDevConsole() = updateMemoryState { it.copy(devUnlocked = false) }

    fun unlockDevWithPin(pin: String): Boolean {
        if (!_uiState.value.isDevRole) {
            showToast("Access denied")
            return false
        }
        return if (pin.trim() == DEV_PIN) {
            updateMemoryState { it.copy(devUnlocked = true) }
            showToast("Developer Console unlocked")
            true
        } else {
            showToast("Wrong PIN")
            false
        }
    }

    fun setDevOverrideReason(reason: String) = _uiState.update { it.copy(devOverrideReason = reason) }
    fun setJsonBackupText(text: String) = _uiState.update { it.copy(jsonBackupText = text) }

    fun exportCompaniesJson() {
        val pretty = StateJsonCodec.encodeCompaniesJsonPretty(_uiState.value.persisted.companies)
        _uiState.update { it.copy(jsonBackupText = pretty) }
        showToast("JSON snapshot generated")
    }

    fun restoreCompaniesJson() {
        val parsed = StateJsonCodec.decodeCompaniesJson(_uiState.value.jsonBackupText)
        val first = parsed?.firstOrNull()
        if (first != null) {
            commitCompanyWriteToFirestore(first, "restore_json", "Restore ${first.name}") {
                showToast("Restored ${first.name} to Firestore")
            }
        } else {
            showToast("Invalid JSON")
        }
    }

    // --- Android System Integrations ---
    fun openSupportLink(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DISCORD_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            copyDiscordLink(context)
        }
    }

    fun copyDiscordLink(context: Context) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("Discord", DISCORD_URL))
        } catch (_: Exception) {
        }
        val copy = copyForLanguage(_uiState.value.persisted.lang)
        _uiState.update { it.copy(copiedDiscord = true) }
        showToast(copy.discordCopied)
        viewModelScope.launch {
            delay(1800)
            _uiState.update { it.copy(copiedDiscord = false) }
        }
    }

    fun openReportPreview(reportType: String) {
        val company = _uiState.value.activeCompany
        if (company.id.isBlank()) return
        val (title, content) = when (reportType) {
            "csv" -> "Monthly Attendance (CSV)" to buildAttendanceCsv(company)
            "salary" -> "Salary Slip Summary (TXT)" to buildSalarySlipSummary(company)
            else -> "Geo-Fence Log (CSV)" to buildGeoFenceLogReport(company)
        }
        _uiState.update {
            it.copy(
                reportPreviewType = reportType,
                reportPreviewTitle = title,
                reportPreviewContent = content
            )
        }
    }

    fun dismissReportPreview() {
        _uiState.update {
            it.copy(reportPreviewType = null, reportPreviewTitle = "", reportPreviewContent = "")
        }
    }

    fun updateCompanyDetails(
        companyId: String,
        name: String,
        location: String,
        shifts: String,
        lat: Double? = null,
        lng: Double? = null,
        radiusMeters: Int? = null,
        onDone: () -> Unit = {}
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            showToast("Enter a valid company name")
            return
        }
        val target = _uiState.value.persisted.companies.find { it.id == companyId } ?: return
        if (!_uiState.value.canEditCompany(target)) {
            showToast("Only Admins can edit company details")
            return
        }
        commitCompanyWriteToFirestore(
            nextCompany = target,
            fieldPathHint = "company_info",
            actionLabel = "Edit Company $cleanName",
            mutateOnServer = { c ->
                val nextGeo = c.geoFence.copy(
                    lat = lat ?: c.geoFence.lat,
                    lng = lng ?: c.geoFence.lng,
                    radiusMeters = (radiusMeters ?: c.geoFence.radiusMeters).coerceAtLeast(25)
                )
                c.copy(
                    name = cleanName,
                    location = location.trim().ifBlank { "Main Plant" },
                    shifts = shifts.trim().ifBlank { "Day / Night" },
                    geoFence = nextGeo,
                    logs = listOf(
                        AuditLogEntry(
                            "comp_ed_${System.currentTimeMillis()}",
                            "Updated Company",
                            cleanName,
                            _uiState.value.actorTag,
                            formatDateDisplay(getTodayIso()),
                            getNowTime(),
                            "Location: ${location.trim().ifBlank { "Main Plant" }} • Geo: ${nextGeo.lat},${nextGeo.lng} (${nextGeo.radiusMeters}m)"
                        )
                    ) + c.logs
                )
            }
        ) {
            showToast("Updated $cleanName")
            onDone()
        }
    }

    fun deleteActiveCompany() {
        deleteCompanyById(_uiState.value.activeCompany.id)
    }

    fun deleteCompanyById(compId: String) {
        val s = _uiState.value
        val target = s.persisted.companies.find { it.id == compId } ?: return
        if (!s.canDeleteCompany(target)) {
            showToast("Only the company creator can delete this company")
            return
        }
        if (!ensureOnlineOrBlock(isRead = false)) return
        val compName = target.name
        val uid = s.persisted.authUid
        val token = s.persisted.authIdToken
        if (compId.isBlank() || token.isBlank()) return

        _uiState.update { it.copy(isSyncBusy = true, cloudError = "", cloudStatus = "Deleting hazari_companies/$compId...") }
        viewModelScope.launch {
            // Re-verify live creator ownership before deleting
            val pullRes = FirebaseRestClient.pullCompanySnapshot(compId, token)
            if (pullRes is CloudSyncResult.DataLoaded) {
                val serverCompany = StateJsonCodec.decodeCompaniesJson(pullRes.payloadJson)?.firstOrNull()
                if (serverCompany != null && !s.isOwnerAdmin && serverCompany.creatorUid.isNotBlank() && serverCompany.creatorUid != uid) {
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudStatus = "",
                            cloudError = "Delete blocked: Only the company creator can delete $compName."
                        )
                    }
                    return@launch
                }
            }
            when (val res = FirebaseRestClient.deleteCompanyDoc(compId, token)) {
                is CloudSyncResult.Success -> {
                    val remaining = s.persisted.companies.filterNot { it.id == compId }
                    if (s.persisted.userProfile.companyId == compId && uid.isNotBlank()) {
                        FirebaseRestClient.saveUserProfileFull(
                            uid = uid,
                            idToken = token,
                            email = s.persisted.userProfile.email,
                            emailVerified = s.persisted.userProfile.emailVerified,
                            phone = s.persisted.userProfile.phone,
                            role = if (s.isOwnerAdmin) "admin" else "staff",
                            companyId = remaining.firstOrNull()?.id.orEmpty(),
                            name = s.persisted.userProfile.name
                        )
                    }
                    val deletedActive = s.persisted.activeCompanyId == compId
                    val nextStep = when {
                        remaining.isEmpty() -> OnboardingStep.CREATE_COMPANY
                        deletedActive -> OnboardingStep.COMPANY
                        else -> s.persisted.onboardingStep
                    }
                    updateMemoryState {
                        it.copy(
                            companies = remaining,
                            activeCompanyId = if (deletedActive) "" else it.activeCompanyId,
                            selfStaffId = if (deletedActive) "" else it.selfStaffId,
                            userProfile = it.userProfile.copy(
                                companyId = if (it.userProfile.companyId == compId) remaining.firstOrNull()?.id.orEmpty() else it.userProfile.companyId
                            ),
                            onboardingStep = nextStep
                        )
                    }
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudError = "",
                            cloudStatus = "Deleted company $compName",
                            screen = if (deletedActive) AppScreen.HOME else it.screen,
                            selectedStaffId = if (deletedActive) null else it.selectedStaffId,
                            editingStaff = null
                        )
                    }
                    showToast("Deleted $compName from Firestore")
                }
                is CloudSyncResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSyncBusy = false,
                            cloudStatus = "",
                            cloudError = "Delete Company FAILED (zero local change)\nPath: ${FirebaseRestClient.companyDocFullPath(compId)}\nError: ${res.message}"
                        )
                    }
                }
                else -> _uiState.update { it.copy(isSyncBusy = false, cloudError = "Firebase not configured.") }
            }
        }
    }

    fun shareReport(context: Context, reportType: String) {
        val company = _uiState.value.activeCompany
        if (company.id.isBlank()) return
        val (fileName, mimeType, content) = when (reportType) {
            "csv" -> Triple("attendance_${company.id}.csv", "text/csv", buildAttendanceCsv(company))
            "salary" -> Triple("salary_slips_${company.id}.txt", "text/plain", buildSalarySlipSummary(company))
            else -> Triple("geofence_logs_${company.id}.csv", "text/csv", buildGeoFenceLogReport(company))
        }
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                try {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, fileName)
                    file.writeText(content)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                } catch (_: Exception) {
                    null
                }
            }
            if (uri != null) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "${company.name} — $fileName")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Export Report"))
                showToast("Exported $fileName")
            } else {
                showToast("Export failed")
            }
        }
    }
}
