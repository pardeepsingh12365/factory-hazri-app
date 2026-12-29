package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppScreen
import com.example.data.FirebaseRestClient
import com.example.data.calculateDutyHours
import com.example.data.formatDateDisplay
import com.example.data.formatInr
import com.example.data.getTodayIso
import com.example.data.parseRoleColorHex
import com.example.data.roleColorHexFor
import com.example.ui.FactoryHazriUiState
import com.example.ui.FactoryHazriViewModel
import com.example.ui.components.StatusCodePill
import com.example.ui.components.SurfaceCard
import com.example.ui.localization.AppCopy
import com.example.ui.theme.AmberHalf
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldPresent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.OrangeGeo
import com.example.ui.theme.PinkBroadcast
import com.example.ui.theme.PurpleAdmin
import com.example.ui.theme.RoseAbsent
import com.example.ui.theme.TealWork

private data class HomeTileData(
    val screen: AppScreen,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun HomeDashboardScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val summary = state.todaySummary
    val geo = state.activeCompany.geoFence

    // Hero Summary Banner
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_plant_hero_1797778959808),
            contentDescription = "Plant dashboard banner",
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xE813327A), Color(0xDB1E3A8A), Color(0xCC312E81))
                    )
                )
        )
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isStaffRole) formatDateDisplay(state.selectedDate) else "${formatDateDisplay(state.selectedDate)} • ${state.activeTemplate?.name ?: "Default"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6E4FF)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (state.isStaffRole) copy.mySummaryTitle else copy.summaryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                if (state.canManage) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (geo.insideSite) EmeraldPresent.copy(alpha = 0.28f) else Color(0x33FFFFFF),
                        border = BorderStroke(1.dp, if (geo.insideSite) EmeraldPresent else Color(0x55FFFFFF))
                    ) {
                        Text(
                            text = if (geo.insideSite) copy.insideSite else copy.outsideSite,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SummaryStatChip(value = summary.present.toString(), label = "P", modifier = Modifier.weight(1f))
                SummaryStatChip(value = summary.absent.toString(), label = "A", modifier = Modifier.weight(1f))
                SummaryStatChip(value = summary.oneHalf.toString(), label = "1½", modifier = Modifier.weight(1f))
                SummaryStatChip(value = summary.doubleShift.toString(), label = "D", modifier = Modifier.weight(1f))
                SummaryStatChip(value = summary.halfDay.toString(), label = "H", modifier = Modifier.weight(1f))
                val otLabel = if (summary.otHours % 1.0 == 0.0) "${summary.otHours.toInt()}h" else "${summary.otHours}h"
                SummaryStatChip(value = otLabel, label = "OT", modifier = Modifier.weight(1f))
            }
        }
    }

    // 2-Column Action Grid
    val tiles = if (state.isStaffRole) {
        listOf(
            HomeTileData(AppScreen.SELF, copy.myAttendance, "P/H/1½/D/A, In/Out & Advance", Icons.Filled.CalendarMonth, EmeraldPresent),
            HomeTileData(AppScreen.WORK, "Work", "Assigned tasks", Icons.Filled.Work, TealWork),
            HomeTileData(AppScreen.BROADCAST, copy.broadcast, "Plant Alerts", Icons.Filled.Campaign, PinkBroadcast),
            HomeTileData(AppScreen.APPROVALS, copy.myApprovals, "Advance & Leave", Icons.Filled.CheckCircle, AmberHalf),
            HomeTileData(AppScreen.SETTINGS, copy.settings, "${copy.language} & Theme", Icons.Filled.Settings, Color(0xFF475569))
        )
    } else {
        val pendingApprovals = state.activeCompany.approvals.count { it.status == "Pending" }
        listOf(
            HomeTileData(AppScreen.STAFF, copy.staffList, "${state.activeCompany.staff.size} Members", Icons.Filled.Group, CobaltPrimary),
            HomeTileData(AppScreen.ATTENDANCE, copy.attendance, "Daily P/H/D/A & Notes", Icons.Filled.CalendarMonth, EmeraldPresent),
            HomeTileData(AppScreen.LOCATIONS, copy.locations, "${geo.radiusMeters}m Radius", Icons.Filled.LocationOn, OrangeGeo),
            HomeTileData(AppScreen.REPORTS, copy.reports, "CSV & PDF Share", Icons.Filled.Description, IndigoAccent),
            HomeTileData(AppScreen.WORK, copy.manageWork, "Shifts", Icons.Filled.Work, TealWork),
            HomeTileData(AppScreen.BROADCAST, copy.broadcast, "Plant Alerts", Icons.Filled.Campaign, PinkBroadcast),
            HomeTileData(AppScreen.APPROVALS, copy.myApprovals, "$pendingApprovals Pending", Icons.Filled.CheckCircle, AmberHalf),
            HomeTileData(AppScreen.ADMINS, copy.adminsMods, "${state.activeCompany.admins.size} Active", Icons.Filled.AdminPanelSettings, PurpleAdmin)
        )
    }

    val semantic = LocalSemanticColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { tile ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = semantic.cardBg,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { viewModel.navigateTo(tile.screen) }
                            .testTag("home_tile_${tile.screen.route}")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tile.tint,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(tile.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                text = tile.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tile.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowTiles.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryStatChip(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0x2BFFFFFF),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, fontFamily = JetBrainsMono)
            Text(label, color = Color(0xFFDBEAFE), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current

    val isAtToday = state.selectedDate >= getTodayIso()
    val daySummary = state.todaySummary
    val markedCount = daySummary.present + daySummary.absent + daySummary.oneHalf + daySummary.doubleShift + daySummary.halfDay
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val utcSdf = remember {
            SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
        }
        val initialMillis = remember(state.selectedDate) {
            runCatching { utcSdf.parse(state.selectedDate)?.time }.getOrNull() ?: System.currentTimeMillis()
        }
        val todayEndMillis = remember {
            val todayIso = getTodayIso()
            (runCatching { utcSdf.parse(todayIso)?.time }.getOrNull() ?: System.currentTimeMillis()) + 86_399_999L
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayEndMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = utcSdf.format(Date(millis))
                            viewModel.setSelectedDate(picked)
                        }
                        showDatePicker = false
                    }
                ) { Text("Select", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    // Date Stepper with clickable calendar DatePicker (strictly blocked at Today — no future dates)
    SurfaceCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.shiftSelectedDate(-1) }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous day")
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showDatePicker = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .testTag("attendance_date_picker_trigger")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick date", tint = CobaltPrimary, modifier = Modifier.size(16.dp))
                    Text(
                        text = formatDateDisplay(state.selectedDate),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMono
                    )
                }
                Text(
                    text = if (isAtToday) "Today • Tap to check back dates" else "Tap to change date",
                    style = MaterialTheme.typography.labelSmall,
                    color = CobaltPrimary
                )
            }
            IconButton(
                onClick = { viewModel.shiftSelectedDate(1) },
                enabled = !isAtToday,
                modifier = Modifier.testTag("attendance_next_day_btn")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next day",
                    tint = if (isAtToday) semantic.mutedText.copy(alpha = 0.35f) else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }

    // Main Attendance Total Summary Card
    SurfaceCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Attendance Summary", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Marked: $markedCount / ${state.activeCompany.staff.size}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMono,
                    color = CobaltPrimary
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LightStatChip(value = daySummary.present.toString(), label = "P", color = EmeraldPresent, modifier = Modifier.weight(1f))
                LightStatChip(value = daySummary.absent.toString(), label = "A", color = RoseAbsent, modifier = Modifier.weight(1f))
                LightStatChip(value = daySummary.oneHalf.toString(), label = "1½", color = TealWork, modifier = Modifier.weight(1f))
                LightStatChip(value = daySummary.doubleShift.toString(), label = "D", color = IndigoAccent, modifier = Modifier.weight(1f))
                LightStatChip(value = daySummary.halfDay.toString(), label = "H", color = AmberHalf, modifier = Modifier.weight(1f))
                val otTxt = if (daySummary.otHours % 1.0 == 0.0) "${daySummary.otHours.toInt()}h" else "${daySummary.otHours}h"
                LightStatChip(value = otTxt, label = "OT", color = CobaltPrimary, modifier = Modifier.weight(1f))
            }
        }
    }

    // Quick Template Fill Buttons
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = EmeraldPresent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, EmeraldPresent.copy(alpha = 0.35f)),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { viewModel.applyTemplateToDate("P") }
                .testTag("template_auto_present_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(copy.autoPresent, color = EmeraldPresent, style = MaterialTheme.typography.labelLarge)
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = RoseAbsent.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.35f)),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { viewModel.applyTemplateToDate("A") }
                .testTag("template_auto_absent_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(copy.autoAbsent, color = RoseAbsent, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    // Exact Firestore target path indicator
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = semantic.inputBg,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth().testTag("attendance_firestore_path_card")
    ) {
        Text(
            text = "Firestore Path: ${FirebaseRestClient.companyDocRelativePath(state.activeCompany.id)} (attendance.${state.selectedDate}.*)",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMono,
            color = semantic.mutedText,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }

    // Staff Attendance Cards
    val dayRecords = state.dayRecords
    state.activeCompany.staff.forEach { staff ->
        val rec = dayRecords[staff.id]
        val shiftHrs = calculateDutyHours(staff.shiftStart, staff.shiftEnd)

        SurfaceCard {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.openAttDetail(staff, state.selectedDate) }
                            .padding(vertical = 2.dp)
                    ) {
                        Text(staff.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${staff.shiftStart}–${staff.shiftEnd} (${shiftHrs}h) • In: ${rec?.entryTime?.ifBlank { "—" } ?: "—"} • Out: ${rec?.exitTime?.ifBlank { "—" } ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            color = semantic.mutedText
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("P", "H", "1.5", "D", "A").forEach { code ->
                        StatusCodePill(
                            code = code,
                            selected = rec?.status == code || (code == "1.5" && rec?.status == "1½"),
                            onClick = { viewModel.markAttendanceStatus(staff, code, state.selectedDate) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = semantic.cardBorder)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniActionChip(
                        label = "+ OT${if ((rec?.ot ?: 0.0) > 0) " (${rec!!.ot.toInt()}h)" else ""}",
                        onClick = { viewModel.openAttDetail(staff, state.selectedDate) }
                    )
                    MiniActionChip(
                        label = "+ Fine${if ((rec?.fine ?: 0.0) > 0) " (₹${rec!!.fine.toInt()})" else ""}",
                        onClick = { viewModel.openAttDetail(staff, state.selectedDate) }
                    )
                    MiniActionChip(
                        icon = Icons.Filled.Message,
                        label = if (!rec?.note.isNullOrBlank()) "Note" else "+ Note",
                        onClick = { viewModel.openAttDetail(staff, state.selectedDate) }
                    )
                }

                if (!rec?.note.isNullOrBlank() || !rec?.by.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = rec?.note.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = semantic.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!rec?.by.isNullOrBlank()) {
                            Text(
                                text = "${copy.markedBy}: ${rec!!.by}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CobaltPrimary
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.canManage && state.activeCompany.staff.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = { viewModel.sendDailyAttendanceReportToWebhook(state.selectedDate) },
            enabled = !state.isWebhookBusy,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("attendance_send_report_webhook_btn")
        ) {
            if (state.isWebhookBusy) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Sending report...", color = Color.White, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.Send, contentDescription = "Send report to webhook", tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("-> webhook", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        if (state.activeCompany.discordWebhook.reportWebhookUrl.isBlank()) {
            Text(
                text = "Configure Report Webhook URL in Settings → Discord Webhook",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.mutedText,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun MiniActionChip(
    label: String,
    icon: ImageVector? = null,
    tint: Color = LocalSemanticColors.current.mutedText,
    onClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = semantic.inputBg,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
fun StaffListScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            placeholder = { Text("Search staff...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = semantic.cardBg,
                unfocusedContainerColor = semantic.cardBg
            ),
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = { viewModel.showAddStaffDialog(true) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
            modifier = Modifier.height(54.dp).testTag("add_staff_button")
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add", fontWeight = FontWeight.Bold)
        }
    }

    val filtered = state.activeCompany.staff.filter {
        it.name.contains(state.searchQuery, ignoreCase = true) ||
            it.role.contains(state.searchQuery, ignoreCase = true)
    }

    var pendingDelete by remember { mutableStateOf<com.example.data.StaffMember?>(null) }

    if (filtered.isEmpty()) {
        SurfaceCard {
            Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                Text("No staff found. Tap + Add to register your team.", color = semantic.mutedText, style = MaterialTheme.typography.bodySmall)
            }
        }
    } else {
        filtered.forEach { staff ->
            val hrs = calculateDutyHours(staff.shiftStart, staff.shiftEnd)
            val tpl = state.activeCompany.templates.find { it.id == staff.templateId }
            SurfaceCard(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { viewModel.openStaffProfile(staff.id) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            val staffRoleColor = Color(parseRoleColorHex(roleColorHexFor(state.activeCompany, staff.role)))
                            Text(staff.name, style = MaterialTheme.typography.titleSmall)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = staffRoleColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        staff.role,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = staffRoleColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    "${formatInr(staff.salary)} • ${staff.shiftStart}–${staff.shiftEnd} (${hrs}h)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.mutedText
                                )
                            }
                            if (staff.phone.isNotBlank()) {
                                Text(
                                    "+91 ${staff.phone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = JetBrainsMono,
                                    color = semantic.mutedText
                                )
                            }
                            if (tpl != null) {
                                Text(tpl.name, style = MaterialTheme.typography.labelSmall, color = IndigoAccent)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (staff.geoEnabled) CobaltPrimary else semantic.inputBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.toggleStaffGeo(staff.id) }
                        ) {
                            Text(
                                text = if (staff.geoEnabled) "Geo ON" else "Geo OFF",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (staff.geoEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (state.canManage) {
                        HorizontalDivider(color = semantic.cardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { viewModel.startEditStaff(staff) },
                                modifier = Modifier.testTag("edit_staff_btn_${staff.id}")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit", color = CobaltPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(
                                onClick = { pendingDelete = staff },
                                modifier = Modifier.testTag("delete_staff_btn_${staff.id}")
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null, tint = RoseAbsent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = RoseAbsent, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This will remove ${target.name} and their attendance records from Firestore.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        viewModel.deleteStaff(target)
                    }
                ) { Text("Delete", color = RoseAbsent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffProfileScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val staff = state.profileStaff
    if (staff == null) {
        SurfaceCard {
            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No staff profile available.")
            }
        }
        return
    }
    val semantic = LocalSemanticColors.current
    val stats = remember(staff, state.activeCompany.attendance, state.selectedDate, state.profileSortAsc, state.isStaffRole) {
        state.computeProfileStats(staff)
    }

    if (state.isStaffRole && state.persisted.isOwnerAdmin) {
        var menuOpen by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = menuOpen,
            onExpandedChange = { menuOpen = !menuOpen }
        ) {
            OutlinedTextField(
                value = staff.name,
                onValueChange = {},
                readOnly = true,
                label = { Text("Staff") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                state.activeCompany.staff.forEach { st ->
                    DropdownMenuItem(
                        text = { Text(st.name) },
                        onClick = { viewModel.selectSelfStaff(st.id); menuOpen = false }
                    )
                }
            }
        }
    }

    SurfaceCard {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(staff.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${staff.role} • ${staff.shiftStart}–${staff.shiftEnd} (${stats.shiftHours}h)",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (state.canManage && staff.geoEnabled) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CobaltPrimary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "Geo ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = CobaltPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                if (state.canManage) {
                    IconButton(
                        onClick = { viewModel.startEditStaff(staff) },
                        modifier = Modifier.testTag("profile_edit_staff_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit staff", tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    // Staff Total Summary Card (always visible at top above tabs & daily hazri list)
    SurfaceCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Total Summary", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "Net: ${formatInr(stats.netPayable)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = JetBrainsMono,
                    color = EmeraldPresent
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LightStatChip(value = stats.present.toString(), label = "P", color = EmeraldPresent, modifier = Modifier.weight(1f))
                LightStatChip(value = stats.absent.toString(), label = "A", color = RoseAbsent, modifier = Modifier.weight(1f))
                LightStatChip(value = stats.oneHalf.toString(), label = "1½", color = TealWork, modifier = Modifier.weight(1f))
                LightStatChip(value = stats.doubleShift.toString(), label = "D", color = IndigoAccent, modifier = Modifier.weight(1f))
                LightStatChip(value = stats.halfDay.toString(), label = "H", color = AmberHalf, modifier = Modifier.weight(1f))
                val otTxt = if (stats.otHours % 1.0 == 0.0) "${stats.otHours.toInt()}h" else "${stats.otHours}h"
                LightStatChip(value = otTxt, label = "OT", color = CobaltPrimary, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Earned: ${formatInr(stats.earned)}", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                Text("Fine: ${formatInr(stats.fine)}", style = MaterialTheme.typography.labelSmall, color = RoseAbsent)
                Text("Adv: ${formatInr(stats.totalAdvance)}", style = MaterialTheme.typography.labelSmall, color = AmberHalf)
            }
        }
    }

    // 3-Tab Switcher
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = semantic.cardBg,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(4.dp)) {
            listOf(
                "attendance" to copy.attendance,
                "salary" to copy.salarySlip,
                "loan" to "${copy.advance} / ${copy.loan}"
            ).forEach { (id, label) ->
                val selected = state.profileTab == id
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) CobaltPrimary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.setProfileTab(id) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else semantic.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    when (state.profileTab) {
        "attendance" -> {
            var isCalendarView by remember(staff.id) { mutableStateOf(false) }
            val monthSeed = remember(state.selectedDate) {
                val p = state.selectedDate.split("-")
                val yr = p.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
                val mo = ((p.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)) - 1).coerceIn(0, 11)
                yr to mo
            }
            var calYear by remember(monthSeed) { mutableStateOf(monthSeed.first) }
            var calMonth by remember(monthSeed) { mutableStateOf(monthSeed.second) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isCalendarView) "Calendar View" else "History",
                    style = MaterialTheme.typography.labelLarge,
                    color = semantic.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Eye icon View Type toggle (visible to BOTH Managers & normal Staff!)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCalendarView) CobaltPrimary.copy(alpha = 0.14f) else semantic.cardBg,
                        border = BorderStroke(1.dp, if (isCalendarView) CobaltPrimary else semantic.cardBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isCalendarView = !isCalendarView }
                            .testTag("profile_view_type_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCalendarView) Icons.AutoMirrored.Filled.List else Icons.Filled.Visibility,
                                contentDescription = if (isCalendarView) "Switch to List view" else "Switch to Calendar view",
                                tint = if (isCalendarView) CobaltPrimary else semantic.mutedText,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isCalendarView) "List" else "Calendar",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCalendarView) CobaltPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (!isCalendarView) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = semantic.cardBg,
                            border = BorderStroke(1.dp, semantic.cardBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.toggleProfileSort() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text(if (state.profileSortAsc) "Old → New" else "New → Old", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            if (isCalendarView) {
                AttendanceCalendarGrid(
                    year = calYear,
                    monthZeroBased = calMonth,
                    attendanceMap = state.activeCompany.attendance,
                    staffId = staff.id,
                    canManage = state.canManage,
                    onPrevMonth = {
                        if (calMonth == 0) { calMonth = 11; calYear-- } else calMonth--
                    },
                    onNextMonth = {
                        if (calMonth == 11) { calMonth = 0; calYear++ } else calMonth++
                    },
                    onDayTap = { dateIso ->
                        if (state.canManage) {
                            viewModel.openAttDetail(staff, dateIso)
                        } else {
                            val r = state.activeCompany.attendance[dateIso]?.get(staff.id)
                            val txt = if (r == null || r.status.isBlank()) "No record"
                            else "${r.status} • In: ${r.entryTime.ifBlank { "—" }} • Out: ${r.exitTime.ifBlank { "—" }}"
                            viewModel.showToast("${formatDateDisplay(dateIso)}: $txt")
                        }
                    }
                )
            } else {
                stats.history.forEach { row ->
                    val rec = row.record
                    SurfaceCard {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(formatDateDisplay(row.date), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "In: ${rec.entryTime.ifBlank { "—" }} • Out: ${rec.exitTime.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        color = semantic.mutedText
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    listOf("P", "H", "1.5", "D", "A").forEach { code ->
                                        StatusCodePill(
                                            code = code,
                                            selected = rec.status == code || (code == "1.5" && rec.status == "1½"),
                                            enabled = state.canManage,
                                            onClick = { viewModel.markAttendanceStatus(staff, code, row.date) }
                                        )
                                    }
                                }
                            }

                            if (state.canManage) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = semantic.cardBorder)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    MiniActionChip("+ OT") { viewModel.openAttDetail(staff, row.date) }
                                    MiniActionChip("+ Fine") { viewModel.openAttDetail(staff, row.date) }
                                    MiniActionChip(icon = Icons.Filled.Edit, label = "Note") { viewModel.openAttDetail(staff, row.date) }
                                }
                            }

                            if (rec.note.isNotBlank() || (state.canManage && rec.by.isNotBlank())) {
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(rec.note, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = semantic.mutedText, modifier = Modifier.weight(1f))
                                    if (state.canManage && rec.by.isNotBlank()) {
                                        Text("${copy.markedBy}: ${rec.by}", style = MaterialTheme.typography.labelSmall, color = CobaltPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        "salary" -> {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SalaryLine("Earned (${stats.present}P / ${stats.oneHalf}×1½ / ${stats.doubleShift}D / ${stats.halfDay}H)", formatInr(stats.earned), EmeraldPresent)
                    SalaryLine("OT Pay (${stats.otHours}h)", "+${formatInr(stats.otPay)}", CobaltPrimary)
                    SalaryLine("Fine", "-${formatInr(stats.fine)}", RoseAbsent)
                    SalaryLine(copy.advance, "-${formatInr(stats.totalAdvance)}", AmberHalf)
                    HorizontalDivider(color = semantic.cardBorder)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(copy.netPayable, style = MaterialTheme.typography.titleMedium)
                        Text(formatInr(stats.netPayable), style = MaterialTheme.typography.titleMedium, fontFamily = JetBrainsMono, color = EmeraldPresent)
                    }
                }
            }
        }

        "loan" -> {
            SurfaceCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(copy.advance, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                        Text(formatInr(stats.totalAdvance), style = MaterialTheme.typography.headlineSmall, fontFamily = JetBrainsMono, color = AmberHalf)
                    }
                    if (state.canManage) {
                        Button(
                            onClick = { viewModel.showAddAdvanceDialog(true) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            modifier = Modifier.height(48.dp)
                        ) { Text("+ ${copy.advance}", color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            staff.advances.forEach { adv ->
                SurfaceCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(formatInr(adv.amount), style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMono)
                            Text(formatDateDisplay(adv.date), style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                        }
                        Text(
                            buildString {
                                append(adv.note)
                                if (state.canManage && adv.addedBy.isNotBlank()) append(" • ${adv.addedBy}")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.mutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LightStatChip(
    value: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = color, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, fontFamily = JetBrainsMono)
            Text(label, color = LocalSemanticColors.current.mutedText, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SalaryLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = LocalSemanticColors.current.mutedText)
        Text(value, style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMono, color = valueColor)
    }
}

@Composable
private fun AttendanceCalendarGrid(
    year: Int,
    monthZeroBased: Int,
    attendanceMap: Map<String, Map<String, com.example.data.AttendanceRecord>>,
    staffId: String,
    canManage: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayTap: (String) -> Unit
) {
    val semantic = LocalSemanticColors.current
    val cal = remember(year, monthZeroBased) {
        Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val monthLabel = remember(year, monthZeroBased) {
        SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).format(cal.time)
    }
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sun ... 6 = Sat
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalSlots = firstDayOfWeek + daysInMonth
    val weeks = (totalSlots + 6) / 7
    val weekdayHeaders = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    SurfaceCard {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevMonth, modifier = Modifier.testTag("calendar_prev_month_btn")) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month", tint = CobaltPrimary)
                }
                Text(monthLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onNextMonth, modifier = Modifier.testTag("calendar_next_month_btn")) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next month", tint = CobaltPrimary)
                }
            }

            // Weekday Header Row (Sun - Sat)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                weekdayHeaders.forEachIndexed { idx, day ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (idx == 0) RoseAbsent else semantic.mutedText
                        )
                    }
                }
            }

            // Month Grid
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (w in 0 until weeks) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (d in 0 until 7) {
                            val cellIndex = w * 7 + d
                            val dayNum = cellIndex - firstDayOfWeek + 1
                            if (dayNum in 1..daysInMonth) {
                                val dateIso = "%04d-%02d-%02d".format(Locale.ENGLISH, year, monthZeroBased + 1, dayNum)
                                val rec = attendanceMap[dateIso]?.get(staffId)
                                val rawStatus = rec?.status?.uppercase()?.trim().orEmpty()
                                val displayCode = when {
                                    rawStatus == "1.5" || rawStatus == "1½" -> "1½"
                                    rawStatus.isNotBlank() -> rawStatus.take(1)
                                    (rec?.fine ?: 0.0) > 0.0 -> "F"
                                    else -> ""
                                }
                                val cellColor = when (displayCode) {
                                    "P" -> EmeraldPresent
                                    "A" -> RoseAbsent
                                    "1½" -> TealWork
                                    "D" -> IndigoAccent
                                    "H" -> AmberHalf
                                    "F" -> Color(0xFF0EA5E9)
                                    "L" -> Color(0xFFEC4899)
                                    else -> Color.Transparent
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (displayCode.isNotBlank()) cellColor.copy(alpha = 0.16f) else semantic.inputBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (displayCode.isNotBlank()) cellColor.copy(alpha = 0.55f) else semantic.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onDayTap(dateIso) }
                                        .testTag("calendar_day_$dateIso")
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                                        // Tiny date number in TOP-RIGHT corner
                                        Text(
                                            text = dayNum.toString(),
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontFamily = JetBrainsMono,
                                            fontWeight = FontWeight.Medium,
                                            color = semantic.mutedText,
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        )
                                        // Status letter centered
                                        if (displayCode.isNotBlank()) {
                                            Text(
                                                text = displayCode,
                                                fontSize = if (displayCode == "1½") 12.sp else 15.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = JetBrainsMono,
                                                color = cellColor,
                                                modifier = Modifier.align(Alignment.Center).padding(top = 4.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f).height(48.dp))
                            }
                        }
                    }
                }
            }

            // Legend Row (P / A / 1½ / D / H / F / L)
            HorizontalDivider(color = semantic.cardBorder, modifier = Modifier.padding(top = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf(
                    "P" to EmeraldPresent,
                    "A" to RoseAbsent,
                    "1½" to TealWork,
                    "D" to IndigoAccent,
                    "H" to AmberHalf,
                    "F" to Color(0xFF0EA5E9),
                    "L" to Color(0xFFEC4899)
                ).forEach { (code, col) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(col))
                        Text(code, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = semantic.mutedText)
                    }
                }
            }
            if (canManage) {
                Text(
                    "Tap any date to view or edit attendance, OT, fine & note",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.mutedText
                )
            }
        }
    }
}

