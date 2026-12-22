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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryStatChip(value = summary.present.toString(), label = "P", modifier = Modifier.weight(1f))
                SummaryStatChip(value = summary.absent.toString(), label = "A", modifier = Modifier.weight(1f))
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
            HomeTileData(AppScreen.SELF, copy.myAttendance, "P/H/D/A, In/Out & Advance", Icons.Filled.CalendarMonth, EmeraldPresent),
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
    val markedCount = daySummary.present + daySummary.absent + daySummary.doubleShift + daySummary.halfDay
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LightStatChip(value = daySummary.present.toString(), label = "P", color = EmeraldPresent, modifier = Modifier.weight(1f))
                LightStatChip(value = daySummary.absent.toString(), label = "A", color = RoseAbsent, modifier = Modifier.weight(1f))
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("P", "H", "D", "A").forEach { code ->
                        StatusCodePill(
                            code = code,
                            selected = rec?.status == code,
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
                            Text(staff.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${staff.role} • ${formatInr(staff.salary)} • ${staff.shiftStart}–${staff.shiftEnd} (${hrs}h)",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.mutedText
                            )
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LightStatChip(value = stats.present.toString(), label = "P", color = EmeraldPresent, modifier = Modifier.weight(1f))
                LightStatChip(value = stats.absent.toString(), label = "A", color = RoseAbsent, modifier = Modifier.weight(1f))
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("History", style = MaterialTheme.typography.labelLarge, color = semantic.mutedText)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf("P", "H", "D", "A").forEach { code ->
                                    StatusCodePill(
                                        code = code,
                                        selected = rec.status == code,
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

        "salary" -> {
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SalaryLine("Earned (${stats.present}P / ${stats.doubleShift}D / ${stats.halfDay}H)", formatInr(stats.earned), EmeraldPresent)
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
