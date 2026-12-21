package com.example.ui.screens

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
import com.example.data.AttendanceTemplate
import com.example.data.Company
import com.example.data.FIREBASE_AUTH_DOMAIN
import com.example.data.FIREBASE_PROJECT_ID
import com.example.data.ThemeMode
import com.example.data.calculateDutyHours
import com.example.data.formatInr
import com.example.data.maskMobileForUi
import com.example.ui.FactoryHazriUiState
import com.example.ui.FactoryHazriViewModel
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
            }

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

    state.visibleStaffList.forEach { st ->
        val rec = state.dayRecords[st.id]
        SurfaceCard {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(st.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "In: ${rec?.entryTime?.ifBlank { "—" } ?: "—"} • Out: ${rec?.exitTime?.ifBlank { "—" } ?: "—"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = JetBrainsMono,
                        color = semantic.mutedText
                    )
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
}

@Composable
fun AdminsScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val allManagers = remember(state.activeCompany.admins, state.activeCompany.moderators) {
        (state.activeCompany.admins + state.activeCompany.moderators).distinctBy { it.id }
    }
    SurfaceCard {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Active Actor", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allManagers.forEach { ad ->
                    val active = state.persisted.activeActor == ad.name
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) CobaltPrimary else semantic.inputBg,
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
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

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

    allManagers.forEach { ad ->
        val isCreator = viewModel.isCreatorAdmin(ad)
        SurfaceCard {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(ad.name, style = MaterialTheme.typography.titleSmall)
                        Text("(${ad.role})", style = MaterialTheme.typography.labelSmall, color = PurpleAdmin)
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
                    }
                    val displayPhone = if (ad.phone.equals("Protected", ignoreCase = true) || ad.phone.isBlank()) {
                        "Hidden"
                    } else {
                        maskMobileForUi(ad.phone)
                    }
                    Text(displayPhone, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMono, color = semantic.mutedText)
                }
                if (isCreator) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Protected creator admin",
                        tint = EmeraldPresent,
                        modifier = Modifier.padding(12.dp).size(18.dp)
                    )
                } else {
                    IconButton(onClick = { viewModel.removeAdmin(ad) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove member", tint = RoseAbsent, modifier = Modifier.size(18.dp))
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

    // 12-Language Selector
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Language, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                Text(copy.language, style = MaterialTheme.typography.titleSmall)
            }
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

    // Theme Mode Selector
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

    // Named Attendance Templates CRUD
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Layers, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(18.dp))
                Text(copy.attendanceTemplates, style = MaterialTheme.typography.titleSmall)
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

            if (state.canManage) {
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
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(if (editingTplId != null) copy.updateTemplate else copy.saveTemplate, fontWeight = FontWeight.Bold) }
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
            onSaveEdit = { newName, newLoc, newShifts ->
                viewModel.updateCompanyDetails(freshComp.id, newName, newLoc, newShifts) {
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
    onSaveEdit: (String, String, String) -> Unit,
    onConfirmDelete: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    var editMode by remember(company.id) { mutableStateOf(false) }
    var nameInput by remember(company.id) { mutableStateOf(company.name) }
    var locInput by remember(company.id) { mutableStateOf(company.location) }
    var shiftsInput by remember(company.id) { mutableStateOf(company.shifts) }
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { editMode = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cancel") }
                        Button(
                            onClick = { onSaveEdit(nameInput, locInput, shiftsInput) },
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
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LightStatChip(value = totalP.toString(), label = "Total P", color = EmeraldPresent, modifier = Modifier.weight(1f))
                LightStatChip(value = totalA.toString(), label = "Total A", color = RoseAbsent, modifier = Modifier.weight(1f))
                LightStatChip(value = totalD.toString(), label = "Total D", color = IndigoAccent, modifier = Modifier.weight(1f))
                LightStatChip(value = totalH.toString(), label = "Total H", color = AmberHalf, modifier = Modifier.weight(1f))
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LightStatChip(value = stats.present.toString(), label = "P", color = EmeraldPresent, modifier = Modifier.weight(1f))
                        LightStatChip(value = stats.absent.toString(), label = "A", color = RoseAbsent, modifier = Modifier.weight(1f))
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
fun ManageWorkScreen(state: FactoryHazriUiState) {
    SurfaceCard {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Shifts & Operations", style = MaterialTheme.typography.titleMedium)
            Text(state.activeCompany.shifts, style = MaterialTheme.typography.bodyMedium, color = LocalSemanticColors.current.mutedText)
            Text("Active Template: ${state.activeTemplate?.name ?: "Default"}", style = MaterialTheme.typography.labelMedium, color = CobaltPrimary)
        }
    }
}

@Composable
fun BroadcastScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    var msg by remember { mutableStateOf("") }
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
                        viewModel.sendBroadcast(msg)
                        msg = ""
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PinkBroadcast),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text("Send Broadcast", fontWeight = FontWeight.Bold) }
        }
    }

    state.persisted.broadcasts.forEach { b ->
        SurfaceCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(b.text, style = MaterialTheme.typography.bodyMedium)
                Text("By ${b.by} • ${b.time}", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
            }
        }
    }
}

@Composable
fun ApprovalsScreen(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val list = state.activeCompany.approvals
    if (list.isEmpty()) {
        SurfaceCard {
            Box(modifier = Modifier.padding(28.dp), contentAlignment = Alignment.Center) {
                Text("No pending approvals.", style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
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
                    if (ap.note.isNotBlank()) {
                        Text(ap.note, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                    }
                    if (ap.status == "Pending") {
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
