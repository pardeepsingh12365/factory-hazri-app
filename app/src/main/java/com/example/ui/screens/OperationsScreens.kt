package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import com.example.BuildConfig
import com.example.data.AdminUser
import com.example.data.AppScreen
import com.example.data.AttendanceTemplate
import com.example.data.Company
import com.example.data.DiscordWebhookConfig
import com.example.data.FIREBASE_AUTH_DOMAIN
import com.example.data.FIREBASE_PROJECT_ID
import com.example.data.ROLE_COLOR_PALETTE
import com.example.data.RoleConfig
import com.example.data.ShiftPreset
import com.example.data.StaffLocation
import com.example.data.StaffMember
import com.example.data.ThemeMode
import com.example.data.calculateDutyHours
import com.example.data.defaultRoleConfigs
import com.example.data.formatInr
import com.example.data.getTodayIso
import com.example.data.maskMobileForUi
import com.example.data.parseRoleColorHex
import com.example.data.roleBaseLevelFor
import com.example.data.roleColorHexFor
import com.example.ui.FactoryHazriUiState
import com.example.ui.FactoryHazriViewModel
import com.example.util.readCurrentGpsLocation
import com.example.ui.components.SurfaceCard
import com.example.ui.localization.APP_LANGUAGES
import com.example.ui.localization.AppCopy
import com.example.ui.theme.AmberHalf
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldPresent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PinkBroadcast
import com.example.ui.theme.PurpleAdmin
import com.example.ui.theme.RoseAbsent
import com.example.ui.theme.TealWork
import kotlinx.coroutines.delay

@Composable
fun LocationsScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val geo = state.activeCompany.geoFence
    var latText by remember(geo.lat) { mutableStateOf(geo.lat.toString()) }
    var lngText by remember(geo.lng) { mutableStateOf(geo.lng.toString()) }
    var radiusText by remember(geo.radiusMeters) { mutableStateOf(geo.radiusMeters.toString()) }

    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Navigation, contentDescription = null, tint = CobaltPrimary)
                    Text(copy.locations, style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (geo.insideSite) EmeraldPresent.copy(alpha = 0.16f) else semantic.inputBg
                ) {
                    Text(
                        text = if (geo.insideSite) copy.insideSite else copy.outsideSite,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (geo.insideSite) EmeraldPresent else semantic.mutedText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Visual Geo-Fence Radar Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (semantic.isDark) Color(0xFF0A1120) else Color(0xFFEFF4FC)),
                contentAlignment = Alignment.Center
            ) {
                val accentColor = if (geo.insideSite) EmeraldPresent else CobaltPrimary
                Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxR = minOf(size.width, size.height) * 0.42f
                    drawCircle(color = accentColor.copy(alpha = 0.12f), radius = maxR, center = center)
                    drawCircle(
                        color = accentColor.copy(alpha = 0.55f),
                        radius = maxR,
                        center = center,
                        style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
                    )
                    drawCircle(color = accentColor.copy(alpha = 0.2f), radius = maxR * 0.6f, center = center)
                    drawCircle(color = accentColor, radius = 9f, center = center)
                    // Worker marker
                    val workerOffset = if (geo.insideSite) {
                        Offset(center.x + maxR * 0.34f, center.y - maxR * 0.24f)
                    } else {
                        Offset(center.x + maxR * 1.25f, center.y - maxR * 0.25f)
                    }
                    drawCircle(color = Color.White, radius = 9f, center = workerOffset)
                    drawCircle(color = if (geo.insideSite) EmeraldPresent else AmberHalf, radius = 6f, center = workerOffset)
                }
                Text(
                    text = "${geo.radiusMeters}m",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMono,
                    color = accentColor,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                )
            }

            if (state.canManage) {
                val context = LocalContext.current
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it; viewModel.updateGeoFence(it.toDoubleOrNull(), null, null) },
                        label = { Text("Lat") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it; viewModel.updateGeoFence(null, it.toDoubleOrNull(), null) },
                        label = { Text("Lng") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = radiusText,
                        onValueChange = { radiusText = it; viewModel.updateGeoFence(null, null, it.toIntOrNull()) },
                        label = { Text("Radius") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.85f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        viewModel.applyGpsToActiveCompany(context) { lat, lng ->
                            latText = lat.toString()
                            lngText = lng.toString()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("geo_use_gps_btn")
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Set Site Location Using Live GPS", color = CobaltPrimary, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { viewModel.checkLiveGeoFence(context, silent = false) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("geo_check_live_btn")
                ) {
                    Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Check Live GPS Distance Now", color = Color.White, fontWeight = FontWeight.Bold)
                }
                if (state.lastGeoStatusText.isNotBlank()) {
                    Text(
                        text = state.lastGeoStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = if (state.isInsideGeoFence) EmeraldPresent else AmberHalf
                    )
                }
            }

            // Simulate buttons visible ONLY for Developer role
            if (state.isDevRole) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.simulateGeoEnter() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("geo_simulate_enter")
                    ) { Text(copy.simulateEnter, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                    Button(
                        onClick = { viewModel.simulateGeoExit() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberHalf),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("geo_simulate_exit")
                    ) { Text(copy.simulateExit, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                }
            }
        }
    }

    val canViewFieldLocations = state.isDevRole || state.isOwnerAdmin ||
        state.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
    var selectedLocationStaff by remember { mutableStateOf<StaffMember?>(null) }

    if (canViewFieldLocations && state.visibleStaffList.isNotEmpty()) {
        Text(
            "Tap any staff member below to view their current GPS location (Admin / Developer only).",
            style = MaterialTheme.typography.labelSmall,
            color = semantic.mutedText
        )
    }

    state.visibleStaffList.forEach { st ->
        val rec = state.dayRecords[st.id]
        val staffLoc = if (canViewFieldLocations) state.activeCompany.staffLocations[st.id] else null
        val staffRoleColor = Color(parseRoleColorHex(roleColorHexFor(state.activeCompany, st.role)))
        SurfaceCard(
            modifier = if (canViewFieldLocations) {
                Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { selectedLocationStaff = st }
                    .testTag("geo_staff_row_${st.id}")
            } else Modifier
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(st.name, style = MaterialTheme.typography.titleSmall)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = staffRoleColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                st.role,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = staffRoleColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        "In: ${rec?.entryTime?.ifBlank { "—" } ?: "—"} • Out: ${rec?.exitTime?.ifBlank { "—" } ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = semantic.mutedText
                    )
                    if (canViewFieldLocations) {
                        val locHint = if (staffLoc != null && staffLoc.updatedAtMs > 0L) {
                            val ago = formatRelativeAgoAndroid(staffLoc.updatedAtMs)
                            val distPart = if (staffLoc.distanceMeters >= 0) " • ${staffLoc.distanceMeters}m" else ""
                            "${if (staffLoc.insideSite) "Inside" else "Outside"}$distPart • $ago"
                        } else {
                            "No location recorded yet — Tap to view"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = if (staffLoc != null && staffLoc.updatedAtMs > 0L) {
                                    if (staffLoc.insideSite) EmeraldPresent else AmberHalf
                                } else semantic.mutedText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                locHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (staffLoc != null && staffLoc.updatedAtMs > 0L) {
                                    if (staffLoc.insideSite) EmeraldPresent else AmberHalf
                                } else CobaltPrimary
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (st.geoEnabled) CobaltPrimary else semantic.inputBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = state.canManage) { viewModel.toggleStaffGeo(st.id) }
                ) {
                    Text(
                        if (st.geoEnabled) "Geo ON" else "Geo OFF",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (st.geoEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (canViewFieldLocations) {
        selectedLocationStaff?.let { st ->
            val liveLoc = state.activeCompany.staffLocations[st.id]
            val ctx = LocalContext.current
            val hasCoords = liveLoc != null && (liveLoc.lat != 0.0 || liveLoc.lng != 0.0) && liveLoc.updatedAtMs > 0L
            val roleColor = Color(parseRoleColorHex(roleColorHexFor(state.activeCompany, st.role)))
            val pendingFresh = liveLoc != null && liveLoc.requestedAtMs > liveLoc.updatedAtMs
            Dialog(onDismissRequest = { selectedLocationStaff = null }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = semantic.cardBg,
                    border = BorderStroke(1.dp, semantic.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(st.name, style = MaterialTheme.typography.titleMedium)
                                Text(st.role, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = roleColor)
                            }
                            IconButton(onClick = { selectedLocationStaff = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close")
                            }
                        }
                        if (hasCoords && liveLoc != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (liveLoc.insideSite) EmeraldPresent.copy(alpha = 0.12f) else AmberHalf.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, (if (liveLoc.insideSite) EmeraldPresent else AmberHalf).copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        if (liveLoc.insideSite) "Inside Plant Geo-Fence" else "Outside Plant (Field)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (liveLoc.insideSite) EmeraldPresent else AmberHalf
                                    )
                                    Text(
                                        "Coords: ${liveLoc.lat}, ${liveLoc.lng}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = JetBrainsMono
                                    )
                                    if (liveLoc.distanceMeters >= 0) {
                                        Text(
                                            "Distance from plant: ${liveLoc.distanceMeters}m${if (liveLoc.accuracyMeters > 0) " (Accuracy ±${liveLoc.accuracyMeters}m)" else ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantic.mutedText
                                        )
                                    }
                                    Text(
                                        "Updated: ${formatRelativeAgoAndroid(liveLoc.updatedAtMs)}${if (liveLoc.updatedTime.isNotBlank()) " (${liveLoc.updatedTime})" else ""}${if (liveLoc.source.isNotBlank()) " • ${liveLoc.source}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.mutedText
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val mapsUrl = "https://www.google.com/maps?q=${liveLoc.lat},${liveLoc.lng}"
                                    runCatching {
                                        ctx.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("geo_open_maps_btn")
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Open in Google Maps", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = semantic.inputBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No GPS fix has been uploaded by ${st.name} yet. Tap Request Fresh Location below so their phone sends its latest coordinates on next sync or geofence event.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.mutedText,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        if (pendingFresh) {
                            Text(
                                "Fresh location request sent — waiting for device update.",
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoAccent
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.requestStaffLocationRefresh(st.id) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, EmeraldPresent.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("geo_request_fresh_btn")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = EmeraldPresent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Request Fresh Location", fontWeight = FontWeight.Bold, color = EmeraldPresent)
                        }
                    }
                }
            }
        }
    }
}

private fun formatRelativeAgoAndroid(ms: Long): String {
    if (ms <= 0L) return "Unknown"
    val diffSec = ((System.currentTimeMillis() - ms).coerceAtLeast(0L)) / 1000L
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86_400 -> "${diffSec / 3600}h ago"
        else -> "${diffSec / 86_400}d ago"
    }
}

@Composable
fun AdminsScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val isAdminOrDev = state.isDevRole || state.isOwnerAdmin ||
        state.activeCompany.roleForUser.equals("Admin", ignoreCase = true)
    val allManagers = remember(state.activeCompany.admins, state.activeCompany.moderators) {
        (state.activeCompany.admins + state.activeCompany.moderators).distinctBy { it.id }
    }
    var editingAdmin by remember { mutableStateOf<AdminUser?>(null) }

    SurfaceCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Active Actor", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allManagers.forEach { ad ->
                    val active = state.persisted.activeActor == ad.name
                    val roleColor = Color(parseRoleColorHex(roleColorHexFor(state.activeCompany, ad.role)))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) roleColor else semantic.inputBg,
                        modifier = Modifier
                            .height(44.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { viewModel.setActiveActor(ad.name) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                "${ad.name} (${ad.role})",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else roleColor
                            )
                        }
                    }
                }
            }
        }
    }

    if (isAdminOrDev) {
        Button(
            onClick = { viewModel.showAddAdminDialog(true) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PurpleAdmin),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Add Admin / Moderator", fontWeight = FontWeight.Bold)
        }
    }

    allManagers.forEach { ad ->
        val isCreator = viewModel.isCreatorAdmin(ad)
        val isOwnerDev = viewModel.isOwnerAdminEntry(ad)
        val roleColor = Color(parseRoleColorHex(roleColorHexFor(state.activeCompany, ad.role)))
        SurfaceCard(
            modifier = if (isAdminOrDev) {
                Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { editingAdmin = ad }
                    .testTag("admin_card_${ad.id}")
            } else Modifier
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ad.name, style = MaterialTheme.typography.titleSmall, color = roleColor)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = roleColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                ad.role,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = roleColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isCreator) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = EmeraldPresent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    "Creator",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPresent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isOwnerDev) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = IndigoAccent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    "Developer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IndigoAccent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    val displayPhone = if (isOwnerDev || ad.phone.equals("Protected", ignoreCase = true) || ad.phone.isBlank()) {
                        "Protected (Verified)"
                    } else {
                        maskMobileForUi(ad.phone)
                    }
                    Text(displayPhone, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = semantic.mutedText)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isAdminOrDev) {
                        IconButton(onClick = { editingAdmin = ad }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit member", tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (isCreator || isOwnerDev) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Protected creator admin",
                            tint = EmeraldPresent,
                            modifier = Modifier.padding(10.dp).size(18.dp)
                        )
                    } else if (isAdminOrDev) {
                        IconButton(onClick = { viewModel.removeAdmin(ad) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove member", tint = RoseAbsent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (isAdminOrDev) {
        editingAdmin?.let { target ->
            val isOwnerEntry = viewModel.isOwnerAdminEntry(target)
            val isCreator = viewModel.isCreatorAdmin(target)
            val roleOptions = remember(state.activeCompany.customRoles) {
                val all = state.activeCompany.customRoles.ifEmpty { defaultRoleConfigs() }
                val mgr = all.filter {
                    it.baseLevel.equals("Admin", ignoreCase = true) ||
                        it.baseLevel.equals("Moderator", ignoreCase = true)
                }
                if (mgr.isNotEmpty()) mgr else all
            }
            var editName by remember(target.id) { mutableStateOf(target.name) }
            var editPhone by remember(target.id) {
                mutableStateOf(
                    if (isOwnerEntry || target.phone.equals("Protected", true)) ""
                    else target.phone.filter { it.isDigit() }.take(10)
                )
            }
            var editRole by remember(target.id) { mutableStateOf(target.role) }
            Dialog(onDismissRequest = { editingAdmin = null }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = semantic.cardBg,
                    border = BorderStroke(1.dp, semantic.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Edit Member", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { editingAdmin = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close")
                            }
                        }
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Name *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("edit_admin_name_input")
                        )
                        OutlinedTextField(
                            value = if (isOwnerEntry) "Protected" else editPhone,
                            onValueChange = { if (!isOwnerEntry) editPhone = it.filter { c -> c.isDigit() }.take(10) },
                            enabled = !isOwnerEntry,
                            label = { Text(if (isOwnerEntry) "Mobile (Protected)" else "10-Digit Mobile *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("edit_admin_phone_input")
                        )
                        Text("Role", style = MaterialTheme.typography.labelMedium, color = semantic.mutedText)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            roleOptions.forEach { rc ->
                                val selected = editRole.equals(rc.name, ignoreCase = true)
                                val rcColor = Color(parseRoleColorHex(rc.colorHex))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) rcColor else semantic.inputBg,
                                    border = BorderStroke(1.dp, if (selected) rcColor else semantic.cardBorder),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isCreator || roleBaseLevelFor(state.activeCompany, rc.name).equals("Admin", true)) {
                                            editRole = rc.name
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) Color.White else rcColor)
                                        )
                                        Text(
                                            rc.name,
                                            color = if (selected) Color.White else rcColor,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        if (isCreator) {
                            Text(
                                "Creator stays in Admin permission level.",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.mutedText
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { editingAdmin = null },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Cancel") }
                            Button(
                                onClick = {
                                    viewModel.updateAdmin(target, editName, editPhone, editRole) {
                                        editingAdmin = null
                                    }
                                },
                                enabled = editName.isNotBlank() && (isOwnerEntry || editPhone.length == 10),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("edit_admin_save_btn")
                            ) { Text("Save", fontWeight = FontWeight.Bold, color = Color.White) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AuditLogsScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val filters = listOf("ALL", "WEBHOOK_TEST", "GEO_ENTRY", "GEO_EXIT", "DEV OVERRIDE", "Marked", "Template")

    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        filters.forEach { f ->
            val selected = state.logFilter == f
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) CobaltPrimary else semantic.cardBg,
                border = BorderStroke(1.dp, if (selected) CobaltPrimary else semantic.cardBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { viewModel.setLogFilter(f) }
            ) {
                Text(
                    text = f,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }

    val filtered = state.activeCompany.logs.filter {
        state.logFilter == "ALL" ||
            it.action.contains(state.logFilter, ignoreCase = true) ||
            it.actor.contains(state.logFilter, ignoreCase = true)
    }

    filtered.forEach { l ->
        SurfaceCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${l.action} → ${l.target}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CobaltPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(l.time, style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMono, color = semantic.mutedText)
                }
                if (l.note.isNotBlank()) {
                    Text(l.note, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                }
                Text(
                    "${copy.markedBy}: ${l.actor} • ${l.date}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPresent
                )
            }
        }
    }
}

@Composable
fun DevConsoleScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    var pinInput by remember { mutableStateOf("") }

    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Terminal, contentDescription = null, tint = IndigoAccent)
                    Text(copy.devConsole, style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = semantic.inputBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = state.persisted.devUnlocked) { viewModel.lockDevConsole() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (state.persisted.devUnlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(if (state.persisted.devUnlocked) "Unlocked" else "Locked", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (!state.persisted.devUnlocked) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it },
                        placeholder = { Text("Enter Developer PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("dev_pin_input")
                    )
                    Button(
                        onClick = { if (viewModel.unlockDevWithPin(pinInput)) pinInput = "" },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                        modifier = Modifier.height(52.dp).testTag("dev_pin_unlock_btn")
                    ) { Text("Unlock", fontWeight = FontWeight.Bold) }
                }
            } else {
                OutlinedTextField(
                    value = state.devOverrideReason,
                    onValueChange = { viewModel.setDevOverrideReason(it) },
                    placeholder = { Text(copy.overrideReason) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.exportCompaniesJson() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(copy.exportJson, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { viewModel.restoreCompaniesJson() },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(copy.restoreJson, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (state.jsonBackupText.isNotEmpty()) {
                    OutlinedTextField(
                        value = state.jsonBackupText,
                        onValueChange = { viewModel.setJsonBackupText(it) },
                        minLines = 5,
                        maxLines = 8,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(color = semantic.cardBorder)
                Text(
                    "Cloud Sync ($FIREBASE_PROJECT_ID)",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    "$FIREBASE_AUTH_DOMAIN • Firestore free-tier sync (no Storage).",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.syncActiveCompanyToFirestore() },
                        enabled = !state.isSyncBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dev_sync_push_btn")
                    ) {
                        if (state.isSyncBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Push Sync", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { viewModel.pullActiveCompanyFromFirestore() },
                        enabled = !state.isSyncBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("dev_sync_pull_btn")
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pull Sync", style = MaterialTheme.typography.labelMedium)
                    }
                }

                HorizontalDivider(color = semantic.cardBorder)
                Text("Discord Webhook Test", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = state.persisted.discordWebhookUrl,
                    onValueChange = { viewModel.setDiscordWebhookUrl(it) },
                    placeholder = { Text("https://discord.com/api/webhooks/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("discord_webhook_url_input")
                )
                Button(
                    onClick = { viewModel.sendDiscordWebhookTest() },
                    enabled = !state.isWebhookBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("discord_webhook_test_btn")
                ) {
                    if (state.isWebhookBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send Test Alert", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(copy.allUsersDirs, style = MaterialTheme.typography.titleSmall)
            state.persisted.companies.forEach { c ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = semantic.inputBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.labelLarge)
                            Text("${c.staff.size} Staff • ${c.admins.size} Admins", style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                        }
                        Button(
                            onClick = { viewModel.selectCompany(c.id) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                            modifier = Modifier.minimumInteractiveComponentSize().height(40.dp)
                        ) { Text(copy.inspect, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current

    // 1. TOP App Update Card
    var showDevPublishUpdate by remember { mutableStateOf(false) }
    var showDevPublishPatch by remember { mutableStateOf(false) }
    LaunchedEffect(state.isDevRole) {
        if (!state.isDevRole) {
            showDevPublishUpdate = false
            showDevPublishPatch = false
        }
    }
    var pubCode by remember(state.appUpdateInfo) { mutableStateOf((state.appUpdateInfo?.versionCode ?: BuildConfig.VERSION_CODE + 1).toString()) }
    var pubName by remember(state.appUpdateInfo) { mutableStateOf(state.appUpdateInfo?.versionName ?: "1.0.12") }
    var pubUrl by remember(state.appUpdateInfo) { mutableStateOf(state.appUpdateInfo?.downloadUrl.orEmpty()) }
    var pubNotes by remember(state.appUpdateInfo) { mutableStateOf(state.appUpdateInfo?.releaseNotes.orEmpty()) }

    val curPatch = state.activeLivePatch
    var patchVer by remember(curPatch.patchVersion) { mutableStateOf((curPatch.patchVersion + 1).coerceAtLeast(1).toString()) }
    var patchName by remember(curPatch.patchName) { mutableStateOf(if (curPatch.patchName.isNotBlank()) curPatch.patchName else "Patch 1.0.11-p${curPatch.patchVersion + 1}") }
    var patchNotes by remember(curPatch.releaseNotes) { mutableStateOf(curPatch.releaseNotes) }
    var patchBannerEnabled by remember(curPatch.noticeBannerEnabled) { mutableStateOf(curPatch.noticeBannerEnabled) }
    var patchBannerText by remember(curPatch.noticeBanner) { mutableStateOf(curPatch.noticeBanner) }
    var patchMaintMode by remember(curPatch.maintenanceMode) { mutableStateOf(curPatch.maintenanceMode) }
    var patchMaintMsg by remember(curPatch.maintenanceMessage) { mutableStateOf(curPatch.maintenanceMessage) }
    var patchTagline by remember(curPatch.taglineOverride) { mutableStateOf(curPatch.taglineOverride) }
    var patchBuiltBy by remember(curPatch.builtByOverride) { mutableStateOf(curPatch.builtByOverride) }
    var patchForceRestart by remember(curPatch.forceRestart) { mutableStateOf(curPatch.forceRestart) }
    var patchCopyJson by remember(curPatch.copyOverridesJson) { mutableStateOf(curPatch.copyOverridesJson) }

    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = EmeraldPresent, modifier = Modifier.size(20.dp))
                    Column {
                        Text("App Update", style = MaterialTheme.typography.titleSmall)
                        Text("Current: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                        Text(
                            "Live Patch: v${curPatch.patchVersion}${if (curPatch.patchName.isNotBlank()) " • ${curPatch.patchName}" else " (Base)"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPresent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Button(
                    onClick = { viewModel.checkForAppUpdate() },
                    enabled = !state.isUpdateBusy && !state.isDownloadingUpdate,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier.height(48.dp).testTag("settings_check_update_btn")
                ) {
                    if (state.isUpdateBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Text("Check", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
            OutlinedButton(
                onClick = { viewModel.checkForLivePatch(silentIfLatest = false) },
                enabled = !state.isLivePatchBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_check_live_patch_btn")
            ) {
                if (state.isLivePatchBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CobaltPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Check Live Patch (No APK Install)", fontWeight = FontWeight.Bold, color = CobaltPrimary)
            }
            if (state.livePatchStatus.isNotBlank()) {
                Text(state.livePatchStatus, style = MaterialTheme.typography.bodySmall, color = EmeraldPresent)
            }
            if (state.updateStatus.isNotBlank()) {
                Text(state.updateStatus, style = MaterialTheme.typography.bodySmall, color = CobaltPrimary)
            }
            if (state.isDownloadingUpdate) {
                if (state.updateDownloadProgress >= 0f) {
                    LinearProgressIndicator(
                        progress = { state.updateDownloadProgress.coerceIn(0f, 1f) },
                        color = EmeraldPresent,
                        trackColor = EmeraldPresent.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).testTag("update_download_progress")
                    )
                } else {
                    LinearProgressIndicator(
                        color = EmeraldPresent,
                        trackColor = EmeraldPresent.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).testTag("update_download_progress")
                    )
                }
                OutlinedButton(
                    onClick = { viewModel.cancelUpdateDownload() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_cancel_btn")
                ) {
                    Text("Cancel Download", fontWeight = FontWeight.Bold, color = RoseAbsent)
                }
            }
            val latest = state.appUpdateInfo
            val downloadedFile = remember(state.downloadedUpdateApkPath) {
                state.downloadedUpdateApkPath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() }
            }
            if (!state.isDownloadingUpdate && downloadedFile != null) {
                Button(
                    onClick = { viewModel.installDownloadedApk(context, downloadedFile) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_install_btn")
                ) {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (latest != null) "Install v${latest.versionName} Now" else "Install Downloaded APK",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            if (!state.isDownloadingUpdate && latest != null && latest.downloadUrl.isNotBlank() && latest.versionCode > BuildConfig.VERSION_CODE) {
                if (latest.releaseNotes.isNotBlank()) {
                    Text(latest.releaseNotes, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                }
                Button(
                    onClick = { viewModel.downloadAndInstallUpdate(context, latest.downloadUrl, latest.versionName) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("update_download_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (downloadedFile != null) "Re-download v${latest.versionName}" else "Download & Install v${latest.versionName}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            if (state.isDevRole) {
                HorizontalDivider(color = semantic.cardBorder)
                TextButton(
                    onClick = { showDevPublishPatch = !showDevPublishPatch },
                    modifier = Modifier.testTag("dev_publish_patch_toggle")
                ) {
                    Text(if (showDevPublishPatch) "Hide Developer Live Patch Publisher" else "Developer: Publish Live Patch (No APK • Free)")
                }
                if (showDevPublishPatch) {
                    Text(
                        "Saves to Firestore doc: app_meta/live_patch (1 free read per app open on Spark plan). Users see a progress bar + Restart button automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.mutedText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = patchVer,
                            onValueChange = { patchVer = it.filter { c -> c.isDigit() } },
                            label = { Text("Patch #") },
                            singleLine = true,
                            modifier = Modifier.weight(0.55f)
                        )
                        OutlinedTextField(
                            value = patchName,
                            onValueChange = { patchName = it },
                            label = { Text("Patch Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = patchNotes,
                        onValueChange = { patchNotes = it },
                        label = { Text("What's New / Release Notes") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Notice Banner", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Switch(checked = patchBannerEnabled, onCheckedChange = { patchBannerEnabled = it })
                    }
                    if (patchBannerEnabled) {
                        OutlinedTextField(
                            value = patchBannerText,
                            onValueChange = { patchBannerText = it },
                            label = { Text("Banner Announcement Message") },
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Maintenance Mode (Blocks Non-Admins)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Switch(checked = patchMaintMode, onCheckedChange = { patchMaintMode = it })
                    }
                    if (patchMaintMode) {
                        OutlinedTextField(
                            value = patchMaintMsg,
                            onValueChange = { patchMaintMsg = it },
                            label = { Text("Maintenance Message") },
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = patchTagline,
                        onValueChange = { patchTagline = it },
                        label = { Text("Tagline Override (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = patchBuiltBy,
                        onValueChange = { patchBuiltBy = it },
                        label = { Text("Footer Credit Override (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = patchCopyJson,
                        onValueChange = { patchCopyJson = it },
                        label = { Text("Label Overrides JSON (Optional)") },
                        placeholder = { Text("{\"home\":\"Home\",\"settings\":\"Settings\"}") },
                        singleLine = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Ask User to Restart App", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Switch(checked = patchForceRestart, onCheckedChange = { patchForceRestart = it })
                    }
                    Button(
                        onClick = {
                            viewModel.publishLivePatch(
                                com.example.data.LivePatchConfig(
                                    patchVersion = patchVer.toIntOrNull() ?: (curPatch.patchVersion + 1),
                                    patchName = patchName,
                                    releaseNotes = patchNotes,
                                    noticeBanner = patchBannerText,
                                    noticeBannerEnabled = patchBannerEnabled,
                                    maintenanceMode = patchMaintMode,
                                    maintenanceMessage = patchMaintMsg,
                                    taglineOverride = patchTagline,
                                    builtByOverride = patchBuiltBy,
                                    copyOverridesJson = patchCopyJson,
                                    forceRestart = patchForceRestart
                                )
                            )
                        },
                        enabled = !state.isLivePatchBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dev_publish_patch_save_btn")
                    ) {
                        Text("Publish Live Patch to Firestore", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                TextButton(
                    onClick = { showDevPublishUpdate = !showDevPublishUpdate },
                    modifier = Modifier.testTag("dev_publish_update_toggle")
                ) {
                    Text(if (showDevPublishUpdate) "Hide Developer Update Publisher" else "Developer: Publish Latest APK Link")
                }
                if (showDevPublishUpdate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = pubCode, onValueChange = { pubCode = it.filter { c -> c.isDigit() } }, label = { Text("Code") }, singleLine = true, modifier = Modifier.weight(0.7f))
                        OutlinedTextField(value = pubName, onValueChange = { pubName = it }, label = { Text("Version") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = pubUrl, onValueChange = { pubUrl = it }, label = { Text("APK Download URL (GitHub Release https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(
                        "Tip: Upload FactoryHazri.apk to GitHub Releases & paste https://github.com/<user>/<repo>/releases/latest/download/FactoryHazri.apk",
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.mutedText
                    )
                    OutlinedTextField(value = pubNotes, onValueChange = { pubNotes = it }, label = { Text("Release Notes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = { viewModel.publishAppUpdate(pubCode.toIntOrNull() ?: (BuildConfig.VERSION_CODE + 1), pubName, pubUrl, pubNotes) },
                        enabled = !state.isUpdateBusy && pubUrl.startsWith("http"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("dev_publish_update_save_btn")
                    ) { Text("Save Update Info to Cloud", fontWeight = FontWeight.Bold, color = Color.White) }
                }
            }
        }
    }

    // 1B. Background Geo & Instant Broadcast Alerts Setup Card (for ALL users)
    var permTick by remember { mutableIntStateOf(0) }
    val bgPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permTick++ }
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { permTick++ }
    val bgLocGranted = remember(permTick) { com.example.util.hasBackgroundLocationPermission(context) }
    val fgLocGranted = remember(permTick) { com.example.util.hasLocationPermission(context) }
    val notifGranted = remember(permTick) { com.example.util.hasNotificationPermission(context) }
    val batteryUnrestricted = remember(permTick) { com.example.util.isIgnoringBatteryOptimizations(context) }

    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.MyLocation, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(20.dp))
                Column {
                    Text("Background Geo & Alerts", style = MaterialTheme.typography.titleSmall)
                    Text("Google Play Geofence (no persistent location icon, ultra-low battery)", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    val geoSummary = remember(permTick) { com.example.util.getLastGeoTriggerSummary(context) }
                    Text(geoSummary, style = MaterialTheme.typography.labelSmall, color = EmeraldPresent)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Location (All the time)", style = MaterialTheme.typography.bodySmall)
                if (bgLocGranted) {
                    Text("ON", color = EmeraldPresent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                } else {
                    TextButton(onClick = {
                        if (!fgLocGranted) {
                            bgPermLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.Q) {
                            bgPermLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                        } else {
                            // Android 11+ opens App Info so user can select "Allow all the time"
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                            permTick++
                        }
                    }) { Text("Allow", color = AmberHalf, fontWeight = FontWeight.Bold) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = MaterialTheme.typography.bodySmall)
                if (notifGranted) {
                    Text("ON", color = EmeraldPresent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                } else {
                    TextButton(onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }) { Text("Enable", color = AmberHalf, fontWeight = FontWeight.Bold) }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Battery Saver Bypass", style = MaterialTheme.typography.bodySmall)
                if (batteryUnrestricted) {
                    Text("Unrestricted", color = EmeraldPresent, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                } else {
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        permTick++
                    }) { Text("Allow", color = AmberHalf, fontWeight = FontWeight.Bold) }
                }
            }
            OutlinedButton(
                onClick = {
                    val geo = state.activeCompany.geoFence
                    com.example.util.registerGeoProximityAlert(context, geo.lat, geo.lng, geo.radiusMeters, force = true)
                    com.example.util.startBackgroundSyncService(context)
                    permTick++
                    viewModel.showToast("Google Play Geofence re-registered!")
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_restart_bg_service_btn")
            ) {
                Text("Re-Register Play Geofence & Alerts", fontWeight = FontWeight.Bold, color = CobaltPrimary)
            }
        }
    }

    // 2. Collapsible 12-Language Selector (starts minimized)
    var langExpanded by remember { mutableStateOf(false) }
    val activeLangLabel = remember(state.persisted.lang) {
        APP_LANGUAGES.find { it.id == state.persisted.lang }?.let { "${it.native} (${it.label})" } ?: state.persisted.lang
    }
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { langExpanded = !langExpanded }
                    .testTag("settings_lang_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Language, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    Column {
                        Text(copy.language, style = MaterialTheme.typography.titleSmall)
                        Text(activeLangLabel, style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    }
                }
                Icon(
                    if (langExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (langExpanded) "Collapse languages" else "Expand languages",
                    tint = semantic.mutedText
                )
            }
            if (langExpanded) {
                APP_LANGUAGES.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { item ->
                            val selected = state.persisted.lang == item.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CobaltPrimary else semantic.inputBg,
                                border = BorderStroke(1.dp, if (selected) CobaltPrimary else semantic.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.setLanguage(item.id) }
                                    .testTag("lang_option_${item.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.native, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
                                    Text(item.label, style = MaterialTheme.typography.labelSmall, color = if (selected) Color(0xFFDBEAFE) else semantic.mutedText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. Theme Mode Selector
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(copy.themeMode, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple(ThemeMode.DAY, copy.day, Icons.Filled.LightMode),
                    Triple(ThemeMode.NIGHT, copy.night, Icons.Filled.DarkMode),
                    Triple(ThemeMode.SYSTEM, copy.device, Icons.Filled.Monitor)
                ).forEach { (mode, label, icon) ->
                    val selected = state.persisted.themeMode == mode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) CobaltPrimary else semantic.inputBg,
                        border = BorderStroke(1.dp, if (selected) CobaltPrimary else semantic.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.setThemeMode(mode) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(icon, contentDescription = null, tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }

    // 4. Collapsible Named Attendance Templates CRUD (Hidden from normal staff!)
    if (state.canManage) {
    var templatesExpanded by remember { mutableStateOf(false) }
    var showTemplateForm by remember { mutableStateOf(false) }
    var editingTplId by remember { mutableStateOf<String?>(null) }
    var tplName by remember { mutableStateOf("") }
    var shiftStart by remember { mutableStateOf("09:00") }
    var shiftEnd by remember { mutableStateOf("18:00") }
    var autoPresent by remember { mutableStateOf(false) }
    var autoAbsent by remember { mutableStateOf(false) }
    var locationBased by remember { mutableStateOf(true) }
    var trackInOut by remember { mutableStateOf(true) }
    var allowPrev by remember { mutableStateOf(true) }

    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { templatesExpanded = !templatesExpanded }
                    .testTag("settings_templates_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Layers, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(18.dp))
                    Column {
                        Text(copy.attendanceTemplates, style = MaterialTheme.typography.titleSmall)
                        Text("${state.activeCompany.templates.size} templates • Tap to manage", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (templatesExpanded && state.canManage) {
                        IconButton(
                            onClick = {
                                editingTplId = null
                                tplName = ""
                                shiftStart = "09:00"
                                shiftEnd = "18:00"
                                autoPresent = false
                                autoAbsent = false
                                locationBased = true
                                trackInOut = true
                                allowPrev = true
                                showTemplateForm = true
                            },
                            modifier = Modifier.testTag("add_template_icon_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add new template", tint = IndigoAccent)
                        }
                    }
                    Icon(
                        if (templatesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (templatesExpanded) "Collapse templates" else "Expand templates",
                        tint = semantic.mutedText
                    )
                }
            }

            if (templatesExpanded) {
                if (showTemplateForm && state.canManage) {
                    HorizontalDivider(color = semantic.cardBorder)
                    OutlinedTextField(
                        value = tplName,
                        onValueChange = { tplName = it },
                        placeholder = { Text(copy.templateName) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = shiftStart, onValueChange = { shiftStart = it }, label = { Text("Start") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = shiftEnd, onValueChange = { shiftEnd = it }, label = { Text("End") }, singleLine = true, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f))
                    }
                    Text(
                        "${copy.dutyHours}: ${String.format("%.1f", calculateDutyHours(shiftStart, shiftEnd))} hrs",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        color = CobaltPrimary
                    )
                    TemplateFlagRow(copy.autoPresent, Icons.Filled.Check, autoPresent) { autoPresent = it }
                    TemplateFlagRow(copy.autoAbsent, Icons.Filled.Close, autoAbsent) { autoAbsent = it }
                    TemplateFlagRow(copy.locationBased, Icons.Filled.LocationOn, locationBased) { locationBased = it }
                    TemplateFlagRow(copy.trackInOut, Icons.Filled.Schedule, trackInOut) { trackInOut = it }
                    TemplateFlagRow(copy.allowPreviousDays, Icons.Filled.History, allowPrev) { allowPrev = it }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showTemplateForm = false; editingTplId = null },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (tplName.isNotBlank()) {
                                    viewModel.saveTemplate(
                                        editingTplId,
                                        AttendanceTemplate(
                                            id = editingTplId ?: "",
                                            name = tplName,
                                            autoPresent = autoPresent,
                                            autoAbsent = autoAbsent,
                                            selfieBased = false,
                                            locationBased = locationBased,
                                            trackInOut = trackInOut,
                                            allowPreviousDays = allowPrev,
                                            shiftStart = shiftStart,
                                            shiftEnd = shiftEnd
                                        )
                                    )
                                    editingTplId = null
                                    tplName = ""
                                    showTemplateForm = false
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(if (editingTplId != null) copy.updateTemplate else copy.saveTemplate, fontWeight = FontWeight.Bold) }
                    }
                    HorizontalDivider(color = semantic.cardBorder)
                }

                state.activeCompany.templates.forEach { tpl ->
                    val isSelected = state.activeCompany.activeTemplateId == tpl.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) CobaltPrimary.copy(alpha = 0.08f) else semantic.inputBg,
                        border = BorderStroke(1.dp, if (isSelected) CobaltPrimary else semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { viewModel.selectActiveTemplate(tpl.id) }
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tpl.name, style = MaterialTheme.typography.labelLarge)
                                    if (isSelected) Text("• ACTIVE", style = MaterialTheme.typography.labelSmall, color = CobaltPrimary)
                                }
                                Text(
                                    "${tpl.shiftStart}–${tpl.shiftEnd} (${calculateDutyHours(tpl.shiftStart, tpl.shiftEnd)}h)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = JetBrainsMono,
                                    color = semantic.mutedText
                                )
                            }
                            if (state.canManage) {
                                IconButton(onClick = {
                                    editingTplId = tpl.id
                                    tplName = tpl.name
                                    shiftStart = tpl.shiftStart
                                    shiftEnd = tpl.shiftEnd
                                    autoPresent = tpl.autoPresent
                                    autoAbsent = tpl.autoAbsent
                                    locationBased = tpl.locationBased
                                    trackInOut = tpl.trackInOut
                                    allowPrev = tpl.allowPreviousDays
                                    showTemplateForm = true
                                }) { Icon(Icons.Filled.Edit, contentDescription = "Edit template", tint = CobaltPrimary, modifier = Modifier.size(16.dp)) }
                                if (state.activeCompany.templates.size > 1) {
                                    IconButton(onClick = { viewModel.deleteTemplate(tpl) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete template", tint = RoseAbsent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 5. Collapsible Shifts & Operations CRUD (starts minimized + top-right Add icon)
    var shiftsExpanded by remember { mutableStateOf(false) }
    var showShiftForm by remember { mutableStateOf(false) }
    var editingShiftId by remember { mutableStateOf<String?>(null) }
    var sName by remember { mutableStateOf("") }
    var sStart by remember { mutableStateOf("09:00") }
    var sEnd by remember { mutableStateOf("18:00") }

    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { shiftsExpanded = !shiftsExpanded }
                    .testTag("settings_shifts_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = EmeraldPresent, modifier = Modifier.size(18.dp))
                    Column {
                        Text("Shifts & Operations", style = MaterialTheme.typography.titleSmall)
                        Text("${state.activeCompany.shiftPresets.size} shifts configured", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (shiftsExpanded && state.canManage) {
                        IconButton(
                            onClick = {
                                editingShiftId = null
                                sName = ""
                                sStart = "09:00"
                                sEnd = "18:00"
                                showShiftForm = true
                            },
                            modifier = Modifier.testTag("add_shift_icon_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add shift", tint = EmeraldPresent)
                        }
                    }
                    Icon(
                        if (shiftsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (shiftsExpanded) "Collapse shifts" else "Expand shifts",
                        tint = semantic.mutedText
                    )
                }
            }

            if (shiftsExpanded) {
                if (showShiftForm && state.canManage) {
                    HorizontalDivider(color = semantic.cardBorder)
                    OutlinedTextField(value = sName, onValueChange = { sName = it }, label = { Text("Shift Name (e.g. Morning)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = sStart, onValueChange = { sStart = it }, label = { Text("Start (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sEnd, onValueChange = { sEnd = it }, label = { Text("End (HH:mm)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showShiftForm = false; editingShiftId = null }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (sName.isNotBlank()) {
                                    viewModel.saveShiftPreset(editingShiftId, ShiftPreset(editingShiftId ?: "", sName, sStart, sEnd))
                                    showShiftForm = false
                                    editingShiftId = null
                                    sName = ""
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Save Shift", fontWeight = FontWeight.Bold, color = Color.White) }
                    }
                    HorizontalDivider(color = semantic.cardBorder)
                }

                state.activeCompany.shiftPresets.forEach { sh ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.inputBg,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sh.name, style = MaterialTheme.typography.labelLarge)
                                Text("${sh.startTime}–${sh.endTime} (${calculateDutyHours(sh.startTime, sh.endTime)}h)", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = semantic.mutedText)
                            }
                            if (state.canManage) {
                                IconButton(onClick = {
                                    editingShiftId = sh.id
                                    sName = sh.name
                                    sStart = sh.startTime
                                    sEnd = sh.endTime
                                    showShiftForm = true
                                }) { Icon(Icons.Filled.Edit, contentDescription = "Edit shift", tint = CobaltPrimary, modifier = Modifier.size(16.dp)) }
                                if (state.activeCompany.shiftPresets.size > 1) {
                                    IconButton(onClick = { viewModel.deleteShiftPreset(sh) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete shift", tint = RoseAbsent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    } // end if (state.canManage) for Templates & Shifts

    // 5B. Roles & Colors Configuration (Admin / Developer ONLY)
    val canManageRoles = !state.isStaffRole && (state.isDevRole || state.isOwnerAdmin || state.activeCompany.roleForUser.equals("Admin", ignoreCase = true))
    if (canManageRoles) {
        val rolesList = state.activeCompany.customRoles.ifEmpty { defaultRoleConfigs() }
        var rolesExpanded by remember { mutableStateOf(false) }
        var showRoleForm by remember { mutableStateOf(false) }
        var editingRoleId by remember { mutableStateOf<String?>(null) }
        var editingRoleIsSystem by remember { mutableStateOf(false) }
        var rName by remember { mutableStateOf("") }
        var rBase by remember { mutableStateOf("Staff") }
        var rColor by remember { mutableStateOf("#2563EB") }

        SurfaceCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { rolesExpanded = !rolesExpanded }
                        .testTag("settings_roles_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = PurpleAdmin, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Roles & Colors", style = MaterialTheme.typography.titleSmall)
                            Text("${rolesList.size} roles • Customize badges & name colors", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (rolesExpanded) {
                            IconButton(
                                onClick = {
                                    editingRoleId = null
                                    editingRoleIsSystem = false
                                    rName = ""
                                    rBase = "Staff"
                                    rColor = "#2563EB"
                                    showRoleForm = true
                                },
                                modifier = Modifier.testTag("add_role_icon_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Create new role", tint = PurpleAdmin)
                            }
                        }
                        Icon(
                            if (rolesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (rolesExpanded) "Collapse roles" else "Expand roles",
                            tint = semantic.mutedText
                        )
                    }
                }

                if (rolesExpanded) {
                    if (showRoleForm) {
                        HorizontalDivider(color = semantic.cardBorder)
                        OutlinedTextField(
                            value = rName,
                            onValueChange = { if (!editingRoleIsSystem) rName = it },
                            enabled = !editingRoleIsSystem,
                            label = { Text(if (editingRoleIsSystem) "Built-in Role Name" else "Role Name (e.g. Supervisor)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("role_name_input")
                        )
                        if (!editingRoleIsSystem) {
                            Text("Base Permission Level", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Admin", "Moderator", "Staff").forEach { lvl ->
                                    val selected = rBase == lvl
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) CobaltPrimary else semantic.inputBg,
                                        border = BorderStroke(1.dp, if (selected) CobaltPrimary else semantic.cardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { rBase = lvl }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                lvl,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text("Role Color", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                        ROLE_COLOR_PALETTE.chunked(6).forEach { rowColors ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                rowColors.forEach { (hex, colorLabel) ->
                                    val swatchColor = Color(parseRoleColorHex(hex))
                                    val selected = rColor.equals(hex, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(swatchColor)
                                            .clickable { rColor = hex },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "$colorLabel selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        val previewColor = Color(parseRoleColorHex(rColor))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = previewColor.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(previewColor))
                                Text(
                                    "Preview: ${rName.ifBlank { "Sample Member" }}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = previewColor
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showRoleForm = false; editingRoleId = null },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Cancel") }
                            Button(
                                onClick = {
                                    viewModel.saveRoleConfig(
                                        editingRoleId,
                                        RoleConfig(
                                            id = editingRoleId.orEmpty(),
                                            name = rName,
                                            colorHex = rColor,
                                            baseLevel = rBase,
                                            isSystem = editingRoleIsSystem
                                        )
                                    ) {
                                        showRoleForm = false
                                        editingRoleId = null
                                        rName = ""
                                    }
                                },
                                enabled = rName.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PurpleAdmin),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("save_role_btn")
                            ) { Text("Save Role", fontWeight = FontWeight.Bold, color = Color.White) }
                        }
                        HorizontalDivider(color = semantic.cardBorder)
                    }

                    rolesList.forEach { rc ->
                        val rcColor = Color(parseRoleColorHex(rc.colorHex))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = semantic.inputBg,
                            border = BorderStroke(1.dp, semantic.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(rcColor)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rc.name, style = MaterialTheme.typography.labelLarge, color = rcColor)
                                    Text(
                                        "Base: ${rc.baseLevel}${if (rc.isSystem) " • Built-in" else " • Custom"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.mutedText
                                    )
                                }
                                IconButton(onClick = {
                                    editingRoleId = rc.id
                                    editingRoleIsSystem = rc.isSystem
                                    rName = rc.name
                                    rBase = rc.baseLevel
                                    rColor = rc.colorHex
                                    showRoleForm = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit role", tint = CobaltPrimary, modifier = Modifier.size(16.dp))
                                }
                                if (!rc.isSystem) {
                                    IconButton(onClick = { viewModel.deleteRoleConfig(rc) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete role", tint = RoseAbsent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 6. Discord Webhook Navigation Row (Admins/Dev only — opens full customization page)
    if (!state.isStaffRole && (state.isDevRole || state.isOwnerAdmin || state.activeCompany.roleForUser.equals("Admin", ignoreCase = true))) {
        val dw = state.activeCompany.discordWebhook
        SurfaceCard(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable { viewModel.navigateTo(AppScreen.DISCORD_WEBHOOK) }
                .testTag("settings_discord_webhook_row")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Discord Webhook", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (dw.enabled && dw.webhookUrl.isNotBlank()) "Enabled • Tap to customize alerts" else "Off • Tap to configure alerts & toggles",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dw.enabled && dw.webhookUrl.isNotBlank()) EmeraldPresent else semantic.mutedText
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open Discord Webhook settings", tint = semantic.mutedText)
            }
        }
    }

    // Firebase Cloud Sync Card (for managers)
    if (state.canManage) {
        SurfaceCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Firebase Sync ($FIREBASE_PROJECT_ID)", style = MaterialTheme.typography.titleSmall)
                Text(
                    "$FIREBASE_AUTH_DOMAIN • Live Firestore server only (zero local fallback, no Storage).",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { viewModel.syncActiveCompanyToFirestore() },
                        enabled = !state.isSyncBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Push Sync", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { viewModel.pullActiveCompanyFromFirestore() },
                        enabled = !state.isSyncBusy,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pull Sync", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    // Companies List Manager (tap any company -> details, edit, 10s-timer delete)
    var selectedCompanyForManage by remember { mutableStateOf<Company?>(null) }
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Business, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                Text("Companies (${state.persisted.companies.size})", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                "Tap a company to view details, edit info, or delete it.",
                style = MaterialTheme.typography.bodySmall,
                color = semantic.mutedText
            )
            state.persisted.companies.forEach { comp ->
                val isActive = comp.id == state.activeCompany.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) CobaltPrimary.copy(alpha = 0.08f) else semantic.inputBg,
                    border = BorderStroke(1.dp, if (isActive) CobaltPrimary.copy(alpha = 0.65f) else semantic.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedCompanyForManage = comp }
                        .testTag("settings_company_row_${comp.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(comp.name, style = MaterialTheme.typography.labelLarge)
                                if (isActive) {
                                    Text("• ACTIVE", style = MaterialTheme.typography.labelSmall, color = CobaltPrimary)
                                }
                            }
                            Text(
                                "${comp.location} • ${comp.roleForUser} • ${comp.staff.size} staff",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.mutedText
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Manage company", tint = semantic.mutedText)
                    }
                }
            }
        }
    }

    selectedCompanyForManage?.let { comp ->
        val freshComp = state.persisted.companies.find { it.id == comp.id } ?: comp
        CompanyManageDialog(
            company = freshComp,
            isActive = freshComp.id == state.activeCompany.id,
            canEdit = state.canEditCompany(freshComp),
            canDelete = state.canDeleteCompany(freshComp),
            isBusy = state.isSyncBusy,
            onDismiss = { selectedCompanyForManage = null },
            onOpen = {
                selectedCompanyForManage = null
                viewModel.selectCompany(freshComp.id)
            },
            onSaveEdit = { newName, newLoc, newShifts, lat, lng, radius ->
                viewModel.updateCompanyDetails(freshComp.id, newName, newLoc, newShifts, lat, lng, radius) {
                    selectedCompanyForManage = null
                }
            },
            onConfirmDelete = {
                selectedCompanyForManage = null
                viewModel.deleteCompanyById(freshComp.id)
            }
        )
    }

    // Attribution & Direct Support Button
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(copy.builtBy, style = MaterialTheme.typography.titleSmall)
            Button(
                onClick = { viewModel.openSupportLink(context) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                modifier = Modifier.height(48.dp).testTag("settings_support_button")
            ) {
                Text("Support", fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun CompanyManageDialog(
    company: Company,
    isActive: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onSaveEdit: (String, String, String, Double?, Double?, Int?) -> Unit,
    onConfirmDelete: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    var editMode by remember(company.id) { mutableStateOf(false) }
    var nameInput by remember(company.id) { mutableStateOf(company.name) }
    var locInput by remember(company.id) { mutableStateOf(company.location) }
    var shiftsInput by remember(company.id) { mutableStateOf(company.shifts) }
    var latInput by remember(company.id) { mutableStateOf(company.geoFence.lat.toString()) }
    var lngInput by remember(company.id) { mutableStateOf(company.geoFence.lng.toString()) }
    var radiusInput by remember(company.id) { mutableStateOf(company.geoFence.radiusMeters.toString()) }
    var gpsMsg by remember { mutableStateOf("") }
    var showDeleteCountdown by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editMode) "Edit Company" else company.name,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                if (!editMode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = semantic.inputBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Location: ${company.location}", style = MaterialTheme.typography.bodyMedium)
                            Text("Shifts: ${company.shifts}", style = MaterialTheme.typography.bodyMedium)
                            Text("Your Role: ${company.roleForUser}", style = MaterialTheme.typography.bodyMedium, color = CobaltPrimary)
                            Text(
                                "Staff: ${company.staff.size} • Admins: ${company.admins.size} • Mods: ${company.moderators.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.mutedText
                            )
                        }
                    }

                    if (!isActive) {
                        Button(
                            onClick = onOpen,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Open Company", color = Color.White, fontWeight = FontWeight.Bold) }
                    }

                    if (canEdit || canDelete) {
                        HorizontalDivider(color = semantic.cardBorder)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (canEdit) {
                                OutlinedButton(
                                    onClick = { editMode = true },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.65f)),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("company_detail_edit_btn")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit", color = CobaltPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (canDelete) {
                                Button(
                                    onClick = { showDeleteCountdown = true },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RoseAbsent),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("company_detail_delete_btn")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Company Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = locInput,
                        onValueChange = { locInput = it },
                        label = { Text("Location") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shiftsInput,
                        onValueChange = { shiftsInput = it },
                        label = { Text("Shifts") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Site Geo-Fence Coordinates", style = MaterialTheme.typography.labelLarge, color = CobaltPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = latInput,
                            onValueChange = { latInput = it },
                            label = { Text("Lat") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lngInput,
                            onValueChange = { lngInput = it },
                            label = { Text("Lng") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = radiusInput,
                            onValueChange = { radiusInput = it.filter { c -> c.isDigit() } },
                            label = { Text("Radius(m)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            gpsMsg = "Fetching GPS..."
                            readCurrentGpsLocation(
                                context = context,
                                onResult = { lat, lng ->
                                    latInput = lat.toString()
                                    lngInput = lng.toString()
                                    gpsMsg = "GPS fetched: $lat, $lng"
                                },
                                onError = { gpsMsg = it }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, EmeraldPresent.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.MyLocation, contentDescription = null, tint = EmeraldPresent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Use Live GPS Location", color = EmeraldPresent, fontWeight = FontWeight.Bold)
                    }
                    if (gpsMsg.isNotBlank()) {
                        Text(gpsMsg, style = MaterialTheme.typography.labelSmall, color = CobaltPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editMode = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                onSaveEdit(
                                    nameInput,
                                    locInput,
                                    shiftsInput,
                                    latInput.toDoubleOrNull(),
                                    lngInput.toDoubleOrNull(),
                                    radiusInput.toIntOrNull()
                                )
                            },
                            enabled = !isBusy && nameInput.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("company_edit_save_btn")
                        ) { Text("Save", color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    if (showDeleteCountdown) {
        var secondsLeft by remember { mutableIntStateOf(10) }
        var confirmChecked by remember { mutableStateOf(false) }

        LaunchedEffect(showDeleteCountdown) {
            secondsLeft = 10
            confirmChecked = false
            while (secondsLeft > 0) {
                delay(1000)
                secondsLeft--
            }
        }

        AlertDialog(
            onDismissRequest = { showDeleteCountdown = false },
            title = { Text("Delete ${company.name}?", color = RoseAbsent, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "WARNING: This will permanently delete ${company.name}, all staff, attendance records, and logs from Firestore. This cannot be undone.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RoseAbsent.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (secondsLeft > 0) "Please wait ${secondsLeft}s before confirming..." else "Timer complete — you may confirm below.",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono,
                            color = if (secondsLeft > 0) RoseAbsent else EmeraldPresent,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = secondsLeft == 0) { confirmChecked = !confirmChecked }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(
                            checked = confirmChecked,
                            onCheckedChange = { if (secondsLeft == 0) confirmChecked = it },
                            enabled = secondsLeft == 0
                        )
                        Text(
                            text = "I understand this deletes all data permanently",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (secondsLeft == 0) MaterialTheme.colorScheme.onSurface else semantic.mutedText
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCountdown = false
                        onConfirmDelete()
                    },
                    enabled = secondsLeft == 0 && confirmChecked,
                    colors = ButtonDefaults.buttonColors(containerColor = RoseAbsent),
                    modifier = Modifier.testTag("confirm_delete_company_final_btn")
                ) {
                    Text(
                        if (secondsLeft > 0) "Delete (${secondsLeft}s)" else "Delete Permanently",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCountdown = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TemplateFlagRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = LocalSemanticColors.current.mutedText, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPresent)
        )
    }
}

@Composable
fun ReportsScreen(state: FactoryHazriUiState, copy: AppCopy, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val staffStatsList = remember(state.activeCompany.staff, state.activeCompany.attendance, state.selectedDate) {
        state.activeCompany.staff.map { st -> st to state.computeProfileStats(st) }
    }
    val totalP = staffStatsList.sumOf { it.second.present }
    val totalA = staffStatsList.sumOf { it.second.absent }
    val totalOneHalf = staffStatsList.sumOf { it.second.oneHalf }
    val totalD = staffStatsList.sumOf { it.second.doubleShift }
    val totalH = staffStatsList.sumOf { it.second.halfDay }
    val totalOt = staffStatsList.sumOf { it.second.otHours }
    val totalFine = staffStatsList.sumOf { it.second.fine }
    val totalAdv = staffStatsList.sumOf { it.second.totalAdvance }
    val totalNet = staffStatsList.sumOf { it.second.netPayable }

    // 1. Overall Clickable Summary Card
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Company Report Summary", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${staffStatsList.size} Staff",
                    style = MaterialTheme.typography.labelMedium,
                    color = CobaltPrimary,
                    fontFamily = JetBrainsMono
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                LightStatChip(value = totalP.toString(), label = "P", color = EmeraldPresent, modifier = Modifier.weight(1f))
                LightStatChip(value = totalA.toString(), label = "A", color = RoseAbsent, modifier = Modifier.weight(1f))
                LightStatChip(value = totalOneHalf.toString(), label = "1½", color = TealWork, modifier = Modifier.weight(1f))
                LightStatChip(value = totalD.toString(), label = "D", color = IndigoAccent, modifier = Modifier.weight(1f))
                LightStatChip(value = totalH.toString(), label = "H", color = AmberHalf, modifier = Modifier.weight(1f))
                val otTxt = if (totalOt % 1.0 == 0.0) "${totalOt.toInt()}h" else "${totalOt}h"
                LightStatChip(value = otTxt, label = "OT", color = CobaltPrimary, modifier = Modifier.weight(1f))
            }
            HorizontalDivider(color = semantic.cardBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Total Fine", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    Text(formatInr(totalFine), style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMono, color = RoseAbsent)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Advance", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    Text(formatInr(totalAdv), style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMono, color = AmberHalf)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Total Payable", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    Text(formatInr(totalNet), style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMono, color = EmeraldPresent)
                }
            }
        }
    }

    // 2. Clickable Staff-Wise Report List
    Text("Staff Breakdown (Tap for full report & daily hazri)", style = MaterialTheme.typography.labelLarge, color = semantic.mutedText)
    if (staffStatsList.isEmpty()) {
        SurfaceCard {
            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No staff records yet.", style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
            }
        }
    } else {
        staffStatsList.forEach { (st, stats) ->
            SurfaceCard(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { viewModel.openStaffProfile(st.id) }
                    .testTag("report_staff_row_${st.id}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.name, style = MaterialTheme.typography.titleSmall)
                            Text(st.role, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatInr(stats.netPayable), style = MaterialTheme.typography.titleSmall, fontFamily = JetBrainsMono, color = EmeraldPresent)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View staff report", tint = semantic.mutedText)
                        }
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
                }
            }
        }
    }

    // 3. Export / Raw File Previews
    Text("Export / File Preview", style = MaterialTheme.typography.labelLarge, color = semantic.mutedText)
    listOf(
        "csv" to "Monthly Attendance (CSV)",
        "salary" to "Salary Slip Summary (TXT)",
        "geo" to "Geo-Fence Log (CSV)"
    ).forEach { (type, title) ->
        val context = LocalContext.current
        SurfaceCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.openReportPreview(type) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("report_view_$type")
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View", color = CobaltPrimary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { viewModel.shareReport(context, type) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("report_export_$type")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ManageWorkScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    var activeTab by remember { mutableStateOf("today") }
    var titleInput by remember { mutableStateOf("") }
    var noteInput by remember { mutableStateOf("") }

    val showPendingTab = state.canManage
    val tasks = remember(state.activeCompany.workTasks, activeTab, showPendingTab) {
        if (showPendingTab && activeTab == "pending") {
            state.activeCompany.workTasks.filter { it.isPendingJob }
        } else {
            state.activeCompany.workTasks.filter { !it.isPendingJob }
        }
    }

    if (showPendingTab) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("today" to "Today's Work", "pending" to "Pending Jobs").forEach { (id, label) ->
                val selected = activeTab == id
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) CobaltPrimary else semantic.cardBg,
                    border = BorderStroke(1.dp, if (selected) CobaltPrimary else semantic.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { activeTab = id }
                        .testTag("work_tab_$id")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    } else {
        SurfaceCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Work", style = MaterialTheme.typography.titleMedium)
                Text("Tasks assigned by your Admin", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
            }
        }
    }

    if (state.canManage) {
        SurfaceCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (activeTab == "pending") "Add Pending Job (Admin/Mod Only)" else "Add Today's Work",
                    style = MaterialTheme.typography.titleSmall
                )
                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    placeholder = { Text(if (activeTab == "pending") "Pending job title..." else "Work to complete today...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    placeholder = { Text("Details / machine / notes (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (titleInput.isNotBlank()) {
                            viewModel.addWorkTask(titleInput, noteInput, isPendingJob = activeTab == "pending")
                            titleInput = ""
                            noteInput = ""
                        }
                    },
                    enabled = titleInput.isNotBlank() && !state.isSyncBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (activeTab == "pending") AmberHalf else CobaltPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (activeTab == "pending") "Save Pending Job" else "Save Today's Work", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }

    if (tasks.isEmpty()) {
        SurfaceCard {
            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (activeTab == "pending") "No pending jobs." else "No work items added for today.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
            }
        }
    } else {
        tasks.forEach { task ->
            SurfaceCard {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.canManage) {
                        Checkbox(
                            checked = task.done,
                            onCheckedChange = { viewModel.toggleWorkTaskDone(task.id) }
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (task.done) semantic.mutedText else MaterialTheme.colorScheme.onSurface
                        )
                        if (task.note.isNotBlank()) {
                            Text(task.note, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                        }
                        Text("${task.date} • By ${task.createdBy}", style = MaterialTheme.typography.labelSmall, color = CobaltPrimary)
                    }
                    if (state.canManage) {
                        IconButton(onClick = { viewModel.deleteWorkTask(task.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete work", tint = RoseAbsent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BroadcastScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    var msg by remember { mutableStateOf("") }
    if (state.canManage) {
        SurfaceCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { msg = it },
                    placeholder = { Text("Broadcast message to plant staff...") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        if (msg.isNotBlank()) {
                            viewModel.sendBroadcast(context, msg)
                            msg = ""
                        }
                    },
                    enabled = msg.isNotBlank() && !state.isSyncBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PinkBroadcast),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Send Broadcast", fontWeight = FontWeight.Bold, color = Color.White) }
            }
        }
    }

    val list = state.activeCompany.broadcasts
    Text(
        text = "Broadcast History (${list.size})",
        style = MaterialTheme.typography.labelLarge,
        color = semantic.mutedText,
        modifier = Modifier.padding(top = 4.dp)
    )
    if (list.isEmpty()) {
        SurfaceCard {
            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No broadcast messages yet.", style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
            }
        }
    } else {
        list.forEach { b ->
            SurfaceCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(b.text, style = MaterialTheme.typography.bodyMedium)
                    Text("By ${b.by} • ${b.time}", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                }
            }
        }
    }
}

@Composable
fun ApprovalsScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val isManager = state.canManage
    val myStaffId = state.currentSelfStaff?.id ?: state.persisted.authUid

    if (!isManager) {
        var reqType by remember { mutableStateOf("Advance") }
        var amountOrDays by remember { mutableStateOf("") }
        var reqDate by remember { mutableStateOf(getTodayIso()) }
        var note by remember { mutableStateOf("") }

        SurfaceCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Submit Request", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Advance", "Leave").forEach { t ->
                        val selected = reqType == t
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) CobaltPrimary else semantic.inputBg,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { reqType = t; amountOrDays = "" }
                                .testTag("approval_type_$t")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(t, fontWeight = FontWeight.Bold, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = amountOrDays,
                    onValueChange = { amountOrDays = it },
                    label = { Text(if (reqType == "Advance") "Advance Amount (₹) *" else "Leave Days / Reason *") },
                    singleLine = true,
                    keyboardOptions = if (reqType == "Advance") KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reqDate,
                    onValueChange = { reqDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.submitStaffApprovalRequest(reqType, amountOrDays, reqDate, note) {
                            amountOrDays = ""
                            note = ""
                        }
                    },
                    enabled = amountOrDays.isNotBlank() && !state.isSyncBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Send $reqType Request", fontWeight = FontWeight.Bold, color = Color.White) }
            }
        }
    }

    val list = if (isManager) {
        state.activeCompany.approvals
    } else {
        // Strict isolation: normal staff ONLY see their own requests
        state.activeCompany.approvals.filter {
            it.staffId == myStaffId || (state.persisted.authUid.isNotBlank() && it.staffId == state.persisted.authUid)
        }
    }

    if (list.isEmpty()) {
        SurfaceCard {
            Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                Text(
                    if (isManager) "No pending approvals." else "You haven't submitted any requests yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
            }
        }
    } else {
        list.forEach { ap ->
            SurfaceCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ap.staffName, style = MaterialTheme.typography.titleSmall)
                        Text(
                            ap.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (ap.status) {
                                "Approved" -> EmeraldPresent
                                "Rejected" -> RoseAbsent
                                else -> AmberHalf
                            }
                        )
                    }
                    Text("${ap.type}: ${ap.amount}", style = MaterialTheme.typography.bodyMedium, color = CobaltPrimary)
                    if (ap.date.isNotBlank()) {
                        Text("Date: ${ap.date}", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    }
                    if (ap.note.isNotBlank()) {
                        Text(ap.note, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                    }
                    if (isManager && ap.status == "Pending") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.decideApproval(ap.id, "Approved") },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Approve", fontWeight = FontWeight.Bold) }
                            Button(
                                onClick = { viewModel.decideApproval(ap.id, "Rejected") },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RoseAbsent),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text("Reject", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiscordWebhookScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val initial = state.activeCompany.discordWebhook

    // --- Section 1 (TOP): Daily Report Webhook ---
    var reportEnabled by remember(initial) { mutableStateOf(initial.reportEnabled) }
    var reportWebhookUrl by remember(initial) { mutableStateOf(initial.reportWebhookUrl) }
    var reportUseEmbed by remember(initial) { mutableStateOf(initial.reportUseEmbed) }
    var reportEmbedColorHex by remember(initial) { mutableStateOf(initial.reportEmbedColorHex.ifBlank { "#2563EB" }) }
    var reportTitle by remember(initial) { mutableStateOf(initial.reportTitle.ifBlank { "Daily Attendance Report" }) }
    var reportIncludeSummary by remember(initial) { mutableStateOf(initial.reportIncludeSummary) }
    var reportIncludeStaffList by remember(initial) { mutableStateOf(initial.reportIncludeStaffList) }
    var reportIncludeOtFine by remember(initial) { mutableStateOf(initial.reportIncludeOtFine) }
    var reportIncludeInOutTime by remember(initial) { mutableStateOf(initial.reportIncludeInOutTime) }
    var reportIncludeNotes by remember(initial) { mutableStateOf(initial.reportIncludeNotes) }
    var reportIncludeAbsentOnly by remember(initial) { mutableStateOf(initial.reportIncludeAbsentOnly) }
    var reportIncludeFooter by remember(initial) { mutableStateOf(initial.reportIncludeFooter) }
    var reportMentionEveryone by remember(initial) { mutableStateOf(initial.reportMentionEveryone) }

    // --- Section 2 (BOTTOM): Live Logs Webhook ---
    var enabled by remember(initial) { mutableStateOf(initial.enabled) }
    var webhookUrl by remember(initial) { mutableStateOf(initial.webhookUrl.ifBlank { state.persisted.discordWebhookUrl }) }
    var logsUseEmbed by remember(initial) { mutableStateOf(initial.logsUseEmbed) }
    var notifyAttendance by remember(initial) { mutableStateOf(initial.notifyAttendance) }
    var notifyGeoFence by remember(initial) { mutableStateOf(initial.notifyGeoFence) }
    var notifyApprovals by remember(initial) { mutableStateOf(initial.notifyApprovals) }
    var notifyBroadcasts by remember(initial) { mutableStateOf(initial.notifyBroadcasts) }
    var notifyStaffChanges by remember(initial) { mutableStateOf(initial.notifyStaffChanges) }
    var notifyWorkTasks by remember(initial) { mutableStateOf(initial.notifyWorkTasks) }
    var includeActorName by remember(initial) { mutableStateOf(initial.includeActorName) }
    var includeTimestamp by remember(initial) { mutableStateOf(initial.includeTimestamp) }

    val colorPresets = listOf(
        "#2563EB" to "Blue",
        "#10B981" to "Green",
        "#6366F1" to "Indigo",
        "#F59E0B" to "Amber",
        "#EF4444" to "Red",
        "#475569" to "Slate"
    )

    // TOP CARD: REPORT WEBHOOK
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Send, contentDescription = null, tint = EmeraldPresent)
                    Column {
                        Text("1. Daily Report Webhook", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Separate channel for '-> webhook' daily attendance reports",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.mutedText
                        )
                    }
                }
                Switch(
                    checked = reportEnabled,
                    onCheckedChange = { reportEnabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPresent)
                )
            }

            OutlinedTextField(
                value = reportWebhookUrl,
                onValueChange = { reportWebhookUrl = it },
                label = { Text("Report Channel Webhook URL") },
                placeholder = { Text("https://discord.com/api/webhooks/...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("webhook_report_url_input")
            )

            OutlinedButton(
                onClick = {
                    viewModel.sendDiscordWebhookTest(
                        overrideUrl = reportWebhookUrl,
                        label = "Daily Report",
                        useEmbed = reportUseEmbed,
                        colorHex = reportEmbedColorHex
                    )
                },
                enabled = !state.isWebhookBusy && reportWebhookUrl.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldPresent.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("webhook_report_test_btn")
            ) {
                Icon(Icons.Filled.Send, contentDescription = null, tint = EmeraldPresent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Send Test Report", color = EmeraldPresent, fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = semantic.cardBorder)
            Text("Embed Style Settings", style = MaterialTheme.typography.titleSmall)
            TemplateFlagRow("Send as Rich Embed Card", Icons.Filled.Layers, reportUseEmbed) { reportUseEmbed = it }

            OutlinedTextField(
                value = reportTitle,
                onValueChange = { reportTitle = it },
                label = { Text("Custom Report Title") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("webhook_report_title_input")
            )

            Text("Embed Accent Color", style = MaterialTheme.typography.labelMedium, color = semantic.mutedText)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                colorPresets.forEach { (hex, label) ->
                    val swatch = remember(hex) { Color(android.graphics.Color.parseColor(hex)) }
                    val selected = reportEmbedColorHex.equals(hex, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) swatch.copy(alpha = 0.22f) else semantic.inputBg,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) swatch else semantic.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { reportEmbedColorHex = hex }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(swatch)
                            )
                            Text(label, fontSize = 9.sp, maxLines = 1, color = if (selected) swatch else semantic.mutedText)
                        }
                    }
                }
            }

            HorizontalDivider(color = semantic.cardBorder)
            Text("Report Content Toggles", style = MaterialTheme.typography.titleSmall)
            TemplateFlagRow("Include Summary Counts (P/H/D/A)", Icons.Filled.Check, reportIncludeSummary) { reportIncludeSummary = it }
            TemplateFlagRow("Include Staff-by-Staff List", Icons.Filled.PersonAdd, reportIncludeStaffList) { reportIncludeStaffList = it }
            TemplateFlagRow("Absent / Unmarked Staff Only", Icons.Filled.History, reportIncludeAbsentOnly) { reportIncludeAbsentOnly = it }
            TemplateFlagRow("Include In / Out Times", Icons.Filled.Schedule, reportIncludeInOutTime) { reportIncludeInOutTime = it }
            TemplateFlagRow("Include OT Hours & Fines", Icons.Filled.Edit, reportIncludeOtFine) { reportIncludeOtFine = it }
            TemplateFlagRow("Include Attendance Notes", Icons.Filled.Notifications, reportIncludeNotes) { reportIncludeNotes = it }
            TemplateFlagRow("Include Footer (Sender & Time)", Icons.Filled.History, reportIncludeFooter) { reportIncludeFooter = it }
            TemplateFlagRow("Ping @everyone with Report", Icons.Filled.Send, reportMentionEveryone) { reportMentionEveryone = it }
        }
    }

    // BOTTOM CARD: LOGS WEBHOOK
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Notifications, contentDescription = null, tint = IndigoAccent)
                    Column {
                        Text("2. Live Logs Webhook", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Separate channel for instant plant event alerts",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.mutedText
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = IndigoAccent)
                )
            }

            OutlinedTextField(
                value = webhookUrl,
                onValueChange = { webhookUrl = it },
                label = { Text("Logs Channel Webhook URL") },
                placeholder = { Text("https://discord.com/api/webhooks/...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("webhook_page_url_input")
            )

            OutlinedButton(
                onClick = {
                    viewModel.sendDiscordWebhookTest(
                        overrideUrl = webhookUrl,
                        label = "Logs",
                        useEmbed = logsUseEmbed
                    )
                },
                enabled = !state.isWebhookBusy && webhookUrl.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, IndigoAccent.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("webhook_page_test_btn")
            ) {
                if (state.isWebhookBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = IndigoAccent)
                } else {
                    Icon(Icons.Filled.Send, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send Test Log", color = IndigoAccent, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = semantic.cardBorder)
            Text("Event Alert Toggles", style = MaterialTheme.typography.titleSmall)
            TemplateFlagRow("Attendance Changes (P/H/D/A)", Icons.Filled.Check, notifyAttendance) { notifyAttendance = it }
            TemplateFlagRow("Geo-Fence Entry / Exit", Icons.Filled.LocationOn, notifyGeoFence) { notifyGeoFence = it }
            TemplateFlagRow("Leave & Advance Approvals", Icons.Filled.Schedule, notifyApprovals) { notifyApprovals = it }
            TemplateFlagRow("Plant Broadcast Messages", Icons.Filled.Send, notifyBroadcasts) { notifyBroadcasts = it }
            TemplateFlagRow("Staff Added / Updated", Icons.Filled.PersonAdd, notifyStaffChanges) { notifyStaffChanges = it }
            TemplateFlagRow("Work & Pending Jobs", Icons.Filled.Layers, notifyWorkTasks) { notifyWorkTasks = it }
            HorizontalDivider(color = semantic.cardBorder)
            Text("Logs Formatting", style = MaterialTheme.typography.titleSmall)
            TemplateFlagRow("Format Logs as Embed Cards", Icons.Filled.Layers, logsUseEmbed) { logsUseEmbed = it }
            TemplateFlagRow("Include Actor Name", Icons.Filled.Edit, includeActorName) { includeActorName = it }
            TemplateFlagRow("Include Date & Time", Icons.Filled.History, includeTimestamp) { includeTimestamp = it }
        }
    }

    Button(
        onClick = {
            viewModel.saveDiscordWebhookConfig(
                DiscordWebhookConfig(
                    enabled = enabled,
                    webhookUrl = webhookUrl,
                    logsUseEmbed = logsUseEmbed,
                    notifyAttendance = notifyAttendance,
                    notifyGeoFence = notifyGeoFence,
                    notifyApprovals = notifyApprovals,
                    notifyBroadcasts = notifyBroadcasts,
                    notifyStaffChanges = notifyStaffChanges,
                    notifyWorkTasks = notifyWorkTasks,
                    includeActorName = includeActorName,
                    includeTimestamp = includeTimestamp,
                    reportEnabled = reportEnabled,
                    reportWebhookUrl = reportWebhookUrl,
                    reportUseEmbed = reportUseEmbed,
                    reportEmbedColorHex = reportEmbedColorHex,
                    reportTitle = reportTitle,
                    reportIncludeSummary = reportIncludeSummary,
                    reportIncludeStaffList = reportIncludeStaffList,
                    reportIncludeOtFine = reportIncludeOtFine,
                    reportIncludeInOutTime = reportIncludeInOutTime,
                    reportIncludeNotes = reportIncludeNotes,
                    reportIncludeAbsentOnly = reportIncludeAbsentOnly,
                    reportIncludeFooter = reportIncludeFooter,
                    reportMentionEveryone = reportMentionEveryone
                )
            )
        },
        enabled = !state.isSyncBusy,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("webhook_page_save_btn")
    ) { Text("Save Both Webhook Settings", color = Color.White, fontWeight = FontWeight.Bold) }
}
