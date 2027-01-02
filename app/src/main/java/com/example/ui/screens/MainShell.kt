package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccessRole
import com.example.data.AppScreen
import com.example.data.OnboardingStep
import com.example.data.ThemeMode
import com.example.ui.FactoryHazriUiState
import com.example.ui.FactoryHazriViewModel
import com.example.ui.components.AddAdminDialog
import com.example.ui.components.AddAdvanceDialog
import com.example.ui.components.AddStaffDialog
import com.example.ui.components.AttendanceDetailDialog
import com.example.ui.components.EditStaffDialog
import com.example.ui.components.ReportPreviewDialog
import com.example.ui.localization.AppCopy
import com.example.ui.theme.AmberHalf
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldPresent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.RoseAbsent
import kotlinx.coroutines.launch

private data class NavItem(
    val screen: AppScreen,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MainAppShell(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val isSecondary = state.screen != AppScreen.HOME && !(state.isStaffRole && state.screen == AppScreen.SELF)
    BackHandler(enabled = drawerState.isOpen || isSecondary) {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            viewModel.goBack()
        }
    }

    val drawerItems = buildList {
        add(NavItem(AppScreen.HOME, copy.home, Icons.Filled.Home))
        if (state.canManage) {
            add(NavItem(AppScreen.ATTENDANCE, copy.dailyHazri, Icons.Filled.CalendarMonth))
            add(NavItem(AppScreen.STAFF, copy.staffList, Icons.Filled.Group))
            add(NavItem(AppScreen.LOCATIONS, copy.locations, Icons.Filled.LocationOn))
        } else {
            add(NavItem(AppScreen.SELF, copy.myAttendance, Icons.Filled.Group))
        }
        add(NavItem(AppScreen.WORK, if (state.canManage) copy.manageWork else "Work", Icons.Filled.Work))
        add(NavItem(AppScreen.BROADCAST, copy.broadcast, Icons.Filled.Campaign))
        add(NavItem(AppScreen.APPROVALS, copy.myApprovals, Icons.Filled.CheckCircle))
        if (state.canManage) {
            add(NavItem(AppScreen.REPORTS, copy.reports, Icons.Filled.Description))
            add(NavItem(AppScreen.ADMINS, copy.adminsMods, Icons.Filled.AdminPanelSettings))
            add(NavItem(AppScreen.LOGS, copy.auditLogs, Icons.Filled.History))
        }
        add(NavItem(AppScreen.SETTINGS, copy.settings, Icons.Filled.Settings))
        if (state.isDevRole) {
            add(NavItem(AppScreen.DEV, copy.devConsole, Icons.Filled.Terminal))
        }
    }

    val bottomItems = buildList {
        add(NavItem(AppScreen.HOME, copy.home, Icons.Filled.Home))
        add(NavItem(if (state.isStaffRole) AppScreen.SELF else AppScreen.ATTENDANCE, copy.attendance, Icons.Filled.CalendarMonth))
        if (state.canManage) {
            add(NavItem(AppScreen.LOCATIONS, "Geo", Icons.Filled.LocationOn))
            add(NavItem(AppScreen.LOGS, "Logs", Icons.Filled.History))
        } else {
            add(NavItem(AppScreen.WORK, "Work", Icons.Filled.Work))
            add(NavItem(AppScreen.BROADCAST, "Alerts", Icons.Filled.Campaign))
        }
        add(NavItem(AppScreen.SETTINGS, copy.settings, Icons.Filled.Settings))
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.width(292.dp)
            ) {
                Column(modifier = Modifier.fillMaxHeight().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.activeCompany.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "Role: ${state.persisted.accessRole.displayLabel.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.mutedText
                            )
                        }
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close drawer")
                        }
                    }
                    HorizontalDivider(color = semantic.cardBorder)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        drawerItems.forEach { item ->
                            val selected = state.screen == item.screen
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) CobaltPrimary else Color.Transparent)
                                    .clickable {
                                        viewModel.navigateTo(item.screen)
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = semantic.cardBorder)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch { drawerState.close() }
                                    viewModel.setOnboardingStep(OnboardingStep.COMPANY)
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = AmberHalf, modifier = Modifier.size(19.dp))
                            Text(copy.switchCompany, style = MaterialTheme.typography.labelLarge, color = AmberHalf)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch { drawerState.close() }
                                    viewModel.signOut()
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = RoseAbsent, modifier = Modifier.size(19.dp))
                            Text("Sign Out", style = MaterialTheme.typography.labelLarge, color = RoseAbsent)
                        }
                    }

                    HorizontalDivider(color = semantic.cardBorder)
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(copy.builtBy, style = MaterialTheme.typography.labelLarge)
                        androidx.compose.material3.Button(
                            onClick = { viewModel.openSupportLink(context) },
                            shape = RoundedCornerShape(12.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("drawer_support_button")
                        ) {
                            Text("Support", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.dp, Color.Transparent),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.statusBarsPadding()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (state.screen == AppScreen.PROFILE || state.screen == AppScreen.DISCORD_WEBHOOK) {
                                        IconButton(onClick = { viewModel.goBack() }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { scope.launch { drawerState.open() } },
                                            modifier = Modifier.testTag("open_drawer_button")
                                        ) {
                                            Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.activeCompany.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val actorShown = if (state.isStaffRole) state.currentSelfStaff?.name ?: "" else state.persisted.activeActor
                                        Text(
                                            text = "${state.persisted.accessRole.displayLabel.uppercase()} • $actorShown",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.refreshActiveCompanyFromServer(silentOnSuccess = false) },
                                        enabled = !state.isSyncBusy,
                                        modifier = Modifier.testTag("header_refresh_button")
                                    ) {
                                        if (state.isSyncBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = CobaltPrimary
                                            )
                                        } else {
                                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh from Firestore", tint = CobaltPrimary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    if (state.canManage) {
                                        IconButton(onClick = { viewModel.navigateTo(AppScreen.LOGS) }) {
                                            Icon(Icons.Filled.History, contentDescription = "Audit logs", tint = CobaltPrimary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.cycleThemeMode() },
                                        modifier = Modifier.testTag("header_theme_toggle")
                                    ) {
                                        val icon = when (state.persisted.themeMode) {
                                            ThemeMode.DAY -> Icons.Filled.LightMode
                                            ThemeMode.NIGHT -> Icons.Filled.DarkMode
                                            ThemeMode.SYSTEM -> Icons.Filled.Monitor
                                        }
                                        val tint = when (state.persisted.themeMode) {
                                            ThemeMode.DAY -> AmberHalf
                                            ThemeMode.NIGHT -> Color(0xFFA5B4FC)
                                            ThemeMode.SYSTEM -> CobaltPrimary
                                        }
                                        Icon(icon, contentDescription = "Toggle theme", tint = tint, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            HorizontalDivider(color = semantic.cardBorder)
                        }
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            bottomItems.forEach { item ->
                                val selected = state.screen == item.screen
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.screen) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CobaltPrimary,
                                        selectedTextColor = CobaltPrimary,
                                        indicatorColor = CobaltPrimary.copy(alpha = 0.14f)
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            Spacer(Modifier.height(8.dp))
                            bottomItems.forEach { item ->
                                NavigationRailItem(
                                    selected = state.screen == item.screen,
                                    onClick = { viewModel.navigateTo(item.screen) },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Role View Switcher Strip: VISIBLE ONLY when logged in with owner admin account
                            if (state.isOwnerAdmin) {
                                RoleViewSwitcher(
                                    activeRole = state.persisted.accessRole,
                                    label = copy.testRole,
                                    onSelect = { viewModel.setAccessRole(it) }
                                )
                            }

                            val patch = state.activeLivePatch
                            AnimatedVisibility(
                                visible = patch.noticeBannerEnabled &&
                                    patch.noticeBanner.isNotBlank() &&
                                    state.remoteNoticeDismissedVersion != patch.patchVersion
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CobaltPrimary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth().testTag("live_patch_notice_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Campaign,
                                            contentDescription = "Notice",
                                            tint = CobaltPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = patch.noticeBanner,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { viewModel.dismissRemoteNoticeBanner() }) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Dismiss notice",
                                                tint = CobaltPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(visible = state.isDevRole && state.cloudError.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = RoseAbsent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth().testTag("cloud_error_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SelectionContainer(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                                            Text(
                                                text = state.cloudError,
                                                color = RoseAbsent,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        IconButton(onClick = { viewModel.clearCloudError() }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Dismiss error", tint = RoseAbsent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            androidx.compose.animation.AnimatedVisibility(visible = state.isDevRole && state.cloudStatus.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = EmeraldPresent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, EmeraldPresent.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth().testTag("cloud_status_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SelectionContainer(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                                            Text(
                                                text = state.cloudStatus,
                                                color = EmeraldPresent,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontFamily = JetBrainsMono,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        IconButton(onClick = { viewModel.clearCloudStatus() }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Dismiss status", tint = EmeraldPresent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            when (state.screen) {
                                AppScreen.HOME -> HomeDashboardScreen(state, copy, viewModel)
                                AppScreen.ATTENDANCE -> if (state.canManage) AttendanceScreen(state, copy, viewModel)
                                AppScreen.STAFF -> if (state.canManage) StaffListScreen(state, copy, viewModel)
                                AppScreen.PROFILE, AppScreen.SELF -> StaffProfileScreen(state, copy, viewModel)
                                AppScreen.LOCATIONS -> if (state.canManage) LocationsScreen(state, copy, viewModel)
                                AppScreen.ADMINS -> if (state.canManage) AdminsScreen(state, viewModel)
                                AppScreen.LOGS -> if (state.canManage) AuditLogsScreen(state, copy, viewModel)
                                AppScreen.DEV -> if (state.isDevRole) DevConsoleScreen(state, copy, viewModel)
                                AppScreen.SETTINGS -> SettingsScreen(state, copy, viewModel)
                                AppScreen.DISCORD_WEBHOOK -> if (!state.isStaffRole && (state.isDevRole || state.isOwnerAdmin || state.activeCompany.roleForUser.equals("Admin", ignoreCase = true))) DiscordWebhookScreen(state, viewModel)
                                AppScreen.REPORTS -> if (state.canManage) ReportsScreen(state, copy, viewModel)
                                AppScreen.WORK -> ManageWorkScreen(state, viewModel)
                                AppScreen.BROADCAST -> BroadcastScreen(state, viewModel)
                                AppScreen.APPROVALS -> ApprovalsScreen(state, viewModel)
                            }
                            Spacer(Modifier.height(16.dp))
                        }

                        // Floating Toast Notification
                        androidx.compose.animation.AnimatedVisibility(
                            visible = state.toastMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        ) {
                            state.toastMessage?.let { msg ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF0F172A),
                                    shadowElevation = 6.dp
                                ) {
                                    Text(
                                        text = msg,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Active Modals
    state.attModal?.let { if (state.canManage) AttendanceDetailDialog(it, state.actorTag, copy, viewModel) }
    if (state.showAddStaff && state.canManage) AddStaffDialog(state, copy, viewModel)
    state.editingStaff?.let { if (state.canManage) EditStaffDialog(it, state, copy, viewModel) }
    if (state.showAddAdmin && state.canManage) AddAdminDialog(state, viewModel)
    if (state.showAddAdvance && state.canManage) AddAdvanceDialog(copy, viewModel)
    state.reportPreviewType?.let { type ->
        ReportPreviewDialog(
            title = state.reportPreviewTitle,
            content = state.reportPreviewContent,
            reportType = type,
            viewModel = viewModel
        )
    }
}

@Composable
private fun RoleViewSwitcher(
    activeRole: AccessRole,
    label: String,
    onSelect: (AccessRole) -> Unit
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = semantic.cardBg,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${label.uppercase()}:",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.mutedText
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AccessRole.entries.forEach { role ->
                    val selected = activeRole == role
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) CobaltPrimary else semantic.inputBg,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelect(role) }
                            .testTag("role_chip_${role.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = role.displayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
