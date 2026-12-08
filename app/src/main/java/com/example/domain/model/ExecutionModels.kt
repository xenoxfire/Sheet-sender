package com.example.domain.model

sealed interface TelegramAuthState {
    data object Initializing : TelegramAuthState
    data object WaitTdlibParameters : TelegramAuthState
    data object WaitPhoneNumber : TelegramAuthState
    data class WaitCode(
        val deliveryDescription: String = "Verification code sent to your Telegram app or SMS"
    ) : TelegramAuthState
    data class WaitPassword(
        val passwordHint: String = ""
    ) : TelegramAuthState
    data class Ready(
        val userId: Long,
        val displayName: String,
        val username: String?,
        val phoneNumber: String?
    ) : TelegramAuthState
    data object LoggingOut : TelegramAuthState
    data object Closed : TelegramAuthState
    data class Error(val message: String) : TelegramAuthState

    val isReady: Boolean
        get() = this is Ready
}

enum class RunStatus {
    IDLE,
    RUNNING,
    PAUSED,
    WAITING_FLOOD,
    WAITING_NO_INTERNET,
    BOT_ERROR_PAUSED,
    INTERRUPTED_PROMPT,
    DONE_WRITE_FAILED_PAUSED,
    COMPLETED,
    STOPPED,
    ERROR
}

enum class InterruptedRowAction {
    CONTINUE_REMAINING,
    RESTART_ROW,
    SKIP_ROW
}

data class InterruptedRowPrompt(
    val sheetRowNumber: Int,
    val completedMessages: Int,
    val totalMessages: Int,
    val lastSentPreview: String
)

data class RowSkipNotice(
    val id: Long,
    val sheetRowNumber: Int,
    val message: String
)

data class SenderProgress(
    val runId: String = "",
    val status: RunStatus = RunStatus.IDLE,
    val isTestSingleRow: Boolean = false,
    val currentSheetRowNumber: Int = 0,
    val currentRowIndex: Int = 0,
    val totalTargetRows: Int = 0,
    val currentStepIndex: Int = 0,
    val totalStepsForRow: Int = 0,
    val currentStepLabel: String = "",
    val countdownSeconds: Int = 0,
    val floodWaitSeconds: Int = 0,
    val statusDetail: String = "Ready to start",
    val alertMessage: String? = null,
    val lastRowSkipNotice: RowSkipNotice? = null,
    val interruptedPrompt: InterruptedRowPrompt? = null,
    val pendingDoneRetryRow: Int? = null,
    val rowsCompletedInRun: Int = 0,
    val rowsSkippedInRun: Int = 0,
    val startedAtMillis: Long = 0L
) {
    val isActive: Boolean
        get() = status == RunStatus.RUNNING ||
            status == RunStatus.PAUSED ||
            status == RunStatus.WAITING_FLOOD ||
            status == RunStatus.WAITING_NO_INTERNET ||
            status == RunStatus.BOT_ERROR_PAUSED ||
            status == RunStatus.INTERRUPTED_PROMPT ||
            status == RunStatus.DONE_WRITE_FAILED_PAUSED

    val isRunningOrWaiting: Boolean
        get() = status == RunStatus.RUNNING || status == RunStatus.WAITING_FLOOD
}

enum class LogLevel {
    INFO,
    SENT,
    REPLY,
    WARN,
    ERROR,
    SUCCESS
}

data class ExecutionLog(
    val id: Long = 0L,
    val timestampMillis: Long,
    val level: LogLevel,
    val rowNumber: Int?,
    val message: String
)

data class RunHistory(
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
