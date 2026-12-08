package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.LogHistoryRepository
import com.example.domain.model.ExecutionLog
import com.example.domain.model.LogLevel
import com.example.domain.model.RunHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LogsHistoryUiState(
    val logs: List<ExecutionLog> = emptyList(),
    val selectedLevel: LogLevel? = null,
    val history: List<RunHistory> = emptyList()
)

@HiltViewModel
class LogsHistoryViewModel @Inject constructor(
    private val logHistoryRepository: LogHistoryRepository
) : ViewModel() {

    private val selectedLevel = MutableStateFlow<LogLevel?>(null)

    val uiState: StateFlow<LogsHistoryUiState> = combine(
        logHistoryRepository.recentLogs,
        selectedLevel,
        logHistoryRepository.runHistory
    ) { logs, level, history ->
        val filtered = if (level == null) logs else logs.filter { it.level == level }
        LogsHistoryUiState(
            logs = filtered,
            selectedLevel = level,
            history = history
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LogsHistoryUiState()
    )

    fun setLevelFilter(level: LogLevel?) {
        selectedLevel.value = level
    }

    fun clearLogs() {
        viewModelScope.launch {
            logHistoryRepository.clearLogs()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            logHistoryRepository.clearHistory()
        }
    }
}
