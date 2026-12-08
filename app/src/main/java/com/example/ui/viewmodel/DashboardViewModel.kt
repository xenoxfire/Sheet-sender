package com.example.ui.viewmodel

import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.network.NetworkMonitor
import com.example.data.repository.LogHistoryRepository
import com.example.data.repository.ProgressRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SheetRepository
import com.example.data.telegram.TdLibClientManager
import com.example.domain.engine.SheetSenderEngine
import com.example.domain.model.ExecutionLog
import com.example.domain.model.FullConfig
import com.example.domain.model.InterruptedRowAction
import com.example.domain.model.SenderProgress
import com.example.domain.model.SheetCheckResult
import com.example.domain.model.TelegramAuthState
import com.example.domain.model.ThemeMode
import com.example.service.SheetSenderService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val config: FullConfig = FullConfig(),
    val authState: TelegramAuthState = TelegramAuthState.Initializing,
    val progress: SenderProgress = SenderProgress(),
    val lastCheck: SheetCheckResult? = null,
    val isOnline: Boolean = true,
    val recentLogs: List<ExecutionLog> = emptyList(),
    val isCheckingSheet: Boolean = false,
    val checkError: String? = null,
    val isBatteryOptimizationIgnored: Boolean = false
)

@HiltViewModel
class MainAppViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    engine: SheetSenderEngine
) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = settingsRepository.fullConfig
        .map { it.settings.themeMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val isRunning: StateFlow<Boolean> = engine.progress
        .map { it.isActive }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val sheetRepository: SheetRepository,
    private val progressRepository: ProgressRepository,
    private val logHistoryRepository: LogHistoryRepository,
    private val tdLibClientManager: TdLibClientManager,
    private val networkMonitor: NetworkMonitor,
    private val engine: SheetSenderEngine
) : ViewModel() {

    private val isCheckingSheet = MutableStateFlow(false)
    private val checkError = MutableStateFlow<String?>(null)
    private val batteryIgnored = MutableStateFlow(readBatteryOptimizationIgnored())

    private val baseFlow = combine(
        settingsRepository.fullConfig,
        tdLibClientManager.authState,
        engine.progress,
        sheetRepository.lastCheckResult,
        networkMonitor.isOnline
    ) { config, auth, progress, sheet, online ->
        DashboardBase(config, auth, progress, sheet, online)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        baseFlow,
        logHistoryRepository.recentLogs,
        isCheckingSheet,
        checkError,
        batteryIgnored
    ) { base, logs, checking, err, batteryOk ->
        DashboardUiState(
            config = base.config,
            authState = base.auth,
            progress = base.progress,
            lastCheck = base.sheet,
            isOnline = base.online,
            recentLogs = logs.take(12),
            isCheckingSheet = checking,
            checkError = err,
            isBatteryOptimizationIgnored = batteryOk
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState(
            isBatteryOptimizationIgnored = readBatteryOptimizationIgnored()
        )
    )

    private data class DashboardBase(
        val config: FullConfig,
        val auth: TelegramAuthState,
        val progress: SenderProgress,
        val sheet: SheetCheckResult?,
        val online: Boolean
    )

    fun refreshBatteryStatus() {
        batteryIgnored.value = readBatteryOptimizationIgnored()
    }

    fun startBatch() {
        SheetSenderService.startRun(context, testSingleRow = false)
    }

    fun startTestSingleRow() {
        SheetSenderService.startRun(context, testSingleRow = true)
    }

    fun pauseRun() {
        SheetSenderService.sendAction(context, SheetSenderService.ACTION_PAUSE)
    }

    fun resumeRun() {
        SheetSenderService.sendAction(context, SheetSenderService.ACTION_RESUME)
    }

    fun stopRun() {
        SheetSenderService.sendAction(context, SheetSenderService.ACTION_STOP)
    }

    fun resolveInterruptedRow(action: InterruptedRowAction) {
        engine.submitInterruptedRowDecision(action)
    }

    fun retryPendingDone() {
        engine.retryPendingDone()
    }

    fun skipPendingDone() {
        engine.skipPendingDone()
    }

    fun quickCheckSheet() {
        viewModelScope.launch {
            isCheckingSheet.value = true
            checkError.value = null
            val config = settingsRepository.getCurrentConfig()
            if (!config.isSheetConfigured) {
                checkError.value = "Set Apps Script Web App URL & Secret Key in Settings first."
                isCheckingSheet.value = false
                return@launch
            }
            sheetRepository.checkSheet(
                webAppUrl = config.secrets.webAppUrl,
                secretKey = config.secrets.secretKey,
                firstRowIsHeader = config.settings.firstRowIsHeader
            ).onFailure {
                checkError.value = it.message ?: "Failed to fetch sheet"
            }
            isCheckingSheet.value = false
        }
    }

    fun resetCheckpoints() {
        viewModelScope.launch {
            progressRepository.clearAllCheckpoints()
        }
    }

    private fun readBatteryOptimizationIgnored(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }
}
