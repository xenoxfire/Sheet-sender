package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import com.example.R
import com.example.ui.components.AppIcons
import com.example.util.MiuiHelper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.InterruptedRowAction
import com.example.domain.model.RunStatus
import com.example.domain.model.TelegramAuthState
import com.example.ui.components.LogConsoleRow
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalStatusColors
import com.example.ui.viewmodel.DashboardViewModel

@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToSheetCheck: () -> Unit,
    onNavigateToLogs: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val statusColors = LocalStatusColors.current

    var hasNotificationPermission by remember {
        mutableStateOf(checkNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = checkNotificationPermission(context)
                viewModel.refreshBatteryStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Interrupted row safety dialog
    val interruptedPrompt = state.progress.interruptedPrompt
    if (state.progress.status == RunStatus.INTERRUPTED_PROMPT && interruptedPrompt != null) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    imageVector = AppIcons.WarningAmber,
                    contentDescription = null,
                    tint = statusColors.warning
                )
            },
            title = {
                Text("Row ${interruptedPrompt.sheetRowNumber} Was Interrupted")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Row ${interruptedPrompt.sheetRowNumber} stopped after confirming " +
                            "${interruptedPrompt.completedMessages} of ${interruptedPrompt.totalMessages} messages."
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Last sent: ${interruptedPrompt.lastSentPreview}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Text(
                        "Choose how to proceed without accidentally double-sending:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.resolveInterruptedRow(InterruptedRowAction.CONTINUE_REMAINING) },
                    modifier = Modifier.testTag("interrupted_continue_button")
                ) {
                    Text("Continue Remaining")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { viewModel.resolveInterruptedRow(InterruptedRowAction.SKIP_ROW) },
                        modifier = Modifier.testTag("interrupted_skip_button")
                    ) {
                        Text("Skip Row")
                    }
                    TextButton(
                        onClick = { viewModel.resolveInterruptedRow(InterruptedRowAction.RESTART_ROW) },
                        modifier = Modifier.testTag("interrupted_restart_button")
                    ) {
                        Text("Restart")
                    }
                }
            }
        )
    }

    val showMiuiCard = remember { MiuiHelper.isXiaomiOrRedmi() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Hero Connection & Bot Telemetry Card
            item(contentType = "hero") {
                val primaryContainer = MaterialTheme.colorScheme.primaryContainer
                val secondaryContainer = MaterialTheme.colorScheme.secondaryContainer
                val heroGradient = remember(primaryContainer, secondaryContainer) {
                    Brush.linearGradient(
                        colors = listOf(
                            primaryContainer.copy(alpha = 0.85f),
                            secondaryContainer.copy(alpha = 0.65f)
                        )
                    )
                }
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(heroGradient)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_art_1796725315647),
                                    contentDescription = "Sheet Sender Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sheet Sender",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "TDLib User Account → Telegram Bot",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            StatusPill(
                                label = if (state.isOnline) "Online" else "Offline",
                                dotColor = if (state.isOnline) statusColors.success else MaterialTheme.colorScheme.error,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val authLabel = when (val auth = state.authState) {
                                is TelegramAuthState.Ready ->
                                    "TDLib: ${auth.displayName}" + (auth.username?.let { " (@$it)" } ?: "")
                                is TelegramAuthState.WaitPhoneNumber -> "TDLib: Enter Phone"
                                is TelegramAuthState.WaitCode -> "TDLib: Enter OTP"
                                is TelegramAuthState.WaitPassword -> "TDLib: Enter 2FA"
                                is TelegramAuthState.WaitTdlibParameters -> "TDLib: Needs API ID/Hash"
                                is TelegramAuthState.Error -> "TDLib: Error"
                                else -> "TDLib: Connecting..."
                            }
                            StatusPill(
                                label = authLabel,
                                dotColor = if (state.authState.isReady) statusColors.success else statusColors.warning,
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )

                            FilledTonalButton(
                                onClick = onNavigateToSettings,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("hero_setup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Open Settings",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.authState.isReady) "Config" else "Login")
                            }
                        }

                        val botText = state.config.settings.botUsername.trim()
                            .takeIf { it.isNotEmpty() }
                            ?.let { "@${it.removePrefix("@")}" }
                            ?: "Not configured"
                        val activeCmds = state.config.settings.activeCommands.size

                        Text(
                            text = "Target Bot: $botText  •  Commands: $activeCmds active  •  " +
                                "Delay: ${state.config.settings.messageDelayMs / 1000.0}s / ${state.config.settings.rowWaitMs / 1000}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            // 2. Notification, Battery Optimization & Redmi MIUI Reliability Prompts
            if (!hasNotificationPermission || !state.isBatteryOptimizationIgnored || showMiuiCard) {
                item(contentType = "reliability") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = statusColors.warningContainer.copy(alpha = 0.7f)
                        ),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (showMiuiCard) {
                                    "Redmi / MIUI Background Setup"
                                } else {
                                    "Background Reliability Setup"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.NotificationsActive,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Allow notifications for live row progress & alerts",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        modifier = Modifier.testTag("grant_notifications_button")
                                    ) {
                                        Text("Allow")
                                    }
                                }
                            }
                            if (!state.isBatteryOptimizationIgnored) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.BatteryAlert,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Exempt from battery optimization so screen-off sending never stops",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            val intent = Intent(
                                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                            runCatching { context.startActivity(intent) }
                                        },
                                        modifier = Modifier.testTag("battery_exempt_button")
                                    ) {
                                        Text("Exempt")
                                    }
                                }
                            }
                            if (showMiuiCard) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { MiuiHelper.openAutostartSettings(context) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("miui_autostart_button")
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.VerifiedUser,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("MIUI Autostart")
                                    }
                                    FilledTonalButton(
                                        onClick = { MiuiHelper.openMiuiBatterySaverSettings(context) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("miui_battery_button")
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.BatteryChargingFull,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("No Restrictions")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Execution Progress & Controls Card
            item {
                val progress = state.progress
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Execution Control",
                                style = MaterialTheme.typography.titleLarge
                            )
                            val (statusLabel, dotColor) = when (progress.status) {
                                RunStatus.IDLE -> "Idle" to MaterialTheme.colorScheme.outline
                                RunStatus.RUNNING -> "Running" to statusColors.success
                                RunStatus.PAUSED -> "Paused" to statusColors.warning
                                RunStatus.WAITING_FLOOD -> "FLOOD_WAIT" to statusColors.warning
                                RunStatus.WAITING_NO_INTERNET -> "No Internet" to MaterialTheme.colorScheme.error
                                RunStatus.BOT_ERROR_PAUSED -> "Bot Error" to MaterialTheme.colorScheme.error
                                RunStatus.INTERRUPTED_PROMPT -> "Action Needed" to statusColors.warning
                                RunStatus.DONE_WRITE_FAILED_PAUSED -> "Done Failed" to MaterialTheme.colorScheme.error
                                RunStatus.COMPLETED -> "Completed" to statusColors.success
                                RunStatus.STOPPED -> "Stopped" to MaterialTheme.colorScheme.outline
                                RunStatus.ERROR -> "Error" to MaterialTheme.colorScheme.error
                            }
                            StatusPill(
                                label = statusLabel,
                                dotColor = dotColor,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = progress.statusDetail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (progress.totalTargetRows > 0 && progress.isActive) {
                            val rowFraction = (progress.currentRowIndex.toFloat() / progress.totalTargetRows.toFloat())
                                .coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Row ${progress.currentRowIndex} of ${progress.totalTargetRows} (Sheet #${progress.currentSheetRowNumber})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (progress.totalStepsForRow > 0) {
                                        Text(
                                            text = "Msg ${progress.currentStepIndex}/${progress.totalStepsForRow}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { rowFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }

                        // Alert banners for Bot Error / No Internet / Done Retry
                        AnimatedVisibility(visible = progress.alertMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (progress.status == RunStatus.WAITING_NO_INTERNET) {
                                            AppIcons.CloudOff
                                        } else {
                                            AppIcons.ErrorOutline
                                        },
                                        contentDescription = null
                                    )
                                    Text(
                                        text = progress.alertMessage.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Notice banner when a row was skipped due to empty A-D cells
                        AnimatedVisibility(visible = progress.lastRowSkipNotice != null) {
                            Surface(
                                color = statusColors.warningContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AppIcons.WarningAmber,
                                        contentDescription = null,
                                        tint = statusColors.warning
                                    )
                                    Text(
                                        text = progress.lastRowSkipNotice?.message.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Special recovery actions when Done write failed
                        if (progress.status == RunStatus.DONE_WRITE_FAILED_PAUSED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.retryPendingDone() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("retry_done_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry Done (No Resend)")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.skipPendingDone() },
                                    modifier = Modifier.testTag("skip_done_button")
                                ) {
                                    Text("Skip Row")
                                }
                            }
                        }

                        // Primary action buttons
                        if (!progress.isActive) {
                            val canStart = state.authState.isReady &&
                                state.config.isBotConfigured &&
                                state.config.isSheetConfigured &&
                                state.isOnline

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.startBatch() },
                                    enabled = canStart,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("start_batch_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Start Sending")
                                }

                                FilledTonalButton(
                                    onClick = { viewModel.startTestSingleRow() },
                                    enabled = canStart,
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("test_one_row_button")
                                ) {
                                    Icon(AppIcons.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Test 1 Row")
                                }
                            }

                            if (!canStart) {
                                val missingReason = when {
                                    !state.authState.isReady -> "Log in to your Telegram account via TDLib in Settings."
                                    !state.config.isBotConfigured -> "Set your target Telegram bot username in Settings."
                                    !state.config.isSheetConfigured -> "Set your Apps Script Web App URL & Secret Key in Settings."
                                    !state.isOnline -> "Internet connection required to start."
                                    else -> ""
                                }
                                if (missingReason.isNotEmpty()) {
                                    Text(
                                        text = missingReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        } else {
                            val isPaused = progress.status == RunStatus.PAUSED ||
                                progress.status == RunStatus.WAITING_NO_INTERNET ||
                                progress.status == RunStatus.BOT_ERROR_PAUSED

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (isPaused) {
                                    Button(
                                        onClick = { viewModel.resumeRun() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("resume_button")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Resume")
                                    }
                                } else {
                                    FilledTonalButton(
                                        onClick = { viewModel.pauseRun() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(50.dp)
                                            .testTag("pause_button")
                                    ) {
                                        Icon(AppIcons.Pause, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pause")
                                    }
                                }

                                OutlinedButton(
                                    onClick = { viewModel.stopRun() },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("stop_button")
                                ) {
                                    Icon(AppIcons.Stop, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Quick Sheet Snapshot Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Google Sheet Status",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = state.lastCheck?.summaryHeaderText ?: "Tap Check to inspect sheet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(
                                    onClick = { viewModel.quickCheckSheet() },
                                    enabled = !state.isCheckingSheet,
                                    modifier = Modifier.testTag("dashboard_check_button")
                                ) {
                                    if (state.isCheckingSheet) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Check")
                                }
                                TextButton(
                                    onClick = onNavigateToSheetCheck,
                                    modifier = Modifier.testTag("dashboard_preview_button")
                                ) {
                                    Text("Preview")
                                }
                            }
                        }

                        if (state.checkError != null) {
                            Text(
                                text = state.checkError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        val check = state.lastCheck
                        if (check != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MetricTile(
                                    title = "Pending",
                                    value = check.pendingCount.toString(),
                                    icon = AppIcons.TableChartFilled,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    title = "Done",
                                    value = check.doneCount.toString(),
                                    icon = Icons.Default.CheckCircle,
                                    containerColor = statusColors.successContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    title = "Empty Cells",
                                    value = check.rowsWithEmptyCells.size.toString(),
                                    icon = AppIcons.WarningAmber,
                                    containerColor = if (check.rowsWithEmptyCells.isEmpty()) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        statusColors.warningContainer
                                    },
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Live Log Ticker
            item(contentType = "logs") {
                Surface(
                    color = statusColors.terminalSurface,
                    contentColor = statusColors.terminalOnSurface,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Terminal,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Live Execution Log",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = statusColors.terminalOnSurface
                                )
                            }
                            TextButton(
                                onClick = onNavigateToLogs,
                                modifier = Modifier.testTag("view_all_logs_button")
                            ) {
                                Text("Full Log")
                            }
                        }

                        HorizontalDivider(color = statusColors.terminalOnSurface.copy(alpha = 0.12f))

                        if (state.recentLogs.isEmpty()) {
                            Text(
                                text = "No events yet. Tap Check or Start Sending to begin.",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = statusColors.terminalOnSurface.copy(alpha = 0.6f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            state.recentLogs.take(8).forEach { log ->
                                key(log.id) {
                                    LogConsoleRow(log = log)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun checkNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}
