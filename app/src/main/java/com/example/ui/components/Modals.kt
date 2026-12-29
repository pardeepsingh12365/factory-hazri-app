package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StaffMember
import com.example.data.calculateDutyHours
import com.example.data.defaultRoleConfigs
import com.example.data.formatDateDisplay
import com.example.data.parseRoleColorHex
import com.example.ui.AttDetailModalState
import com.example.ui.FactoryHazriUiState
import com.example.ui.FactoryHazriViewModel
import com.example.ui.localization.AppCopy
import com.example.ui.theme.AmberHalf
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldPresent
import com.example.ui.theme.IndigoDouble
import com.example.ui.theme.TealWork
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.PurpleAdmin
import com.example.ui.theme.RoseAbsent

@Composable
private fun rememberPhoneContactPicker(
    onPicked: (name: String, digits10: String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data ?: return@rememberLauncherForActivityResult
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                        ContactsContract.CommonDataKinds.Phone.NUMBER
                    ),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        val pickedName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                        val rawNum = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                        val digits = rawNum.filter { it.isDigit() }.takeLast(10)
                        onPicked(pickedName, digits)
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
    return {
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        launcher.launch(intent)
    }
}

@Composable
fun statusColor(code: String): Color = when (code) {
    "P" -> EmeraldPresent
    "A" -> RoseAbsent
    "D" -> IndigoDouble
    "H" -> AmberHalf
    "1.5", "1½" -> TealWork
    else -> LocalSemanticColors.current.cardBorder
}

fun statusDisplayLabel(code: String): String = if (code == "1.5" || code == "1½") "1½" else code

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    content: @Composable () -> Unit
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = semantic.cardBg,
        border = BorderStroke(1.dp, borderColor ?: semantic.cardBorder),
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
fun StatusCodePill(
    code: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val activeColor = statusColor(code)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) activeColor else semantic.inputBg)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Text(
            text = statusDisplayLabel(code),
            style = MaterialTheme.typography.labelLarge,
            fontSize = if (code == "1.5" || code == "1½") 12.sp else 14.sp,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun AttendanceDetailDialog(
    modal: AttDetailModalState,
    actorTag: String,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    Dialog(
        onDismissRequest = { viewModel.dismissAttModal() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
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
                        Text(modal.staff.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${formatDateDisplay(modal.targetDate)} • $actorTag",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.mutedText
                        )
                    }
                    IconButton(onClick = { viewModel.dismissAttModal() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close modal")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("P", "H", "1.5", "D", "A").forEach { code ->
                        val active = modal.status == code || (code == "1.5" && modal.status == "1½")
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) statusColor(code) else semantic.inputBg,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.updateAttModal { it.copy(status = code) } }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    statusDisplayLabel(code),
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("OT (hrs)", style = MaterialTheme.typography.labelMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = semantic.inputBg,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val next = ((modal.ot.toDoubleOrNull() ?: 0.0) - 1.0).coerceAtLeast(0.0)
                                        viewModel.updateAttModal { it.copy(ot = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()) }
                                    }
                            ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Remove, contentDescription = "Decrease OT", modifier = Modifier.size(16.dp)) } }
                            OutlinedTextField(
                                value = modal.ot,
                                onValueChange = { v -> viewModel.updateAttModal { it.copy(ot = v) } },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = semantic.inputBg,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val next = (modal.ot.toDoubleOrNull() ?: 0.0) + 1.0
                                        viewModel.updateAttModal { it.copy(ot = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()) }
                                    }
                            ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Add, contentDescription = "Increase OT", modifier = Modifier.size(16.dp)) } }
                        }
                    }

                    Column(modifier = Modifier.weight(0.75f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.CurrencyRupee, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("Fine", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedTextField(
                            value = modal.fine,
                            onValueChange = { v -> viewModel.updateAttModal { it.copy(fine = v) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = modal.note,
                    onValueChange = { v -> viewModel.updateAttModal { it.copy(note = v) } },
                    placeholder = { Text(copy.doubleNoteReq) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { viewModel.saveAttDetail() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_att_detail_button")
                ) {
                    Text(copy.saveHazriNote, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStaffDialog(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val templates = state.activeCompany.templates
    val shifts = state.activeCompany.shiftPresets
    val defaultTpl = state.activeTemplate ?: templates.firstOrNull()

    var selectedTplId by remember { mutableStateOf(defaultTpl?.id.orEmpty()) }
    var tplMenuOpen by remember { mutableStateOf(false) }
    var shiftMenuOpen by remember { mutableStateOf(false) }
    var selectedShiftId by remember { mutableStateOf(shifts.firstOrNull()?.id.orEmpty()) }
    var salMenuOpen by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Operator") }
    var salaryType by remember { mutableStateOf("salary") }
    var salaryText by remember { mutableStateOf("") }
    var shiftStart by remember { mutableStateOf(shifts.firstOrNull()?.startTime ?: defaultTpl?.shiftStart ?: "09:00") }
    var shiftEnd by remember { mutableStateOf(shifts.firstOrNull()?.endTime ?: defaultTpl?.shiftEnd ?: "18:00") }
    var geoEnabled by remember { mutableStateOf(defaultTpl?.locationBased ?: true) }

    val dutyHours = calculateDutyHours(shiftStart, shiftEnd)
    val selectedTpl = templates.find { it.id == selectedTplId }

    val launchContactPicker = rememberPhoneContactPicker { pickedName, digits10 ->
        if (pickedName.isNotBlank()) name = pickedName
        if (digits10.isNotBlank()) phone = digits10
    }

    Dialog(
        onDismissRequest = { viewModel.showAddStaffDialog(false) },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(copy.addStaff, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { viewModel.showAddStaffDialog(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                OutlinedButton(
                    onClick = launchContactPicker,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_staff_pick_contact_btn")
                ) {
                    Icon(Icons.Filled.Contacts, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick from Contacts", color = CobaltPrimary, fontWeight = FontWeight.Bold)
                }

                ExposedDropdownMenuBox(
                    expanded = tplMenuOpen,
                    onExpandedChange = { tplMenuOpen = !tplMenuOpen }
                ) {
                    OutlinedTextField(
                        value = selectedTpl?.let { "${it.name} (${it.shiftStart}–${it.shiftEnd})" } ?: copy.noTemplate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(copy.attendanceTemplate) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tplMenuOpen) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = tplMenuOpen, onDismissRequest = { tplMenuOpen = false }) {
                        DropdownMenuItem(text = { Text(copy.noTemplate) }, onClick = { selectedTplId = ""; tplMenuOpen = false })
                        templates.forEach { tpl ->
                            DropdownMenuItem(
                                text = { Text("${tpl.name} (${tpl.shiftStart}–${tpl.shiftEnd})") },
                                onClick = {
                                    selectedTplId = tpl.id
                                    shiftStart = tpl.shiftStart
                                    shiftEnd = tpl.shiftEnd
                                    geoEnabled = tpl.locationBased
                                    tplMenuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(copy.fullName) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("10-Digit Mobile (Optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        placeholder = { Text("Role") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = salMenuOpen,
                        onExpandedChange = { salMenuOpen = !salMenuOpen },
                        modifier = Modifier.weight(1f)
                    ) {
                        val label = when (salaryType) {
                            "daily" -> copy.dailyWage
                            "contract" -> copy.contract
                            else -> copy.salaryBased
                        }
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = salMenuOpen) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = salMenuOpen, onDismissRequest = { salMenuOpen = false }) {
                            listOf("salary" to copy.salaryBased, "daily" to copy.dailyWage, "contract" to copy.contract).forEach { (k, v) ->
                                DropdownMenuItem(text = { Text(v) }, onClick = { salaryType = k; salMenuOpen = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = salaryText,
                        onValueChange = { salaryText = it },
                        placeholder = { Text("${copy.baseRate} (Optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (shifts.isNotEmpty()) {
                    val activeShift = shifts.find { it.id == selectedShiftId }
                    ExposedDropdownMenuBox(
                        expanded = shiftMenuOpen,
                        onExpandedChange = { shiftMenuOpen = !shiftMenuOpen }
                    ) {
                        OutlinedTextField(
                            value = activeShift?.let { "${it.name} (${it.startTime}–${it.endTime})" } ?: "Custom Shift",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Shift") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = shiftMenuOpen) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = shiftMenuOpen, onDismissRequest = { shiftMenuOpen = false }) {
                            shifts.forEach { sh ->
                                DropdownMenuItem(
                                    text = { Text("${sh.name} (${sh.startTime}–${sh.endTime})") },
                                    onClick = {
                                        selectedShiftId = sh.id
                                        shiftStart = sh.startTime
                                        shiftEnd = sh.endTime
                                        shiftMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = shiftStart,
                        onValueChange = { shiftStart = it },
                        label = { Text("Shift In") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = shiftEnd,
                        onValueChange = { shiftEnd = it },
                        label = { Text("Shift Out") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltPrimary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(copy.dutyHours, style = MaterialTheme.typography.labelLarge, color = CobaltPrimary)
                        Text("${String.format("%.1f", dutyHours)} hrs", style = MaterialTheme.typography.labelLarge, fontFamily = JetBrainsMono, color = CobaltPrimary)
                    }
                }

                val isPhoneValid = phone.isEmpty() || phone.length == 10
                val isSalaryValid = salaryText.isBlank() || (salaryText.toDoubleOrNull() ?: -1.0) >= 0.0
                Button(
                    onClick = {
                        val rate = salaryText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        if (name.isNotBlank() && isPhoneValid && isSalaryValid) {
                            viewModel.addStaff(
                                StaffMember(
                                    id = "s_${System.currentTimeMillis()}",
                                    name = name.trim(),
                                    phone = phone,
                                    role = role.ifBlank { "Operator" },
                                    salaryType = salaryType,
                                    salary = rate,
                                    shiftStart = shiftStart.ifBlank { "09:00" },
                                    shiftEnd = shiftEnd.ifBlank { "18:00" },
                                    templateId = selectedTplId,
                                    geoEnabled = geoEnabled,
                                    selfieRequired = false,
                                    trackInOut = selectedTpl?.trackInOut ?: true
                                )
                            )
                        }
                    },
                    enabled = name.isNotBlank() && isPhoneValid && isSalaryValid,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(copy.saveStaff, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun AddAdminDialog(state: FactoryHazriUiState, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    val roleOptions = remember(state.activeCompany.customRoles) {
        val all = state.activeCompany.customRoles.ifEmpty { defaultRoleConfigs() }
        val mgr = all.filter {
            it.baseLevel.equals("Admin", ignoreCase = true) ||
                it.baseLevel.equals("Moderator", ignoreCase = true)
        }
        if (mgr.isNotEmpty()) mgr else all
    }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var role by remember(roleOptions) {
        mutableStateOf(
            roleOptions.find { it.name.equals("Moderator", ignoreCase = true) }?.name
                ?: roleOptions.first().name
        )
    }
    var phoneError by remember { mutableStateOf(false) }

    val launchContactPicker = rememberPhoneContactPicker { pickedName, digits10 ->
        if (pickedName.isNotBlank()) name = pickedName
        if (digits10.isNotBlank()) {
            phone = digits10
            phoneError = false
        }
    }

    Dialog(onDismissRequest = { viewModel.showAddAdminDialog(false) }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, semantic.cardBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add Admin / Moderator", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { viewModel.showAddAdminDialog(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                OutlinedButton(
                    onClick = launchContactPicker,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PurpleAdmin.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_admin_pick_contact_btn")
                ) {
                    Icon(Icons.Filled.Contacts, contentDescription = null, tint = PurpleAdmin, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick from Contacts", color = PurpleAdmin, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_admin_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        phone = it.filter { c -> c.isDigit() }.take(10)
                        phoneError = false
                    },
                    label = { Text("10-Digit Mobile Number *") },
                    isError = phoneError,
                    supportingText = if (phoneError) {
                        { Text("Valid 10-digit mobile number is required", color = RoseAbsent) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("add_admin_phone_input")
                )
                Text("Select Role", style = MaterialTheme.typography.labelMedium, color = semantic.mutedText)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    roleOptions.forEach { rc ->
                        val selected = role == rc.name
                        val rcColor = Color(parseRoleColorHex(rc.colorHex))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) rcColor else semantic.inputBg,
                            border = BorderStroke(1.dp, if (selected) rcColor else semantic.cardBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { role = rc.name }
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
                Button(
                    onClick = {
                        if (phone.length != 10) {
                            phoneError = true
                        } else if (name.isNotBlank()) {
                            viewModel.addAdmin(name, phone, role)
                        }
                    },
                    enabled = name.isNotBlank() && phone.length == 10,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PurpleAdmin),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_admin_submit_button")
                ) { Text("Add as $role", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditStaffDialog(
    staff: StaffMember,
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val templates = state.activeCompany.templates
    val shifts = state.activeCompany.shiftPresets

    var selectedTplId by remember(staff.id) { mutableStateOf(staff.templateId) }
    var tplMenuOpen by remember { mutableStateOf(false) }
    var shiftMenuOpen by remember { mutableStateOf(false) }
    var selectedShiftId by remember(staff.id) {
        mutableStateOf(shifts.find { it.startTime == staff.shiftStart && it.endTime == staff.shiftEnd }?.id.orEmpty())
    }
    var salMenuOpen by remember { mutableStateOf(false) }
    var name by remember(staff.id) { mutableStateOf(staff.name) }
    var phone by remember(staff.id) { mutableStateOf(staff.phone.filter { it.isDigit() }.take(10)) }
    var role by remember(staff.id) { mutableStateOf(staff.role) }
    var salaryType by remember(staff.id) { mutableStateOf(staff.salaryType) }
    var salaryText by remember(staff.id) {
        mutableStateOf(if (staff.salary % 1.0 == 0.0) staff.salary.toInt().toString() else staff.salary.toString())
    }
    var shiftStart by remember(staff.id) { mutableStateOf(staff.shiftStart) }
    var shiftEnd by remember(staff.id) { mutableStateOf(staff.shiftEnd) }
    var geoEnabled by remember(staff.id) { mutableStateOf(staff.geoEnabled) }
    var trackInOut by remember(staff.id) { mutableStateOf(staff.trackInOut) }
    var confirmDelete by remember { mutableStateOf(false) }

    val dutyHours = calculateDutyHours(shiftStart, shiftEnd)
    val selectedTpl = templates.find { it.id == selectedTplId }

    val launchContactPicker = rememberPhoneContactPicker { pickedName, digits10 ->
        if (pickedName.isNotBlank()) name = pickedName
        if (digits10.isNotBlank()) phone = digits10
    }

    Dialog(
        onDismissRequest = { viewModel.dismissEditStaff() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Edit Staff", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { viewModel.dismissEditStaff() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                OutlinedButton(
                    onClick = launchContactPicker,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("edit_staff_pick_contact_btn")
                ) {
                    Icon(Icons.Filled.Contacts, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pick from Contacts", color = CobaltPrimary, fontWeight = FontWeight.Bold)
                }

                ExposedDropdownMenuBox(
                    expanded = tplMenuOpen,
                    onExpandedChange = { tplMenuOpen = !tplMenuOpen }
                ) {
                    OutlinedTextField(
                        value = selectedTpl?.let { "${it.name} (${it.shiftStart}–${it.shiftEnd})" } ?: copy.noTemplate,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(copy.attendanceTemplate) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tplMenuOpen) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = tplMenuOpen, onDismissRequest = { tplMenuOpen = false }) {
                        DropdownMenuItem(text = { Text(copy.noTemplate) }, onClick = { selectedTplId = ""; tplMenuOpen = false })
                        templates.forEach { tpl ->
                            DropdownMenuItem(
                                text = { Text("${tpl.name} (${tpl.shiftStart}–${tpl.shiftEnd})") },
                                onClick = {
                                    selectedTplId = tpl.id
                                    shiftStart = tpl.shiftStart
                                    shiftEnd = tpl.shiftEnd
                                    geoEnabled = tpl.locationBased
                                    trackInOut = tpl.trackInOut
                                    tplMenuOpen = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("${copy.fullName} *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_staff_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("10-Digit Mobile (Optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("edit_staff_phone_input")
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Role") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("edit_staff_role_input")
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = salMenuOpen,
                        onExpandedChange = { salMenuOpen = !salMenuOpen },
                        modifier = Modifier.weight(1f)
                    ) {
                        val label = when (salaryType) {
                            "daily" -> copy.dailyWage
                            "contract" -> copy.contract
                            else -> copy.salaryBased
                        }
                        OutlinedTextField(
                            value = label,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = salMenuOpen) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = salMenuOpen, onDismissRequest = { salMenuOpen = false }) {
                            listOf("salary" to copy.salaryBased, "daily" to copy.dailyWage, "contract" to copy.contract).forEach { (k, v) ->
                                DropdownMenuItem(text = { Text(v) }, onClick = { salaryType = k; salMenuOpen = false })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = salaryText,
                        onValueChange = { salaryText = it },
                        label = { Text("${copy.baseRate} (Optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (shifts.isNotEmpty()) {
                    val activeShift = shifts.find { it.id == selectedShiftId }
                    ExposedDropdownMenuBox(
                        expanded = shiftMenuOpen,
                        onExpandedChange = { shiftMenuOpen = !shiftMenuOpen }
                    ) {
                        OutlinedTextField(
                            value = activeShift?.let { "${it.name} (${it.startTime}–${it.endTime})" } ?: "Custom Shift",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select Shift") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = shiftMenuOpen) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = shiftMenuOpen, onDismissRequest = { shiftMenuOpen = false }) {
                            shifts.forEach { sh ->
                                DropdownMenuItem(
                                    text = { Text("${sh.name} (${sh.startTime}–${sh.endTime})") },
                                    onClick = {
                                        selectedShiftId = sh.id
                                        shiftStart = sh.startTime
                                        shiftEnd = sh.endTime
                                        shiftMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = shiftStart,
                        onValueChange = { shiftStart = it },
                        label = { Text("Shift In") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = shiftEnd,
                        onValueChange = { shiftEnd = it },
                        label = { Text("Shift Out") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Geo-Fence Enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = geoEnabled,
                        onCheckedChange = { geoEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = CobaltPrimary)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Track In/Out Time", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = trackInOut,
                        onCheckedChange = { trackInOut = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPresent)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltPrimary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(copy.dutyHours, style = MaterialTheme.typography.labelLarge, color = CobaltPrimary)
                        Text("${String.format("%.1f", dutyHours)} hrs", style = MaterialTheme.typography.labelLarge, fontFamily = JetBrainsMono, color = CobaltPrimary)
                    }
                }

                val editPhoneValid = phone.isEmpty() || phone.length == 10
                val editSalaryValid = salaryText.isBlank() || (salaryText.toDoubleOrNull() ?: -1.0) >= 0.0
                Button(
                    onClick = {
                        val rate = salaryText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        if (name.isNotBlank() && editPhoneValid && editSalaryValid) {
                            viewModel.updateStaff(
                                staff.copy(
                                    name = name.trim(),
                                    phone = phone,
                                    role = role.trim().ifBlank { "Operator" },
                                    salaryType = salaryType,
                                    salary = rate,
                                    shiftStart = shiftStart.trim().ifBlank { "09:00" },
                                    shiftEnd = shiftEnd.trim().ifBlank { "18:00" },
                                    templateId = selectedTplId,
                                    geoEnabled = geoEnabled,
                                    trackInOut = trackInOut
                                )
                            )
                        }
                    },
                    enabled = name.isNotBlank() && editPhoneValid && editSalaryValid,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("edit_staff_save_button")
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold, color = Color.White)
                }

                OutlinedButton(
                    onClick = { confirmDelete = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("edit_staff_delete_button")
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, tint = RoseAbsent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete Staff", color = RoseAbsent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${staff.name}?") },
            text = { Text("This will remove ${staff.name} and their attendance entries from Firestore.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.deleteStaff(staff)
                    }
                ) { Text("Delete", color = RoseAbsent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ReportPreviewDialog(
    title: String,
    content: String,
    reportType: String,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current

    Dialog(
        onDismissRequest = { viewModel.dismissReportPreview() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, semantic.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 260.dp, max = 660.dp)
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.dismissReportPreview() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.inputBg,
                    border = BorderStroke(1.dp, semantic.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 420.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp)
                    ) {
                        SelectionContainer {
                            Text(
                                text = content.ifBlank { "No report data available." },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.dismissReportPreview() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Close") }
                    Button(
                        onClick = { viewModel.shareReport(context, reportType) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("report_preview_export_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddAdvanceDialog(copy: AppCopy, viewModel: FactoryHazriViewModel) {
    val semantic = LocalSemanticColors.current
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { viewModel.showAddAdvanceDialog(false) }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, semantic.cardBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Add ${copy.advance}", style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { viewModel.showAddAdvanceDialog(false) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    placeholder = { Text("Amount (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    placeholder = { Text("Note") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = amount.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) viewModel.addAdvance(amt, note)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberHalf),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Save ${copy.advance}", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
