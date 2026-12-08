package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SheetRepository
import com.example.domain.model.SheetCheckResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SheetFilterMode {
    ALL,
    PENDING,
    DONE,
    EMPTY_CELLS
}

data class SheetCheckUiState(
    val checkResult: SheetCheckResult? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val filterMode: SheetFilterMode = SheetFilterMode.ALL,
    val isSheetConfigured: Boolean = false,
    val firstRowIsHeader: Boolean = true
)

@HiltViewModel
class SheetCheckViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val sheetRepository: SheetRepository
) : ViewModel() {

    private val isLoading = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)
    private val filterMode = MutableStateFlow(SheetFilterMode.ALL)

    val uiState: StateFlow<SheetCheckUiState> = combine(
        sheetRepository.lastCheckResult,
        isLoading,
        errorMessage,
        filterMode,
        settingsRepository.fullConfig
    ) { result, loading, error, filter, config ->
        SheetCheckUiState(
            checkResult = result,
            isLoading = loading,
            errorMessage = error,
            filterMode = filter,
            isSheetConfigured = config.isSheetConfigured,
            firstRowIsHeader = config.settings.firstRowIsHeader
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SheetCheckUiState()
    )

    fun setFilter(mode: SheetFilterMode) {
        filterMode.value = mode
    }

    fun checkSheet() {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            val config = settingsRepository.getCurrentConfig()
            if (!config.isSheetConfigured) {
                errorMessage.value = "Configure Apps Script Web App URL & Secret Key in Settings first."
                isLoading.value = false
                return@launch
            }
            sheetRepository.checkSheet(
                webAppUrl = config.secrets.webAppUrl,
                secretKey = config.secrets.secretKey,
                firstRowIsHeader = config.settings.firstRowIsHeader
            ).onFailure {
                errorMessage.value = it.message ?: "Failed to check Google Sheet."
            }
            isLoading.value = false
        }
    }
}
