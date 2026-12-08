package com.example.domain.engine

import com.example.data.local.db.RowCheckpointStatus
import com.example.data.network.NetworkMonitor
import com.example.data.repository.LogHistoryRepository
import com.example.data.repository.ProgressRepository
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SheetRepository
import com.example.data.telegram.IncomingBotMessage
import com.example.data.telegram.SendMessageOutcome
import com.example.data.telegram.TdLibClientManager
import com.example.di.ApplicationScope
import com.example.domain.model.FullConfig
import com.example.domain.model.InterruptedRowAction
import com.example.domain.model.InterruptedRowPrompt
import com.example.domain.model.LogLevel
import com.example.domain.model.RowSkipNotice
import com.example.domain.model.RunHistory
import com.example.domain.model.RunStatus
import com.example.domain.model.SenderProgress
import com.example.domain.model.SheetCheckResult
import com.example.domain.model.SheetRow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SheetSenderEngine @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val sheetRepository: SheetRepository,
    private val progressRepository: ProgressRepository,
    private val logHistoryRepository: LogHistoryRepository,
    private val tdLibClientManager: TdLibClientManager,
    private val networkMonitor: NetworkMonitor,
    @ApplicationScope private val appScope: CoroutineScope
) {
    private val _progress = MutableStateFlow(SenderProgress())
    val progress: StateFlow<SenderProgress> = _progress.asStateFlow()

    private var runJob: Job? = null

    @Volatile
    private var isPausedFlag = false

    @Volatile
    private var resumeDeferred: CompletableDeferred<Unit>? = null

    @Volatile
    private var interruptedActionDeferred: CompletableDeferred<InterruptedRowAction>? = null

    @Volatile
    private var retryDoneDeferred: CompletableDeferred<Boolean>? = null

    private data class StepPayload(
        val label: String,
        val text: String
    )

    init {
        appScope.launch {
            networkMonitor.isOnline.collect { online ->
                val current = _progress.value
                if (!online && current.isRunningOrWaiting) {
                    pauseInternal(
                        status = RunStatus.WAITING_NO_INTERNET,
                        detail = "No internet connection — paused",
                        alert = "Internet connection lost. Reconnect and tap Resume."
                    )
                    logHistoryRepository.log(
                        LogLevel.WARN,
                        "No internet connection detected — paused automatically.",
                        current.currentSheetRowNumber.takeIf { it > 0 }
                    )
                }
            }
        }
    }

    fun start(testSingleRow: Boolean) {
        if (runJob?.isActive == true) return
        isPausedFlag = false
        resumeDeferred = null
        interruptedActionDeferred = null
        retryDoneDeferred = null

        runJob = appScope.launch {
            executeRun(testSingleRow = testSingleRow)
        }
    }

    fun pause() {
        val current = _progress.value
        if (!current.isActive || current.status == RunStatus.PAUSED) return
        pauseInternal(
            status = RunStatus.PAUSED,
            detail = "Paused by user",
            alert = null
        )
        appScope.launch {
            logHistoryRepository.log(
                LogLevel.INFO,
                "Execution paused by user.",
                current.currentSheetRowNumber.takeIf { it > 0 }
            )
        }
    }

    fun resume() {
        val current = _progress.value
        if (!current.isActive) return
        if (!networkMonitor.checkCurrentConnectivity()) {
            _progress.update {
                it.copy(
                    status = RunStatus.WAITING_NO_INTERNET,
                    statusDetail = "Still offline — waiting for internet",
                    alertMessage = "Connect to the internet before resuming."
                )
            }
            return
        }
        isPausedFlag = false
        _progress.update {
            it.copy(
                status = RunStatus.RUNNING,
                statusDetail = "Resuming Row ${it.currentSheetRowNumber}...",
                alertMessage = null
            )
        }
        resumeDeferred?.complete(Unit)
        resumeDeferred = null
        appScope.launch {
            logHistoryRepository.log(
                LogLevel.INFO,
                "Execution resumed.",
                current.currentSheetRowNumber.takeIf { it > 0 }
            )
        }
    }

    fun stop() {
        val current = _progress.value
        if (!current.isActive && runJob?.isActive != true) return
        isPausedFlag = false
        resumeDeferred?.cancel()
        interruptedActionDeferred?.cancel()
        retryDoneDeferred?.cancel()
        runJob?.cancel()
        runJob = null

        _progress.update {
            it.copy(
                status = RunStatus.STOPPED,
                statusDetail = "Stopped by user",
                countdownSeconds = 0,
                floodWaitSeconds = 0,
                interruptedPrompt = null,
                pendingDoneRetryRow = null
            )
        }
        appScope.launch {
            logHistoryRepository.log(
                LogLevel.WARN,
                "Execution stopped by user.",
                current.currentSheetRowNumber.takeIf { it > 0 }
            )
            if (current.runId.isNotBlank()) {
                logHistoryRepository.recordRunHistory(
                    RunHistory(
                        runId = current.runId,
                        startedAtMillis = current.startedAtMillis,
                        finishedAtMillis = System.currentTimeMillis(),
                        isTestRun = current.isTestSingleRow,
                        totalTargetRows = current.totalTargetRows,
                        rowsCompleted = current.rowsCompletedInRun,
                        rowsSkipped = current.rowsSkippedInRun,
                        finalStatus = "STOPPED",
                        summaryMessage = "Stopped after ${current.rowsCompletedInRun} row(s)"
                    )
                )
            }
        }
    }

    fun submitInterruptedRowDecision(action: InterruptedRowAction) {
        interruptedActionDeferred?.complete(action)
    }

    fun retryPendingDone() {
        retryDoneDeferred?.complete(true)
    }

    fun skipPendingDone() {
        retryDoneDeferred?.complete(false)
    }

    private fun pauseInternal(status: RunStatus, detail: String, alert: String?) {
        isPausedFlag = true
        if (resumeDeferred == null || resumeDeferred?.isCompleted == true) {
            resumeDeferred = CompletableDeferred()
        }
        _progress.update {
            it.copy(
                status = status,
                statusDetail = detail,
                alertMessage = alert ?: it.alertMessage
            )
        }
    }

    private suspend fun awaitReadyToProceed() {
        if (!networkMonitor.checkCurrentConnectivity() && !isPausedFlag) {
            pauseInternal(
                status = RunStatus.WAITING_NO_INTERNET,
                detail = "No internet connection — paused",
                alert = "Internet connection unavailable. Reconnect and tap Resume."
            )
            logHistoryRepository.log(LogLevel.WARN, "No internet connection — paused.")
        }
        while (isPausedFlag) {
            val gate = resumeDeferred ?: CompletableDeferred<Unit>().also { resumeDeferred = it }
            gate.await()
        }
    }

    private suspend fun executeRun(testSingleRow: Boolean) {
        val runId = UUID.randomUUID().toString().take(8)
        val startedAt = System.currentTimeMillis()
        var completedCount = 0
        var skippedCount = 0
        var totalTargets = 0

        try {
            _progress.value = SenderProgress(
                runId = runId,
                status = RunStatus.RUNNING,
                isTestSingleRow = testSingleRow,
                statusDetail = "Validating configuration & Telegram session...",
                startedAtMillis = startedAt
            )

            val config = settingsRepository.getCurrentConfig()
            validatePreconditions(config)

            val botInfo = tdLibClientManager.resolveBotChat(config.settings.botUsername)
                .getOrElse { err ->
                    throw IllegalStateException("Bot validation failed: ${err.message}")
                }
            logHistoryRepository.log(
                LogLevel.INFO,
                "Target bot verified: @${botInfo.username} (chatId=${botInfo.chatId})"
            )

            // Fetch latest sheet rows first (Column E is the main check)
            _progress.update { it.copy(statusDetail = "Fetching pending rows from Google Sheet...") }
            val sheetCheck = sheetRepository.checkSheet(
                webAppUrl = config.secrets.webAppUrl,
                secretKey = config.secrets.secretKey,
                firstRowIsHeader = config.settings.firstRowIsHeader
            ).getOrElse { err ->
                throw IllegalStateException("Failed to fetch Google Sheet: ${err.message}")
            }

            // Recover any rows whose messages were already confirmed sent (matching row# + A-D hash and E still empty)
            handlePendingDoneRecovery(config, sheetCheck)

            // Re-read sheet rows after recovery updates cached state; Column E empty is the main check
            val latestSheet = sheetRepository.lastCheckResult.value ?: sheetCheck
            val pendingRows = latestSheet.rows.filter { !it.isDone }

            if (pendingRows.isEmpty()) {
                logHistoryRepository.log(LogLevel.SUCCESS, "No pending rows found. All rows already marked Done.")
                _progress.update {
                    it.copy(
                        status = RunStatus.COMPLETED,
                        statusDetail = "All tasks completed",
                        totalTargetRows = 0
                    )
                }
                logHistoryRepository.recordRunHistory(
                    RunHistory(
                        runId = runId,
                        startedAtMillis = startedAt,
                        finishedAtMillis = System.currentTimeMillis(),
                        isTestRun = testSingleRow,
                        totalTargetRows = 0,
                        rowsCompleted = 0,
                        rowsSkipped = 0,
                        finalStatus = "COMPLETED",
                        summaryMessage = "No pending rows in sheet"
                    )
                )
                return
            }

            val targetRows = if (testSingleRow) pendingRows.take(1) else pendingRows
            totalTargets = targetRows.size
            _progress.update { it.copy(totalTargetRows = totalTargets) }

            logHistoryRepository.log(
                LogLevel.INFO,
                if (testSingleRow) {
                    "Starting Test 1 Row on Sheet Row ${targetRows.first().sheetRowNumber}"
                } else {
                    "Starting batch send for $totalTargets pending row(s) to @${botInfo.username}"
                }
            )

            for ((rowIdx, row) in targetRows.withIndex()) {
                awaitReadyToProceed()

                // Requirement: If any of A-D is empty, do not send that row at all; log it and notify user.
                if (row.hasEmptyCells) {
                    val missingCols = row.emptyDataColumns.joinToString(", ")
                    val skipMsg = "Row ${row.sheetRowNumber} not sent — empty cell(s) in column(s): $missingCols"
                    logHistoryRepository.log(LogLevel.WARN, skipMsg, row.sheetRowNumber)
                    skippedCount++
                    _progress.update {
                        it.copy(
                            currentSheetRowNumber = row.sheetRowNumber,
                            currentRowIndex = rowIdx + 1,
                            rowsSkippedInRun = skippedCount,
                            statusDetail = skipMsg,
                            lastRowSkipNotice = RowSkipNotice(
                                id = System.nanoTime(),
                                sheetRowNumber = row.sheetRowNumber,
                                message = skipMsg
                            )
                        )
                    }
                    continue
                }

                val rowHash = row.contentHash()
                val stepList = buildStepsForRow(row, config)

                // Identify finished/interrupted rows by (sheetRowNumber AND A-D contentHash).
                // If A-D changed in the same row, treat it as new data and ignore stale checkpoint!
                val existingCheckpoint = progressRepository.getRowProgress(row.sheetRowNumber)
                val matchingCheckpoint = existingCheckpoint?.takeIf { it.contentHash == rowHash }

                if (existingCheckpoint != null && matchingCheckpoint == null) {
                    logHistoryRepository.log(
                        LogLevel.INFO,
                        "Row ${row.sheetRowNumber} has new A-D data (hash changed) — sending fresh.",
                        row.sheetRowNumber
                    )
                    progressRepository.deleteRowProgress(row.sheetRowNumber)
                }

                if (matchingCheckpoint != null && matchingCheckpoint.status == RowCheckpointStatus.DONE) {
                    logHistoryRepository.log(
                        LogLevel.WARN,
                        "Row ${row.sheetRowNumber} (matching A-D hash) already marked DONE locally — skipping duplicate send.",
                        row.sheetRowNumber
                    )
                    skippedCount++
                    _progress.update { it.copy(rowsSkippedInRun = skippedCount) }
                    continue
                }

                var startStepIndex = 0
                if (matchingCheckpoint != null && matchingCheckpoint.status == RowCheckpointStatus.IN_PROGRESS) {
                    val decoded = progressRepository.decodePayloads(matchingCheckpoint.payloadsJson)
                    val completedMsgCount = (matchingCheckpoint.completedStepIndex + 1).coerceAtLeast(0)
                    val lastPreview = decoded.getOrElse(matchingCheckpoint.completedStepIndex) { "None" }

                    val action = askUserAboutInterruptedRow(
                        InterruptedRowPrompt(
                            sheetRowNumber = row.sheetRowNumber,
                            completedMessages = completedMsgCount,
                            totalMessages = matchingCheckpoint.totalSteps.coerceAtLeast(stepList.size),
                            lastSentPreview = lastPreview.take(60)
                        )
                    )

                    when (action) {
                        InterruptedRowAction.CONTINUE_REMAINING -> {
                            startStepIndex = (matchingCheckpoint.completedStepIndex + 1).coerceAtLeast(0)
                            logHistoryRepository.log(
                                LogLevel.INFO,
                                "Continuing interrupted Row ${row.sheetRowNumber} from step ${startStepIndex + 1}/${stepList.size}.",
                                row.sheetRowNumber
                            )
                        }
                        InterruptedRowAction.RESTART_ROW -> {
                            progressRepository.resetRowForRestart(row.sheetRowNumber)
                            startStepIndex = 0
                            logHistoryRepository.log(
                                LogLevel.INFO,
                                "Restarting interrupted Row ${row.sheetRowNumber} from step 1.",
                                row.sheetRowNumber
                            )
                        }
                        InterruptedRowAction.SKIP_ROW -> {
                            progressRepository.markSkipped(row.sheetRowNumber, "Skipped by user after interruption")
                            skippedCount++
                            _progress.update { it.copy(rowsSkippedInRun = skippedCount) }
                            logHistoryRepository.log(
                                LogLevel.WARN,
                                "Skipped interrupted Row ${row.sheetRowNumber}.",
                                row.sheetRowNumber
                            )
                            continue
                        }
                    }
                } else {
                    progressRepository.startOrUpdateRow(
                        sheetRowNumber = row.sheetRowNumber,
                        contentHash = rowHash,
                        runId = runId,
                        payloads = stepList.map { it.text },
                        completedStepIndex = -1,
                        status = RowCheckpointStatus.IN_PROGRESS
                    )
                }

                val rowStartedAtMillis = System.currentTimeMillis()
                // Target keeping each row under 15-20s: reserve soft reply budget across steps
                val rowSoftBudgetMs = 17_500L

                // Execute steps in order
                for (stepIdx in startStepIndex until stepList.size) {
                    val step = stepList[stepIdx]
                    var sentConfirmed = false

                    while (!sentConfirmed) {
                        awaitReadyToProceed()

                        _progress.update {
                            it.copy(
                                status = RunStatus.RUNNING,
                                currentSheetRowNumber = row.sheetRowNumber,
                                currentRowIndex = rowIdx + 1,
                                totalTargetRows = totalTargets,
                                currentStepIndex = stepIdx + 1,
                                totalStepsForRow = stepList.size,
                                currentStepLabel = step.label,
                                countdownSeconds = 0,
                                floodWaitSeconds = 0,
                                statusDetail = "Row ${rowIdx + 1} of $totalTargets • Sending ${step.label}"
                            )
                        }

                        // Subscribe for bot reply BEFORE sending so fast replies are never missed
                        val replyChannel: Channel<IncomingBotMessage>? =
                            if (config.settings.waitForBotReply) {
                                tdLibClientManager.registerReplyChannel(botInfo.chatId)
                            } else {
                                null
                            }

                        try {
                            val outcome = tdLibClientManager.sendMessageAndWaitConfirmation(
                                chatId = botInfo.chatId,
                                text = step.text
                            )

                            when (outcome) {
                                is SendMessageOutcome.Succeeded -> {
                                    progressRepository.markStepCompleted(row.sheetRowNumber, stepIdx)
                                    logHistoryRepository.log(
                                        LogLevel.SENT,
                                        "Row ${row.sheetRowNumber} [${step.label}]: ${step.text.take(80)}",
                                        row.sheetRowNumber
                                    )
                                    sentConfirmed = true

                                    if (replyChannel != null) {
                                        val elapsedMs = System.currentTimeMillis() - rowStartedAtMillis
                                        val remainingRowBudget = (rowSoftBudgetMs - elapsedMs).coerceAtLeast(1000L)
                                        val stepWaitBudget = minOf(config.settings.botReplyTimeoutMs, remainingRowBudget)

                                        awaitAndInspectBotReply(
                                            replyChannel = replyChannel,
                                            timeoutMs = stepWaitBudget,
                                            errorKeywords = config.settings.parsedErrorKeywords,
                                            sheetRowNumber = row.sheetRowNumber
                                        )
                                    }
                                }
                                is SendMessageOutcome.FloodWait -> {
                                    val waitSec = outcome.waitSeconds + 1
                                    logHistoryRepository.log(
                                        LogLevel.WARN,
                                        "Telegram FLOOD_WAIT (${outcome.waitSeconds}s). Waiting ${waitSec}s before retrying ${step.label}...",
                                        row.sheetRowNumber
                                    )
                                    countdownWait(
                                        totalSeconds = waitSec,
                                        status = RunStatus.WAITING_FLOOD,
                                        detailBuilder = { rem -> "Telegram FLOOD_WAIT: resuming in ${rem}s" },
                                        isFlood = true
                                    )
                                }
                                is SendMessageOutcome.Failed -> {
                                    if (!networkMonitor.checkCurrentConnectivity()) {
                                        pauseInternal(
                                            status = RunStatus.WAITING_NO_INTERNET,
                                            detail = "No internet connection — paused",
                                            alert = "No internet while sending Row ${row.sheetRowNumber} (${step.label})."
                                        )
                                    } else {
                                        pauseInternal(
                                            status = RunStatus.PAUSED,
                                            detail = "Send error: ${outcome.message}",
                                            alert = "Row ${row.sheetRowNumber} (${step.label}) failed: ${outcome.message}. Tap Resume to retry."
                                        )
                                    }
                                    logHistoryRepository.log(
                                        LogLevel.ERROR,
                                        "Row ${row.sheetRowNumber} [${step.label}] failed (${outcome.code}): ${outcome.message}",
                                        row.sheetRowNumber
                                    )
                                    awaitReadyToProceed()
                                }
                            }
                        } finally {
                            if (replyChannel != null) {
                                tdLibClientManager.unregisterReplyChannel(replyChannel)
                            }
                        }
                    }

                    // Delay between messages (min 1s, default 1.5s)
                    if (stepIdx < stepList.lastIndex) {
                        val delayMs = config.settings.messageDelayMs.coerceAtLeast(1000L)
                        awaitReadyToProceed()
                        delay(delayMs)
                    }
                }

                // All messages for this row are confirmed sent!
                progressRepository.markMessagesSentPendingDone(row.sheetRowNumber)

                // Mark Done immediately in Google Sheet (with retries, never resending Telegram data!)
                val markedDone = markDoneWithSafeRetry(
                    config = config,
                    sheetRowNumber = row.sheetRowNumber,
                    rowIndexInRun = rowIdx + 1,
                    totalRowsInRun = totalTargets
                )

                if (markedDone) {
                    progressRepository.markDone(row.sheetRowNumber)
                    completedCount++
                    _progress.update { it.copy(rowsCompletedInRun = completedCount) }
                    val elapsedSec = String.format(
                        Locale.US,
                        "%.1f",
                        (System.currentTimeMillis() - rowStartedAtMillis) / 1000.0
                    )
                    logHistoryRepository.log(
                        LogLevel.SUCCESS,
                        "Row ${row.sheetRowNumber} marked ✅ Done in ${elapsedSec}s.",
                        row.sheetRowNumber
                    )
                } else {
                    progressRepository.markSkipped(row.sheetRowNumber, "Done write skipped by user")
                    skippedCount++
                    _progress.update { it.copy(rowsSkippedInRun = skippedCount) }
                }

                // Wait between rows (default 10s), unless single-row test or last row
                if (!testSingleRow && rowIdx < targetRows.lastIndex) {
                    val waitSec = (config.settings.rowWaitMs / 1000L).toInt().coerceAtLeast(1)
                    logHistoryRepository.log(
                        LogLevel.INFO,
                        "Waiting ${waitSec}s before next row...",
                        row.sheetRowNumber
                    )
                    countdownWait(
                        totalSeconds = waitSec,
                        status = RunStatus.RUNNING,
                        detailBuilder = { rem -> "Row ${rowIdx + 1} of $totalTargets done • Next row in ${rem}s" },
                        isFlood = false
                    )
                }
            }

            // Completed!
            logHistoryRepository.log(
                LogLevel.SUCCESS,
                "All tasks completed ($completedCount sent, $skippedCount skipped)."
            )
            _progress.update {
                it.copy(
                    status = RunStatus.COMPLETED,
                    statusDetail = "All tasks completed",
                    countdownSeconds = 0,
                    floodWaitSeconds = 0,
                    alertMessage = null
                )
            }
            logHistoryRepository.recordRunHistory(
                RunHistory(
                    runId = runId,
                    startedAtMillis = startedAt,
                    finishedAtMillis = System.currentTimeMillis(),
                    isTestRun = testSingleRow,
                    totalTargetRows = totalTargets,
                    rowsCompleted = completedCount,
                    rowsSkipped = skippedCount,
                    finalStatus = "COMPLETED",
                    summaryMessage = "Completed $completedCount of $totalTargets row(s)"
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            val msg = e.message ?: "Unexpected execution error"
            logHistoryRepository.log(LogLevel.ERROR, msg)
            _progress.update {
                it.copy(
                    status = RunStatus.ERROR,
                    statusDetail = msg,
                    alertMessage = msg
                )
            }
            logHistoryRepository.recordRunHistory(
                RunHistory(
                    runId = runId,
                    startedAtMillis = startedAt,
                    finishedAtMillis = System.currentTimeMillis(),
                    isTestRun = testSingleRow,
                    totalTargetRows = totalTargets,
                    rowsCompleted = completedCount,
                    rowsSkipped = skippedCount,
                    finalStatus = "ERROR",
                    summaryMessage = msg
                )
            )
        }
    }

    private suspend fun handlePendingDoneRecovery(config: FullConfig, sheetCheck: SheetCheckResult) {
        val pendingDoneList = progressRepository.getAllPendingDoneRows()
        if (pendingDoneList.isEmpty()) return

        val rowsByNumber = sheetCheck.rows.associateBy { it.sheetRowNumber }
        for (pendingDone in pendingDoneList) {
            val liveRow = rowsByNumber[pendingDone.sheetRowNumber]
            if (liveRow == null || liveRow.isDone) {
                // Already marked Done in Sheet (or no longer present) — clean local state
                if (liveRow != null && liveRow.isDone && liveRow.contentHash() == pendingDone.contentHash) {
                    progressRepository.markDone(pendingDone.sheetRowNumber)
                } else {
                    progressRepository.deleteRowProgress(pendingDone.sheetRowNumber)
                }
                continue
            }
            if (liveRow.contentHash() != pendingDone.contentHash) {
                // New A-D data in this row; remove stale checkpoint so the new data will be sent
                progressRepository.deleteRowProgress(pendingDone.sheetRowNumber)
                continue
            }

            logHistoryRepository.log(
                LogLevel.WARN,
                "Found Row ${pendingDone.sheetRowNumber} with all messages already sent but Done pending. Retrying Done write without resending data.",
                pendingDone.sheetRowNumber
            )
            val ok = markDoneWithSafeRetry(
                config = config,
                sheetRowNumber = pendingDone.sheetRowNumber,
                rowIndexInRun = 0,
                totalRowsInRun = 0
            )
            if (ok) {
                progressRepository.markDone(pendingDone.sheetRowNumber)
                logHistoryRepository.log(
                    LogLevel.SUCCESS,
                    "Recovered Row ${pendingDone.sheetRowNumber} and marked ✅ Done.",
                    pendingDone.sheetRowNumber
                )
            } else {
                progressRepository.markSkipped(pendingDone.sheetRowNumber, "Pending Done skipped by user")
            }
        }
    }

    private suspend fun markDoneWithSafeRetry(
        config: FullConfig,
        sheetRowNumber: Int,
        rowIndexInRun: Int,
        totalRowsInRun: Int
    ): Boolean {
        while (true) {
            _progress.update {
                it.copy(
                    status = RunStatus.RUNNING,
                    currentSheetRowNumber = sheetRowNumber,
                    statusDetail = if (totalRowsInRun > 0) {
                        "Row $rowIndexInRun of $totalRowsInRun • Writing ✅ Done..."
                    } else {
                        "Retrying ✅ Done for Row $sheetRowNumber..."
                    }
                )
            }

            var lastErr: String? = null
            repeat(3) { attempt ->
                if (!networkMonitor.checkCurrentConnectivity()) {
                    lastErr = "No internet connection"
                } else {
                    val result = sheetRepository.markRowDone(
                        webAppUrl = config.secrets.webAppUrl,
                        secretKey = config.secrets.secretKey,
                        sheetRowNumber = sheetRowNumber
                    )
                    if (result.isSuccess) return true
                    lastErr = result.exceptionOrNull()?.message ?: "Sheet API POST failed"
                }
                if (attempt < 2) {
                    delay(1200L * (attempt + 1))
                }
            }

            progressRepository.markMessagesSentPendingDone(sheetRowNumber, lastErr)
            logHistoryRepository.log(
                LogLevel.ERROR,
                "Failed to write ✅ Done for Row $sheetRowNumber ($lastErr). Will NOT resend Telegram messages.",
                sheetRowNumber
            )

            val deferred = CompletableDeferred<Boolean>().also { retryDoneDeferred = it }
            _progress.update {
                it.copy(
                    status = RunStatus.DONE_WRITE_FAILED_PAUSED,
                    pendingDoneRetryRow = sheetRowNumber,
                    statusDetail = "Row $sheetRowNumber Done write failed — paused",
                    alertMessage = "Row $sheetRowNumber messages were sent, but marking Done failed: $lastErr"
                )
            }
            val shouldRetry = deferred.await()
            retryDoneDeferred = null
            _progress.update { it.copy(pendingDoneRetryRow = null, alertMessage = null) }
            if (!shouldRetry) return false
        }
    }

    private suspend fun awaitAndInspectBotReply(
        replyChannel: Channel<IncomingBotMessage>,
        timeoutMs: Long,
        errorKeywords: List<String>,
        sheetRowNumber: Int
    ) {
        val reply = withTimeoutOrNull(timeoutMs) {
            replyChannel.receiveCatching().getOrNull()
        }
        if (reply == null) {
            logHistoryRepository.log(
                LogLevel.INFO,
                "No bot reply within ${String.format(Locale.US, "%.1f", timeoutMs / 1000.0)}s; continuing.",
                sheetRowNumber
            )
            return
        }

        logHistoryRepository.log(
            LogLevel.REPLY,
            "Bot reply: ${reply.text.take(140)}",
            sheetRowNumber
        )

        val lower = reply.text.lowercase()
        val matchedKeyword = errorKeywords.firstOrNull { kw -> lower.contains(kw) }
        if (matchedKeyword != null) {
            val alert = "Bot replied with '$matchedKeyword': ${reply.text.take(120)}"
            logHistoryRepository.log(LogLevel.ERROR, "Paused due to bot error/cancel: $alert", sheetRowNumber)
            pauseInternal(
                status = RunStatus.BOT_ERROR_PAUSED,
                detail = "Paused: Bot returned error/cancel",
                alert = alert
            )
            awaitReadyToProceed()
        }
    }

    private suspend fun askUserAboutInterruptedRow(prompt: InterruptedRowPrompt): InterruptedRowAction {
        val deferred = CompletableDeferred<InterruptedRowAction>().also { interruptedActionDeferred = it }
        _progress.update {
            it.copy(
                status = RunStatus.INTERRUPTED_PROMPT,
                currentSheetRowNumber = prompt.sheetRowNumber,
                interruptedPrompt = prompt,
                statusDetail = "Row ${prompt.sheetRowNumber} was interrupted — awaiting choice"
            )
        }
        val decision = deferred.await()
        interruptedActionDeferred = null
        _progress.update { it.copy(interruptedPrompt = null) }
        return decision
    }

    private suspend fun countdownWait(
        totalSeconds: Int,
        status: RunStatus,
        detailBuilder: (Int) -> String,
        isFlood: Boolean
    ) {
        for (remaining in totalSeconds downTo 1) {
            awaitReadyToProceed()
            _progress.update {
                it.copy(
                    status = status,
                    countdownSeconds = if (isFlood) 0 else remaining,
                    floodWaitSeconds = if (isFlood) remaining else 0,
                    statusDetail = detailBuilder(remaining)
                )
            }
            delay(1000L)
        }
        _progress.update { it.copy(countdownSeconds = 0, floodWaitSeconds = 0) }
    }

    private fun buildStepsForRow(row: SheetRow, config: FullConfig): List<StepPayload> {
        val steps = mutableListOf<StepPayload>()
        config.settings.commands.forEachIndexed { index, cmd ->
            val trimmed = cmd.trim()
            if (trimmed.isNotEmpty()) {
                steps += StepPayload("Cmd ${index + 1}", trimmed)
            }
        }
        row.dataValuesInOrder().forEach { (colName, value) ->
            steps += StepPayload("Col $colName", value)
        }
        return steps
    }

    private fun validatePreconditions(config: FullConfig) {
        if (!tdLibClientManager.authState.value.isReady) {
            throw IllegalStateException("Telegram account is not logged in. Connect via TDLib in Settings first.")
        }
        if (!config.isBotConfigured) {
            throw IllegalStateException("Target bot username is not configured in Settings.")
        }
        if (!config.isSheetConfigured) {
            throw IllegalStateException("Apps Script Web App URL or Secret Key is missing in Settings.")
        }
        if (!networkMonitor.checkCurrentConnectivity()) {
            throw IllegalStateException("No internet connection.")
        }
    }
}
