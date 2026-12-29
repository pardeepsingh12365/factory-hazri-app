package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FIREBASE_AUTH_DOMAIN
import com.example.data.FIREBASE_PROJECT_ID
import com.example.data.OnboardingStep
import com.example.data.ThemeMode
import com.example.ui.FactoryHazriUiState
import com.example.ui.FactoryHazriViewModel
import com.example.ui.localization.AppCopy
import com.example.ui.theme.AmberHalf
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldPresent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.RoseAbsent

private fun Context.findActivity(): Activity? {
    var ctx: Context = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun NoInternetBlockingScreen(
    state: FactoryHazriUiState,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = semantic.cardBg,
            border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.45f)),
            tonalElevation = 2.dp,
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoseAbsent.copy(alpha = 0.14f),
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = "No Internet",
                            tint = RoseAbsent,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
                Text(
                    text = "No Internet",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Live Firestore data is required. Stale or cached data is never shown.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.mutedText,
                    textAlign = TextAlign.Center
                )
                if (state.offlineErrorDetail.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RoseAbsent.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SelectionContainer {
                            Text(
                                text = state.offlineErrorDetail,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = JetBrainsMono,
                                color = RoseAbsent,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                Button(
                    onClick = { viewModel.retryConnection() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("offline_retry_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Retry", fontWeight = FontWeight.Bold, color = Color.White)
                }
                if (state.persisted.authUid.isNotBlank()) {
                    OutlinedButton(
                        onClick = { viewModel.signOut() },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, semantic.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("offline_signout_button")
                    ) {
                        Text("Sign Out", color = RoseAbsent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val scroll = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_plant_hero_1797778959808),
                        contentDescription = "Industrial plant banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE80A193C),
                                        Color(0xB80F2557),
                                        Color(0x450F2557)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CobaltPrimary,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text("FH", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                    }
                                }
                                Column {
                                    Text(copy.appName, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(
                                        "Geo-Fence • Multi-Company • Roles",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD6E4FF)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0x33FFFFFF),
                                border = BorderStroke(1.dp, Color(0x44FFFFFF))
                            ) {
                                IconButton(
                                    onClick = { viewModel.cycleThemeMode() },
                                    modifier = Modifier.testTag("onboarding_theme_toggle")
                                ) {
                                    val icon = when (state.persisted.themeMode) {
                                        ThemeMode.DAY -> Icons.Filled.LightMode
                                        ThemeMode.NIGHT -> Icons.Filled.DarkMode
                                        ThemeMode.SYSTEM -> Icons.Filled.Monitor
                                    }
                                    val tint = when (state.persisted.themeMode) {
                                        ThemeMode.DAY -> AmberHalf
                                        ThemeMode.NIGHT -> Color(0xFFC7D2FE)
                                        ThemeMode.SYSTEM -> Color(0xFF93C5FD)
                                    }
                                    Icon(icon, contentDescription = "Toggle theme", tint = tint, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0x2E10B981),
                            border = BorderStroke(1.dp, Color(0x6610B981))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).background(EmeraldPresent, RoundedCornerShape(50)))
                                Text(
                                    text = if (state.isFirebaseConfigured) "Live Firestore Only • $FIREBASE_PROJECT_ID"
                                    else "API Key Missing • $FIREBASE_PROJECT_ID",
                                    color = Color(0xFFD1FAE5),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                when (state.persisted.onboardingStep) {
                    OnboardingStep.AUTH -> AuthCard(state = state, copy = copy, viewModel = viewModel)
                    OnboardingStep.VERIFY_PROFILE -> VerifyProfileSection(state = state, viewModel = viewModel)
                    OnboardingStep.CREATE_COMPANY -> CreateCompanySection(state = state, copy = copy, viewModel = viewModel)
                    OnboardingStep.COMPANY, OnboardingStep.APP -> CompanySelectorSection(state = state, copy = copy, viewModel = viewModel)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${copy.builtBy} • discord.gg/YwcpGC77Ya",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthCard(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val context = LocalContext.current
    var isRegister by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = semantic.inputBg,
        unfocusedContainerColor = semantic.inputBg,
        focusedBorderColor = CobaltPrimary,
        unfocusedBorderColor = semantic.cardBorder
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = semantic.cardBg,
        border = BorderStroke(1.dp, semantic.cardBorder),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Native Google Account Picker button
            OutlinedButton(
                onClick = {
                    val activityCtx = context.findActivity() ?: context
                    viewModel.signInWithGoogle(activityCtx)
                },
                enabled = !state.isAuthBusy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = semantic.inputBg),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("google_signin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = null,
                    tint = CobaltPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Continue with Google",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = semantic.cardBorder)
                Text("OR", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                HorizontalDivider(modifier = Modifier.weight(1f), color = semantic.cardBorder)
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = semantic.inputBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    AuthTabButton(
                        label = copy.loginTab,
                        selected = !isRegister,
                        onClick = { isRegister = false; viewModel.clearAuthError() },
                        modifier = Modifier.weight(1f).testTag("auth_tab_login")
                    )
                    AuthTabButton(
                        label = copy.createAccount,
                        selected = isRegister,
                        onClick = { isRegister = true; viewModel.clearAuthError() },
                        modifier = Modifier.weight(1f).testTag("auth_tab_register")
                    )
                }
            }

            AnimatedVisibility(visible = state.authError.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseAbsent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("auth_error_banner")
                ) {
                    SelectionContainer {
                        Text(
                            text = state.authError,
                            color = RoseAbsent,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (isRegister) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(copy.fullName) },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("register_name_input")
                )
            }

            OutlinedTextField(
                value = mobile,
                onValueChange = { raw ->
                    mobile = if (isRegister) {
                        raw.filter { ch -> ch.isDigit() }.take(10)
                    } else {
                        raw.trim()
                    }
                },
                placeholder = { Text(if (isRegister) copy.mobileNo else "Mobile No. or Email") },
                leadingIcon = {
                    val looksLikeEmail = !isRegister && (mobile.contains("@") || mobile.any { it.isLetter() })
                    if (looksLikeEmail) {
                        Icon(Icons.Filled.Mail, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                            Text("+91", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isRegister) KeyboardType.Phone else KeyboardType.Email
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("auth_mobile_input")
            )

            if (isRegister) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    placeholder = { Text(copy.emailOptional) },
                    leadingIcon = { Icon(Icons.Filled.Mail, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                placeholder = { Text(copy.password) },
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = "Toggle password visibility",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
            )

            if (isRegister) {
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    placeholder = { Text(copy.confirmPassword) },
                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(18.dp)) },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                var showResetDialog by remember { mutableStateOf(false) }
                var resetEmail by remember { mutableStateOf("") }
                var resetBusy by remember { mutableStateOf(false) }
                var resetMsg by remember { mutableStateOf("") }
                var resetOk by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            resetEmail = when {
                                email.contains("@") -> email.trim()
                                mobile.contains("@") -> mobile.trim()
                                else -> ""
                            }
                            resetMsg = ""
                            resetOk = false
                            showResetDialog = true
                        },
                        modifier = Modifier.testTag("forgot_password_button")
                    ) {
                        Text("Forgot Password?", color = CobaltPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (showResetDialog) {
                    AlertDialog(
                        onDismissRequest = { if (!resetBusy) showResetDialog = false },
                        title = { Text("Reset Password", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    "Enter the email address linked to your account. After resetting your password from the email link, return here and log in using THAT EXACT EMAIL ADDRESS (not mobile number) + your new password.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.mutedText
                                )
                                OutlinedTextField(
                                    value = resetEmail,
                                    onValueChange = { resetEmail = it; resetMsg = "" },
                                    label = { Text("Registered Email") },
                                    leadingIcon = { Icon(Icons.Filled.Mail, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("reset_password_email_input")
                                )
                                if (resetMsg.isNotBlank()) {
                                    Text(
                                        text = resetMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (resetOk) EmeraldPresent else RoseAbsent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = !resetBusy && resetEmail.contains("@"),
                                onClick = {
                                    resetBusy = true
                                    resetMsg = ""
                                    viewModel.sendPasswordReset(resetEmail) { ok, msg ->
                                        resetBusy = false
                                        resetOk = ok
                                        resetMsg = msg
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                modifier = Modifier.testTag("send_reset_link_button")
                            ) {
                                if (resetBusy) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("Send Reset Link", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        },
                        dismissButton = {
                            TextButton(
                                enabled = !resetBusy,
                                onClick = { showResetDialog = false }
                            ) {
                                Text(if (resetOk) "Close" else "Cancel")
                            }
                        }
                    )
                }
            }

            Button(
                onClick = {
                    if (isRegister) {
                        viewModel.registerAccount(name, mobile, email, password, confirmPassword)
                    } else {
                        viewModel.login(mobile, password)
                    }
                },
                enabled = !state.isAuthBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_submit_button")
            ) {
                if (state.isAuthBusy) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = if (isRegister) copy.createAndContinue else copy.loginBtn,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            HorizontalDivider(color = semantic.cardBorder)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = semantic.inputBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (state.isFirebaseConfigured) Icons.Filled.CloudDone else Icons.Filled.Storage,
                        contentDescription = null,
                        tint = if (state.isFirebaseConfigured) EmeraldPresent else CobaltPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (state.isFirebaseConfigured) "Firebase Connected ($FIREBASE_PROJECT_ID)"
                            else "Project: $FIREBASE_PROJECT_ID (API Key Missing)",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono
                        )
                        Text(
                            text = if (state.isFirebaseConfigured) {
                                val gText = if (state.isGoogleConfigured) "Google Picker Ready" else "Add GOOGLE_WEB_CLIENT_ID for Google Picker"
                                "$FIREBASE_AUTH_DOMAIN • $gText"
                            } else {
                                "Set FIREBASE_WEB_API_KEY or VITE_FIREBASE_API_KEY in Secrets."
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
private fun VerifyProfileSection(
    state: FactoryHazriUiState,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    val profile = state.persisted.userProfile
    var nameInput by remember(profile.name) { mutableStateOf(profile.name) }
    var mobileInput by remember(profile.phone) { mutableStateOf(profile.phone.filter { it.isDigit() }.take(10)) }
    val isSynthetic = profile.email.endsWith("@factoryhazri.app", ignoreCase = true)
    val emailVerifiedOk = profile.emailVerified || (isSynthetic && state.isOwnerAdmin)

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = semantic.inputBg,
        unfocusedContainerColor = semantic.inputBg,
        focusedBorderColor = CobaltPrimary,
        unfocusedBorderColor = semantic.cardBorder
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = semantic.cardBg,
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = CobaltPrimary)
                    Text("Complete Verification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { viewModel.signOut() }) {
                    Text("Sign Out", color = RoseAbsent, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = "A verified email and 10-digit mobile number are required before accessing or creating a company.",
                style = MaterialTheme.typography.bodySmall,
                color = semantic.mutedText
            )

            // Email Verification Status Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (emailVerifiedOk) EmeraldPresent.copy(alpha = 0.12f) else AmberHalf.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, if (emailVerifiedOk) EmeraldPresent.copy(alpha = 0.45f) else AmberHalf.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            if (emailVerifiedOk) Icons.Filled.MarkEmailRead else Icons.Filled.Mail,
                            contentDescription = null,
                            tint = if (emailVerifiedOk) EmeraldPresent else AmberHalf,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (emailVerifiedOk) "Email Verified" else "Email Verification Required",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (emailVerifiedOk) EmeraldPresent else AmberHalf
                            )
                            if (profile.email.isNotBlank() && !isSynthetic) {
                                Text(profile.email, style = MaterialTheme.typography.bodySmall, color = semantic.mutedText)
                            }
                        }
                    }

                    if (!emailVerifiedOk && !isSynthetic) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.sendVerificationEmail() },
                                enabled = !state.isVerifyingEmail,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("send_verify_email_button")
                            ) {
                                Text(
                                    text = if (state.emailVerificationSent) "Resend Link" else "Send Link",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Button(
                                onClick = { viewModel.refreshVerificationAndRoute() },
                                enabled = !state.isVerifyingEmail,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("check_verify_email_button")
                            ) {
                                Text("I've Verified", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.cloudError.isNotBlank() && (state.isDevRole || !isRawFirebaseLog(state.cloudError))) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseAbsent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("verify_error_banner")
                ) {
                    SelectionContainer {
                        Text(
                            text = state.cloudError,
                            color = RoseAbsent,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = state.isDevRole && state.cloudStatus.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldPresent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldPresent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.cloudStatus,
                        color = EmeraldPresent,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("verify_name_input")
            )

            OutlinedTextField(
                value = mobileInput,
                onValueChange = { mobileInput = it.filter { ch -> ch.isDigit() }.take(10) },
                label = { Text("10-Digit Mobile Number *") },
                leadingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Phone, contentDescription = null, tint = CobaltPrimary, modifier = Modifier.size(18.dp))
                        Text("+91", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("verify_mobile_input")
            )

            Button(
                onClick = { viewModel.completeVerifyProfile(nameInput, mobileInput) },
                enabled = !state.isVerifyingEmail,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_save_continue_button")
            ) {
                if (state.isVerifyingEmail) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save & Continue", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun CreateCompanySection(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    var compName by remember { mutableStateOf("") }
    var compLoc by remember { mutableStateOf("") }
    var shifts by remember { mutableStateOf("Day / Night") }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = semantic.inputBg,
        unfocusedContainerColor = semantic.inputBg,
        focusedBorderColor = CobaltPrimary,
        unfocusedBorderColor = semantic.cardBorder
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = semantic.cardBg,
        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Business, contentDescription = null, tint = CobaltPrimary)
                    Text(copy.createCompany, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { viewModel.signOut() }) {
                    Text("Sign Out", color = RoseAbsent, fontWeight = FontWeight.Bold)
                }
            }

            Text(
                text = "No existing company is linked to your account yet. Create your company to become its Admin on Firestore.",
                style = MaterialTheme.typography.bodySmall,
                color = semantic.mutedText
            )

            AnimatedVisibility(visible = state.cloudError.isNotBlank() && (state.isDevRole || !isRawFirebaseLog(state.cloudError))) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseAbsent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("create_company_error_banner")
                ) {
                    SelectionContainer {
                        Text(
                            text = state.cloudError,
                            color = RoseAbsent,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = JetBrainsMono,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = compName,
                onValueChange = { compName = it },
                label = { Text(copy.companyName) },
                leadingIcon = { Icon(Icons.Filled.Business, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("create_company_name_input")
            )

            OutlinedTextField(
                value = compLoc,
                onValueChange = { compLoc = it },
                label = { Text(copy.location) },
                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("create_company_location_input")
            )

            OutlinedTextField(
                value = shifts,
                onValueChange = { shifts = it },
                label = { Text("Shifts") },
                leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("create_company_shifts_input")
            )

            Button(
                onClick = { viewModel.createCompany(compName, compLoc, shifts) },
                enabled = !state.isSyncBusy && compName.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("create_company_submit_button")
            ) {
                if (state.isSyncBusy) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(copy.createOpen, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun AuthTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) CobaltPrimary else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else LocalSemanticColors.current.mutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompanySelectorSection(
    state: FactoryHazriUiState,
    copy: AppCopy,
    viewModel: FactoryHazriViewModel
) {
    val semantic = LocalSemanticColors.current
    var showCreate by remember { mutableStateOf(false) }
    var compName by remember { mutableStateOf("") }
    var compLoc by remember { mutableStateOf("") }
    var shifts by remember { mutableStateOf("Day / Night") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(copy.matchedCompanies, style = MaterialTheme.typography.headlineSmall)
                // Privacy: never display admin phone number anywhere in UI
                Text(
                    text = "Signed in as ${state.persisted.userProfile.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        viewModel.loadCompaniesAndRoute(
                            uid = state.persisted.authUid,
                            idToken = state.persisted.authIdToken,
                            normalizedPhone = state.persisted.userProfile.phone,
                            isOwner = state.isOwnerAdmin
                        )
                    },
                    modifier = Modifier.testTag("company_refresh_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh companies", tint = CobaltPrimary)
                }
                TextButton(onClick = { viewModel.signOut() }) {
                    Text("Sign Out", color = RoseAbsent, fontWeight = FontWeight.Bold)
                }
            }
        }

        AnimatedVisibility(visible = state.isDevRole && state.cloudError.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RoseAbsent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, RoseAbsent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().testTag("company_cloud_error_banner")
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

        state.persisted.companies.forEach { company ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = semantic.cardBg,
                border = BorderStroke(1.dp, semantic.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { viewModel.selectCompany(company.id) }
                    .testTag("company_card_${company.id}")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CobaltPrimary.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Business, contentDescription = null, tint = CobaltPrimary)
                            }
                        }
                        Column {
                            Text(company.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${company.location} • ${company.roleForUser} • ${company.staff.size} staff",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.mutedText
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Open company", tint = semantic.mutedText)
                }
            }
        }

        if (!showCreate) {
            OutlinedButton(
                onClick = { showCreate = true },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, CobaltPrimary.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_create_company_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = CobaltPrimary)
                Spacer(Modifier.width(6.dp))
                Text(copy.createCompany, color = CobaltPrimary, fontWeight = FontWeight.Bold)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = semantic.cardBg,
                border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(copy.createCompany, style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = compName,
                        onValueChange = { compName = it },
                        placeholder = { Text(copy.companyName) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = compLoc,
                        onValueChange = { compLoc = it },
                        placeholder = { Text(copy.location) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shifts,
                        onValueChange = { shifts = it },
                        placeholder = { Text("Shifts (e.g. Day / Night)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showCreate = false },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Cancel") }
                        Button(
                            onClick = { if (compName.isNotBlank()) viewModel.createCompany(compName, compLoc, shifts) },
                            enabled = !state.isSyncBusy && compName.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(copy.createOpen, color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

private fun isRawFirebaseLog(message: String): Boolean {
    val lower = message.lowercase()
    return lower.contains("firestore") ||
        lower.contains("hazari_companies") ||
        lower.contains("users/") ||
        lower.contains("path:") ||
        lower.contains("field:") ||
        lower.contains("api key")
}

