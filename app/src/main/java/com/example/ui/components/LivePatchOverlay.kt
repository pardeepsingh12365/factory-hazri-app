package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.LivePatchConfig
import com.example.data.LivePatchPhase
import com.example.ui.theme.AmberHalf
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.EmeraldPresent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.RoseAbsent
import kotlin.math.roundToInt

@Composable
fun LivePatchOverlay(
    phase: LivePatchPhase,
    pendingPatch: LivePatchConfig?,
    currentPatchVersion: Int,
    progress: Float,
    statusText: String,
    patchSizeBytes: Long,
    onRestartClick: () -> Unit,
    onRetryClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    if (phase == LivePatchPhase.IDLE) return

    val semantic = LocalSemanticColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "live_patch_progress"
    )
    val percent = (animatedProgress * 100f).roundToInt().coerceIn(0, 100)
    val sizeKb = (patchSizeBytes.coerceAtLeast(1024L) / 1024f)
    val downloadedKb = (sizeKb * animatedProgress).coerceAtLeast(0f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(20.dp)
            .testTag("live_patch_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.5.dp,
                when (phase) {
                    LivePatchPhase.READY_TO_RESTART -> EmeraldPresent.copy(alpha = 0.65f)
                    LivePatchPhase.ERROR -> RoseAbsent.copy(alpha = 0.65f)
                    else -> CobaltPrimary.copy(alpha = 0.55f)
                }
            ),
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val accent = when (phase) {
                    LivePatchPhase.READY_TO_RESTART -> EmeraldPresent
                    LivePatchPhase.ERROR -> RoseAbsent
                    LivePatchPhase.CHECKING -> IndigoAccent
                    else -> CobaltPrimary
                }
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    when (phase) {
                        LivePatchPhase.CHECKING -> CircularProgressIndicator(
                            modifier = Modifier.size(30.dp),
                            color = accent,
                            strokeWidth = 3.dp
                        )
                        LivePatchPhase.DOWNLOADING -> Icon(
                            Icons.Filled.CloudDownload,
                            contentDescription = "Downloading patch",
                            tint = accent,
                            modifier = Modifier.size(32.dp)
                        )
                        LivePatchPhase.READY_TO_RESTART -> Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "Patch ready",
                            tint = accent,
                            modifier = Modifier.size(34.dp)
                        )
                        LivePatchPhase.ERROR -> Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = "Patch error",
                            tint = accent,
                            modifier = Modifier.size(32.dp)
                        )
                        LivePatchPhase.IDLE -> Unit
                    }
                }

                Text(
                    text = when (phase) {
                        LivePatchPhase.CHECKING -> "Checking for Updates..."
                        LivePatchPhase.DOWNLOADING -> "Downloading Update..."
                        LivePatchPhase.READY_TO_RESTART -> "Update Complete!"
                        LivePatchPhase.ERROR -> "Update Check Failed"
                        LivePatchPhase.IDLE -> ""
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                if (pendingPatch != null && pendingPatch.patchVersion > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = buildString {
                                append("v$currentPatchVersion → v${pendingPatch.patchVersion}")
                                if (pendingPatch.patchName.isNotBlank()) {
                                    append(" • ")
                                    append(pendingPatch.patchName)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }

                if (statusText.isNotBlank()) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.mutedText,
                        textAlign = TextAlign.Center
                    )
                }

                if (pendingPatch != null && pendingPatch.releaseNotes.isNotBlank() &&
                    (phase == LivePatchPhase.DOWNLOADING || phase == LivePatchPhase.READY_TO_RESTART)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, semantic.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                    tint = CobaltPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "What's New",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaltPrimary
                                )
                            }
                            Text(
                                text = pendingPatch.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (phase == LivePatchPhase.DOWNLOADING) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = CobaltPrimary,
                            trackColor = CobaltPrimary.copy(alpha = 0.18f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .testTag("live_patch_progress_bar")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = String.format("%.1f KB / %.1f KB", downloadedKb, sizeKb),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMono,
                                color = semantic.mutedText
                            )
                            Text(
                                text = "$percent%",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = CobaltPrimary
                            )
                        }
                    }
                }

                if (phase == LivePatchPhase.READY_TO_RESTART) {
                    Text(
                        text = "No APK install needed! Restart app to apply the latest update.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPresent,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onRestartClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPresent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("live_patch_restart_btn")
                    ) {
                        Icon(
                            Icons.Filled.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Restart App",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }

                if (phase == LivePatchPhase.ERROR) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismissClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("live_patch_dismiss_btn")
                        ) {
                            Text("Later", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onRetryClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("live_patch_retry_btn")
                        ) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Retry", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MaintenanceBlockingScreen(
    message: String,
    onRetry: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
            .testTag("maintenance_blocking_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, AmberHalf.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(AmberHalf.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Build,
                        contentDescription = "Maintenance mode",
                        tint = AmberHalf,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    "App Under Maintenance",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    message.ifBlank { "We are updating Factory Hazri right now. Please try again in a few minutes." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = semantic.mutedText,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onRetry,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CobaltPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("maintenance_retry_btn")
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text("Check Again", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}
