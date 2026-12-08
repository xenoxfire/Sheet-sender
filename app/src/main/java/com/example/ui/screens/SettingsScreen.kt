package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import com.example.ui.components.AppIcons
import com.example.util.MiuiHelper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.model.TelegramAuthState
import com.example.domain.model.ThemeMode
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalStatusColors
import com.example.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val statusColors = LocalStatusColors.current

    var showApiHash by remember { mutableStateOf(false) }
    var showSecretKey by remember { mutableStateOf(false) }
    var showTwoFa by remember { mutableStateOf(false) }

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
            // 1. Telegram TDLib User Account Card
            item {
                ElevatedCard(
                    shape = MaterialTheme.shapes.large,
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Telegram TDLib Account",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "Signs into your personal Telegram account (not Bot API)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = if (state.authState.isReady) "Connected" else "Auth Flow",
                                dotColor = if (state.authState.isReady) statusColors.success else statusColors.warning,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (state.authStatusMessage != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.authStatusMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        when (val auth = state.authState) {
                            is TelegramAuthState.Ready -> {
                                Surface(
                                    color = statusColors.successContainer.copy(alpha = 0.7f),
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = auth.displayName,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val meta = listOfNotNull(
                                                auth.username?.let { "@$it" },
                                                auth.phoneNumber?.let { "+$it" }
                                            ).joinToString(" • ")
                                            if (meta.isNotEmpty()) {
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.logOutTelegram() },
                                            enabled = !state.isAuthBusy,
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier.testTag("telegram_logout_button")
                                        ) {
                                            Icon(AppIcons.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Log Out")
                                        }
                                    }
                                }
                            }
                            else -> {
                                OutlinedTextField(
                                    value = state.apiId,
                                    onValueChange = viewModel::updateApiId,
                                    label = { Text("Telegram API ID (my.telegram.org)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("api_id_input")
                                )
                                OutlinedTextField(
                                    value = state.apiHash,
                                    onValueChange = viewModel::updateApiHash,
                                    label = { Text("Telegram API Hash") },
                                    singleLine = true,
                                    visualTransformation = if (showApiHash) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showApiHash = !showApiHash }) {
                                            Icon(
                                                imageVector = if (showApiHash) AppIcons.VisibilityOff else AppIcons.Visibility,
                                                contentDescription = "Toggle API Hash visibility"
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("api_hash_input")
                                )

                                if (auth is TelegramAuthState.WaitTdlibParameters ||
                                    auth is TelegramAuthState.Initializing ||
                                    auth is TelegramAuthState.Error
                                ) {
                                    Button(
                                        onClick = { viewModel.submitTdlibApiCredentials() },
                                        enabled = !state.isAuthBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("connect_tdlib_button")
                                    ) {
                                        if (state.isAuthBusy) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Text("Initialize TDLib Session")
                                        }
                                    }
                                }

                                if (auth is TelegramAuthState.WaitPhoneNumber) {
                                    OutlinedTextField(
                                        value = state.phoneNumber,
                                        onValueChange = viewModel::updatePhoneNumber,
                                        label = { Text("Phone Number (e.g. +15551234567)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("phone_input")
                                    )
                                    Button(
                                        onClick = { viewModel.submitPhoneNumber() },
                                        enabled = !state.isAuthBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("send_phone_button")
                                    ) {
                                        Text("Send Login Code")
                                    }
                                }

                                if (auth is TelegramAuthState.WaitCode) {
                                    Text(
                                        text = auth.deliveryDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    OutlinedTextField(
                                        value = state.otpCode,
                                        onValueChange = viewModel::updateOtpCode,
                                        label = { Text("OTP Verification Code") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("otp_input")
                                    )
                                    Button(
                                        onClick = { viewModel.submitOtpCode() },
                                        enabled = !state.isAuthBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("verify_otp_button")
                                    ) {
                                        Text("Verify OTP Code")
                                    }
                                }

                                if (auth is TelegramAuthState.WaitPassword) {
                                    val hintText = if (auth.passwordHint.isNotBlank()) {
                                        "2FA Hint: ${auth.passwordHint}"
                                    } else {
                                        "Enter your Telegram Two-Step Verification password"
                                    }
                                    Text(
                                        text = hintText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    OutlinedTextField(
                                        value = state.twoFaPassword,
                                        onValueChange = viewModel::updateTwoFaPassword,
                                        label = { Text("2FA Cloud Password") },
                                        singleLine = true,
                                        visualTransformation = if (showTwoFa) VisualTransformation.None else PasswordVisualTransformation(),
                                        trailingIcon = {
                                            IconButton(onClick = { showTwoFa = !showTwoFa }) {
                                                Icon(
                                                    imageVector = if (showTwoFa) AppIcons.VisibilityOff else AppIcons.Visibility,
                                                    contentDescription = "Toggle 2FA password visibility"
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("two_fa_input")
                                    )
                                    Button(
                                        onClick = { viewModel.submitTwoFaPassword() },
                                        enabled = !state.isAuthBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("verify_2fa_button")
                                    ) {
                                        Text("Verify 2FA Password")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Target Bot & 5 Commands Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(AppIcons.SmartToy, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Target Bot & Commands", style = MaterialTheme.typography.titleMedium)
                        }

                        OutlinedTextField(
                            value = state.botUsername,
                            onValueChange = viewModel::updateBotUsername,
                            label = { Text("Bot Username (send only to this bot)") },
                            placeholder = { Text("@my_target_bot") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bot_username_input")
                        )

                        Text(
                            text = "5 Command Fields (sent in order; empty fields skipped)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        state.commands.forEachIndexed { idx, cmd ->
                            OutlinedTextField(
                                value = cmd,
                                onValueChange = { viewModel.updateCommand(idx, it) },
                                label = { Text("Command ${idx + 1}") },
                                placeholder = { Text(if (idx == 0) "/start" else "Optional command") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("command_${idx + 1}_input")
                            )
                        }
                    }
                }
            }

            // 3. Google Sheet Apps Script Card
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(AppIcons.TableChartFilled, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text("Google Sheet API", style = MaterialTheme.typography.titleMedium)
                            }
                            Surface(
                                color = statusColors.successContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Text("Encrypted", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.webAppUrl,
                            onValueChange = viewModel::updateWebAppUrl,
                            label = { Text("Apps Script Web App URL") },
                            placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("webapp_url_input")
                        )

                        OutlinedTextField(
                            value = state.secretKey,
                            onValueChange = viewModel::updateSecretKey,
                            label = { Text("Secret Key") },
                            singleLine = true,
                            visualTransformation = if (showSecretKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showSecretKey = !showSecretKey }) {
                                    Icon(
                                        imageVector = if (showSecretKey) AppIcons.VisibilityOff else AppIcons.Visibility,
                                        contentDescription = "Toggle Secret Key visibility"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("secret_key_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("First row is header", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Skips row 1 when sending and adjusts 1-based row numbering",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.firstRowIsHeader,
                                onCheckedChange = viewModel::updateFirstRowIsHeader,
                                modifier = Modifier.testTag("header_toggle_switch")
                            )
                        }
                    }
                }
            }

            // 4. Timing & Bot Reply Safety Card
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(AppIcons.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Timing & Bot Reply Safety", style = MaterialTheme.typography.titleMedium)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.messageDelaySec,
                                onValueChange = viewModel::updateMessageDelaySec,
                                label = { Text("Msg delay (s, min 1)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("message_delay_input")
                            )
                            OutlinedTextField(
                                value = state.rowWaitSec,
                                onValueChange = viewModel::updateRowWaitSec,
                                label = { Text("Row wait (s)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("row_wait_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Wait for bot reply per message", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Waits up to timeout for reply & pauses if bot reports error/cancel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.waitForBotReply,
                                onCheckedChange = viewModel::updateWaitForBotReply,
                                modifier = Modifier.testTag("wait_reply_switch")
                            )
                        }

                        if (state.waitForBotReply) {
                            OutlinedTextField(
                                value = state.botReplyTimeoutSec,
                                onValueChange = viewModel::updateBotReplyTimeoutSec,
                                label = { Text("Bot reply timeout (seconds)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bot_reply_timeout_input")
                            )
                            OutlinedTextField(
                                value = state.botErrorKeywords,
                                onValueChange = viewModel::updateBotErrorKeywords,
                                label = { Text("Pause if bot reply contains (comma-separated)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bot_error_keywords_input")
                            )
                        }
                    }
                }
            }

            // 5. Appearance & Background Reliability Card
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
                        Text("Theme & Background", style = MaterialTheme.typography.titleMedium)

                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = state.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = ThemeMode.entries.size
                                    ),
                                    modifier = Modifier.testTag("theme_${mode.name.lowercase()}_button")
                                ) {
                                    Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                                }
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_battery_exempt_button")
                        ) {
                            Icon(AppIcons.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request Battery Optimization Exemption")
                        }

                        if (remember { MiuiHelper.isXiaomiOrRedmi() }) {
                            Text(
                                text = "Redmi / Xiaomi MIUI Tip: Enable Autostart and set Battery Saver to \"No restrictions\" so background sending keeps running smoothly when screen is off.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { MiuiHelper.openAutostartSettings(context) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_miui_autostart_button")
                                ) {
                                    Text("MIUI Autostart")
                                }
                                OutlinedButton(
                                    onClick = { MiuiHelper.openMiuiBatterySaverSettings(context) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_miui_battery_button")
                                ) {
                                    Text("MIUI Battery")
                                }
                            }
                        }
                    }
                }
            }

            // 6. Save Settings Action & Banner
            item {
                if (state.saveBanner != null) {
                    Surface(
                        color = statusColors.successContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Text(state.saveBanner.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = { viewModel.saveAllSettings() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_settings_button")
                ) {
                    Icon(AppIcons.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save All Settings & Encrypt Keys")
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
