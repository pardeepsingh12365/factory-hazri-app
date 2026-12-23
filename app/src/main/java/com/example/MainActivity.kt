package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.OnboardingStep
import com.example.data.ThemeMode
import com.example.ui.FactoryHazriViewModel
import com.example.ui.localization.copyForLanguage
import com.example.ui.localization.languageOptionFor
import com.example.ui.screens.MainAppShell
import com.example.ui.screens.NoInternetBlockingScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.theme.FactoryHazriTheme
import com.example.util.ensureNotificationChannel
import com.example.util.hasLocationPermission
import com.example.util.hasNotificationPermission
import com.example.util.startBackgroundSyncService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ensureNotificationChannel(this)
        setContent {
            val viewModel: FactoryHazriViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) { /* User choices handled gracefully at feature use sites */ }

            LaunchedEffect(Unit) {
                val needed = buildList {
                    if (!hasLocationPermission(context)) {
                        add(Manifest.permission.ACCESS_FINE_LOCATION)
                        add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission(context)) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                if (needed.isNotEmpty()) {
                    permissionLauncher.launch(needed.toTypedArray())
                }
                viewModel.startLiveSyncLoop(context)
            }

            LaunchedEffect(state.persisted.onboardingStep, state.hasActiveCompany, state.persisted.authRefreshToken) {
                if (state.persisted.onboardingStep == OnboardingStep.APP &&
                    state.hasActiveCompany &&
                    state.persisted.authRefreshToken.isNotBlank()
                ) {
                    startBackgroundSyncService(context)
                }
            }

            val systemDark = isSystemInDarkTheme()
            val isDark = when (state.persisted.themeMode) {
                ThemeMode.NIGHT -> true
                ThemeMode.DAY -> false
                ThemeMode.SYSTEM -> systemDark
            }

            val langOption = languageOptionFor(state.persisted.lang)
            val copy = copyForLanguage(state.persisted.lang)
            val layoutDir = if (langOption.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr

            FactoryHazriTheme(darkTheme = isDark) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    when {
                        !state.isLoaded || state.isCheckingAccess -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    if (state.isCheckingAccess) {
                                        Text(
                                            text = "Checking Firestore access...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }
                        state.isOfflineBlocked -> {
                            NoInternetBlockingScreen(state = state, viewModel = viewModel)
                        }
                        state.persisted.onboardingStep != OnboardingStep.APP || !state.hasActiveCompany -> {
                            OnboardingScreen(state = state, copy = copy, viewModel = viewModel)
                        }
                        else -> {
                            MainAppShell(state = state, copy = copy, viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }
}
