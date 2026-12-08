package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SettingsRepository
import com.example.data.telegram.TdLibClientManager
import com.example.domain.model.AppSettings
import com.example.domain.model.EncryptedSecrets
import com.example.domain.model.TelegramAuthState
import com.example.domain.model.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class SettingsUiState(
    val apiId: String = "",
    val apiHash: String = "",
    val phoneNumber: String = "",
    val otpCode: String = "",
    val twoFaPassword: String = "",
    val botUsername: String = "",
    val commands: List<String> = listOf("", "", "", "", ""),
    val webAppUrl: String = "",
    val secretKey: String = "",
    val firstRowIsHeader: Boolean = true,
    val messageDelaySec: String = "1.5",
    val rowWaitSec: String = "10",
    val waitForBotReply: Boolean = true,
    val botReplyTimeoutSec: String = "2.5",
    val botErrorKeywords: String = "error,cancel,cancelled,canceled,failed,invalid",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val authState: TelegramAuthState = TelegramAuthState.Initializing,
    val isAuthBusy: Boolean = false,
    val authStatusMessage: String? = null,
    val saveBanner: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val tdLibClientManager: TdLibClientManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val initial = settingsRepository.fullConfig.first()
            _uiState.update { state ->
                state.copy(
                    apiId = initial.secrets.apiId,
                    apiHash = initial.secrets.apiHash,
                    phoneNumber = initial.secrets.phoneNumber,
                    botUsername = initial.settings.botUsername,
                    commands = initial.settings.commands,
                    webAppUrl = initial.secrets.webAppUrl,
                    secretKey = initial.secrets.secretKey,
                    firstRowIsHeader = initial.settings.firstRowIsHeader,
                    messageDelaySec = formatSeconds(initial.settings.messageDelayMs),
                    rowWaitSec = (initial.settings.rowWaitMs / 1000L).toString(),
                    waitForBotReply = initial.settings.waitForBotReply,
                    botReplyTimeoutSec = formatSeconds(initial.settings.botReplyTimeoutMs),
                    botErrorKeywords = initial.settings.botErrorKeywords,
                    themeMode = initial.settings.themeMode
                )
            }
        }
        viewModelScope.launch {
            tdLibClientManager.authState.collect { auth ->
                _uiState.update { it.copy(authState = auth) }
            }
        }
    }

    fun updateApiId(value: String) = _uiState.update { it.copy(apiId = value, saveBanner = null) }
    fun updateApiHash(value: String) = _uiState.update { it.copy(apiHash = value, saveBanner = null) }
    fun updatePhoneNumber(value: String) = _uiState.update { it.copy(phoneNumber = value, saveBanner = null) }
    fun updateOtpCode(value: String) = _uiState.update { it.copy(otpCode = value, authStatusMessage = null) }
    fun updateTwoFaPassword(value: String) = _uiState.update { it.copy(twoFaPassword = value, authStatusMessage = null) }
    fun updateBotUsername(value: String) = _uiState.update { it.copy(botUsername = value, saveBanner = null) }
    fun updateCommand(index: Int, value: String) = _uiState.update { state ->
        val updated = state.commands.toMutableList().apply {
            if (index in indices) this[index] = value
        }
        state.copy(commands = updated, saveBanner = null)
    }
    fun updateWebAppUrl(value: String) = _uiState.update { it.copy(webAppUrl = value, saveBanner = null) }
    fun updateSecretKey(value: String) = _uiState.update { it.copy(secretKey = value, saveBanner = null) }
    fun updateFirstRowIsHeader(value: Boolean) = _uiState.update { it.copy(firstRowIsHeader = value, saveBanner = null) }
    fun updateMessageDelaySec(value: String) = _uiState.update { it.copy(messageDelaySec = value, saveBanner = null) }
    fun updateRowWaitSec(value: String) = _uiState.update { it.copy(rowWaitSec = value, saveBanner = null) }
    fun updateWaitForBotReply(value: Boolean) = _uiState.update { it.copy(waitForBotReply = value, saveBanner = null) }
    fun updateBotReplyTimeoutSec(value: String) = _uiState.update { it.copy(botReplyTimeoutSec = value, saveBanner = null) }
    fun updateBotErrorKeywords(value: String) = _uiState.update { it.copy(botErrorKeywords = value, saveBanner = null) }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            settingsRepository.saveThemeMode(mode)
        }
    }

    fun saveAllSettings() {
        val state = _uiState.value
        val parsedDelayMs = ((state.messageDelaySec.toDoubleOrNull() ?: 1.5) * 1000.0)
            .toLong()
            .coerceAtLeast(1000L)
        val parsedRowWaitMs = ((state.rowWaitSec.toDoubleOrNull() ?: 10.0) * 1000.0)
            .toLong()
            .coerceAtLeast(1000L)
        val parsedReplyTimeoutMs = ((state.botReplyTimeoutSec.toDoubleOrNull() ?: 5.0) * 1000.0)
            .toLong()
            .coerceIn(1000L, 30_000L)

        viewModelScope.launch {
            settingsRepository.saveSettings(
                AppSettings(
                    botUsername = state.botUsername.trim(),
                    commands = state.commands,
                    firstRowIsHeader = state.firstRowIsHeader,
                    messageDelayMs = parsedDelayMs,
                    rowWaitMs = parsedRowWaitMs,
                    waitForBotReply = state.waitForBotReply,
                    botReplyTimeoutMs = parsedReplyTimeoutMs,
                    botErrorKeywords = state.botErrorKeywords,
                    themeMode = state.themeMode
                )
            )
            settingsRepository.saveSecrets(
                EncryptedSecrets(
                    apiId = state.apiId.trim(),
                    apiHash = state.apiHash.trim(),
                    phoneNumber = state.phoneNumber.trim(),
                    webAppUrl = state.webAppUrl.trim(),
                    secretKey = state.secretKey.trim()
                )
            )
            _uiState.update {
                it.copy(
                    messageDelaySec = formatSeconds(parsedDelayMs),
                    rowWaitSec = (parsedRowWaitMs / 1000L).toString(),
                    botReplyTimeoutSec = formatSeconds(parsedReplyTimeoutMs),
                    saveBanner = "Settings saved & keys encrypted in Android Keystore."
                )
            }
        }
    }

    fun submitTdlibApiCredentials() {
        val state = _uiState.value
        val apiIdInt = state.apiId.trim().toIntOrNull()
        if (apiIdInt == null || apiIdInt <= 0 || state.apiHash.isBlank()) {
            _uiState.update { it.copy(authStatusMessage = "Enter valid Telegram api_id and api_hash.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authStatusMessage = null) }
            saveSecretsOnly()
            tdLibClientManager.submitTdlibParameters(apiIdInt, state.apiHash.trim())
                .onFailure { err ->
                    _uiState.update { it.copy(authStatusMessage = err.message ?: "TDLib initialization failed") }
                }
            _uiState.update { it.copy(isAuthBusy = false) }
        }
    }

    fun submitPhoneNumber() {
        val phone = _uiState.value.phoneNumber.trim()
        if (phone.isEmpty()) {
            _uiState.update { it.copy(authStatusMessage = "Enter phone number in international format (e.g. +15551234567).") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authStatusMessage = null) }
            saveSecretsOnly()
            tdLibClientManager.submitPhoneNumber(phone)
                .onFailure { err ->
                    _uiState.update { it.copy(authStatusMessage = err.message ?: "Phone submission failed") }
                }
            _uiState.update { it.copy(isAuthBusy = false) }
        }
    }

    fun submitOtpCode() {
        val code = _uiState.value.otpCode.trim()
        if (code.isEmpty()) {
            _uiState.update { it.copy(authStatusMessage = "Enter the verification code sent to your Telegram.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authStatusMessage = null) }
            tdLibClientManager.submitOtpCode(code)
                .onSuccess {
                    _uiState.update { it.copy(otpCode = "") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authStatusMessage = err.message ?: "Invalid OTP code") }
                }
            _uiState.update { it.copy(isAuthBusy = false) }
        }
    }

    fun submitTwoFaPassword() {
        val password = _uiState.value.twoFaPassword
        if (password.isEmpty()) {
            _uiState.update { it.copy(authStatusMessage = "Enter your Telegram 2FA cloud password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authStatusMessage = null) }
            tdLibClientManager.submitPassword(password)
                .onSuccess {
                    _uiState.update { it.copy(twoFaPassword = "") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(authStatusMessage = err.message ?: "Invalid 2FA password") }
                }
            _uiState.update { it.copy(isAuthBusy = false) }
        }
    }

    fun logOutTelegram() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthBusy = true, authStatusMessage = null) }
            tdLibClientManager.logOut()
                .onFailure { err ->
                    _uiState.update { it.copy(authStatusMessage = err.message ?: "Logout failed") }
                }
            _uiState.update { it.copy(isAuthBusy = false) }
        }
    }

    private suspend fun saveSecretsOnly() {
        val state = _uiState.value
        settingsRepository.saveSecrets(
            EncryptedSecrets(
                apiId = state.apiId.trim(),
                apiHash = state.apiHash.trim(),
                phoneNumber = state.phoneNumber.trim(),
                webAppUrl = state.webAppUrl.trim(),
                secretKey = state.secretKey.trim()
            )
        )
    }

    private fun formatSeconds(ms: Long): String {
        val sec = ms / 1000.0
        return if (sec % 1.0 == 0.0) sec.toInt().toString() else String.format(Locale.US, "%.1f", sec)
    }
}
