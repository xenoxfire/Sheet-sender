package com.example.data.repository

import com.example.data.local.SettingsDataStore
import com.example.data.local.db.ExecutionLogDao
import com.example.data.local.db.ExecutionLogEntity
import com.example.data.local.db.RowCheckpointStatus
import com.example.data.local.db.RowProgressDao
import com.example.data.local.db.RowProgressEntity
import com.example.data.local.db.RunHistoryDao
import com.example.data.local.db.RunHistoryEntity
import com.example.data.remote.SheetApiService
import com.example.domain.model.AppSettings
import com.example.domain.model.EncryptedSecrets
import com.example.domain.model.ExecutionLog
import com.example.domain.model.FullConfig
import com.example.domain.model.LogLevel
import com.example.domain.model.RunHistory
import com.example.domain.model.SheetCheckResult
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: SettingsDataStore
) {
    val fullConfig: Flow<FullConfig> = dataStore.fullConfigFlow

    suspend fun getCurrentConfig(): FullConfig = dataStore.fullConfigFlow.first()

    suspend fun saveSettings(settings: AppSettings) = dataStore.saveSettings(settings)

    suspend fun saveSecrets(secrets: EncryptedSecrets) = dataStore.saveSecrets(secrets)

    suspend fun saveThemeMode(themeMode: ThemeMode) = dataStore.saveThemeMode(themeMode)
}

@Singleton
class SheetRepository @Inject constructor(
    private val sheetApiService: SheetApiService
) {
    private val _lastCheckResult = MutableStateFlow<SheetCheckResult?>(null)
    val lastCheckResult: StateFlow<SheetCheckResult?> = _lastCheckResult.asStateFlow()

    suspend fun checkSheet(
        webAppUrl: String,
        secretKey: String,
        firstRowIsHeader: Boolean
    ): Result<SheetCheckResult> {
        val result = sheetApiService.fetchSheetRows(webAppUrl, secretKey, firstRowIsHeader)
        result.onSuccess { _lastCheckResult.value = it }
        return result
    }

    suspend fun markRowDone(
        webAppUrl: String,
        secretKey: String,
        sheetRowNumber: Int
    ): Result<Unit> {
        val result = sheetApiService.markRowDone(webAppUrl, secretKey, sheetRowNumber)
        result.onSuccess {
            val current = _lastCheckResult.value ?: return@onSuccess
            val updatedRows = current.rows.map { row ->
                if (row.sheetRowNumber == sheetRowNumber) row.copy(colE = "✅ Done") else row
            }
            _lastCheckResult.value = current.copy(
                rows = updatedRows,
                pendingCount = updatedRows.count { !it.isDone },
                doneCount = updatedRows.count { it.isDone }
            )
        }
        return result
    }
}

@Singleton
class ProgressRepository @Inject constructor(
    private val rowProgressDao: RowProgressDao,
    private val json: Json
) {
    val allProgress: Flow<List<RowProgressEntity>> = rowProgressDao.observeAllProgress()

    suspend fun getRowProgress(sheetRowNumber: Int): RowProgressEntity? =
        rowProgressDao.getByRowNumber(sheetRowNumber)

    suspend fun getUnfinishedRows(): List<RowProgressEntity> =
        rowProgressDao.getUnfinishedRows()

    suspend fun getFirstInterruptedRow(): RowProgressEntity? =
        rowProgressDao.getFirstByStatus(RowCheckpointStatus.IN_PROGRESS)

    suspend fun getAllPendingDoneRows(): List<RowProgressEntity> =
        rowProgressDao.getAllByStatus(RowCheckpointStatus.MESSAGES_SENT_PENDING_DONE)

    suspend fun deleteRowProgress(sheetRowNumber: Int) =
        rowProgressDao.deleteByRowNumber(sheetRowNumber)

    suspend fun startOrUpdateRow(
        sheetRowNumber: Int,
        contentHash: String,
        runId: String,
        payloads: List<String>,
        completedStepIndex: Int,
        status: String,
        lastError: String? = null
    ) {
        rowProgressDao.upsert(
            RowProgressEntity(
                sheetRowNumber = sheetRowNumber,
                contentHash = contentHash,
                runId = runId,
                totalSteps = payloads.size,
                completedStepIndex = completedStepIndex,
                payloadsJson = json.encodeToString(payloads),
                status = status,
                lastError = lastError,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markStepCompleted(sheetRowNumber: Int, stepIndex: Int) {
        val existing = rowProgressDao.getByRowNumber(sheetRowNumber) ?: return
        rowProgressDao.upsert(
            existing.copy(
                completedStepIndex = maxOf(existing.completedStepIndex, stepIndex),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markMessagesSentPendingDone(sheetRowNumber: Int, lastError: String? = null) {
        val existing = rowProgressDao.getByRowNumber(sheetRowNumber) ?: return
        rowProgressDao.upsert(
            existing.copy(
                status = RowCheckpointStatus.MESSAGES_SENT_PENDING_DONE,
                lastError = lastError,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markDone(sheetRowNumber: Int) {
        val existing = rowProgressDao.getByRowNumber(sheetRowNumber) ?: return
        rowProgressDao.upsert(
            existing.copy(
                status = RowCheckpointStatus.DONE,
                lastError = null,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun markSkipped(sheetRowNumber: Int, reason: String) {
        val existing = rowProgressDao.getByRowNumber(sheetRowNumber) ?: return
        rowProgressDao.upsert(
            existing.copy(
                status = RowCheckpointStatus.SKIPPED,
                lastError = reason,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun resetRowForRestart(sheetRowNumber: Int) {
        val existing = rowProgressDao.getByRowNumber(sheetRowNumber) ?: return
        rowProgressDao.upsert(
            existing.copy(
                completedStepIndex = -1,
                status = RowCheckpointStatus.IN_PROGRESS,
                lastError = null,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAllCheckpoints() = rowProgressDao.clearAll()

    fun decodePayloads(payloadsJson: String): List<String> =
        runCatching { json.decodeFromString<List<String>>(payloadsJson) }.getOrDefault(emptyList())
}

@Singleton
class LogHistoryRepository @Inject constructor(
    private val executionLogDao: ExecutionLogDao,
    private val runHistoryDao: RunHistoryDao
) {
    val recentLogs: Flow<List<ExecutionLog>> = executionLogDao.observeRecentLogs().map { list ->
        list.map { entity ->
            ExecutionLog(
                id = entity.id,
                timestampMillis = entity.timestampMillis,
                level = runCatching { LogLevel.valueOf(entity.level) }.getOrDefault(LogLevel.INFO),
                rowNumber = entity.rowNumber,
                message = entity.message
            )
        }
    }

    val runHistory: Flow<List<RunHistory>> = runHistoryDao.observeHistory().map { list ->
        list.map { entity ->
            RunHistory(
                id = entity.id,
                runId = entity.runId,
                startedAtMillis = entity.startedAtMillis,
                finishedAtMillis = entity.finishedAtMillis,
                isTestRun = entity.isTestRun,
                totalTargetRows = entity.totalTargetRows,
                rowsCompleted = entity.rowsCompleted,
                rowsSkipped = entity.rowsSkipped,
                finalStatus = entity.finalStatus,
                summaryMessage = entity.summaryMessage
            )
        }
    }

    suspend fun log(level: LogLevel, message: String, rowNumber: Int? = null) {
        executionLogDao.insert(
            ExecutionLogEntity(
                timestampMillis = System.currentTimeMillis(),
                level = level.name,
                rowNumber = rowNumber,
                message = message
            )
        )
        executionLogDao.trimOldLogs()
    }

    suspend fun recordRunHistory(history: RunHistory) {
        runHistoryDao.insert(
            RunHistoryEntity(
                runId = history.runId,
                startedAtMillis = history.startedAtMillis,
                finishedAtMillis = history.finishedAtMillis,
                isTestRun = history.isTestRun,
                totalTargetRows = history.totalTargetRows,
                rowsCompleted = history.rowsCompleted,
                rowsSkipped = history.rowsSkipped,
                finalStatus = history.finalStatus,
                summaryMessage = history.summaryMessage
            )
        )
    }

    suspend fun clearLogs() = executionLogDao.clearAll()

    suspend fun clearHistory() = runHistoryDao.clearAll()
}
