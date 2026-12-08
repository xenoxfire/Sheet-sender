package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

object RowCheckpointStatus {
    const val IN_PROGRESS = "IN_PROGRESS"
    const val MESSAGES_SENT_PENDING_DONE = "MESSAGES_SENT_PENDING_DONE"
    const val DONE = "DONE"
    const val SKIPPED = "SKIPPED"
}

@Entity(tableName = "row_progress")
data class RowProgressEntity(
    @PrimaryKey
    val sheetRowNumber: Int,
    val contentHash: String,
    val runId: String,
    val totalSteps: Int,
    val completedStepIndex: Int,
    val payloadsJson: String,
    val status: String,
    val lastError: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestampMillis: Long,
    val level: String,
    val rowNumber: Int?,
    val message: String
)

@Entity(tableName = "run_history")
data class RunHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val runId: String,
    val startedAtMillis: Long,
    val finishedAtMillis: Long,
    val isTestRun: Boolean,
    val totalTargetRows: Int,
    val rowsCompleted: Int,
    val rowsSkipped: Int,
    val finalStatus: String,
    val summaryMessage: String
)
