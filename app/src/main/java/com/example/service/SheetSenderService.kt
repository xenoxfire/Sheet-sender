package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.engine.SheetSenderEngine
import com.example.domain.model.RunStatus
import com.example.domain.model.SenderProgress
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SheetSenderService : Service() {

    @Inject
    lateinit var engine: SheetSenderEngine

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastAlertShown: String? = null
    private var lastSkipNoticeId: Long = 0L

    private val notificationManager by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val testSingle = intent.getBooleanExtra(EXTRA_TEST_SINGLE_ROW, false)
                acquireWakeLock()
                startForegroundCompat(buildProgressNotification(engine.progress.value))
                observeProgress()
                engine.start(testSingleRow = testSingle)
            }
            ACTION_PAUSE -> engine.pause()
            ACTION_RESUME -> engine.resume()
            ACTION_STOP -> {
                engine.stop()
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun observeProgress() {
        if (observerJob?.isActive == true) return
        observerJob = serviceScope.launch {
            engine.progress.collect { progress ->
                val skipNotice = progress.lastRowSkipNotice
                if (skipNotice != null && skipNotice.id != lastSkipNoticeId) {
                    lastSkipNoticeId = skipNotice.id
                    notificationManager.notify(
                        NOTIFICATION_ID_SKIP_BASE + skipNotice.sheetRowNumber,
                        buildAlertNotification(
                            title = "Row ${skipNotice.sheetRowNumber} Skipped (Empty Cells)",
                            body = skipNotice.message
                        )
                    )
                }

                when (progress.status) {
                    RunStatus.COMPLETED -> {
                        releaseWakeLock()
                        notificationManager.notify(
                            NOTIFICATION_ID_ALERT,
                            buildAlertNotification(
                                title = "All tasks completed",
                                body = "Sent ${progress.rowsCompletedInRun} row(s) successfully."
                            )
                        )
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    RunStatus.STOPPED -> {
                        releaseWakeLock()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    RunStatus.ERROR -> {
                        releaseWakeLock()
                        notificationManager.notify(
                            NOTIFICATION_ID_ALERT,
                            buildAlertNotification(
                                title = "Sheet Sender Error",
                                body = progress.alertMessage ?: progress.statusDetail
                            )
                        )
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    RunStatus.BOT_ERROR_PAUSED,
                    RunStatus.WAITING_NO_INTERNET,
                    RunStatus.INTERRUPTED_PROMPT,
                    RunStatus.DONE_WRITE_FAILED_PAUSED -> {
                        notificationManager.notify(
                            NOTIFICATION_ID_PROGRESS,
                            buildProgressNotification(progress)
                        )
                        val alertText = progress.alertMessage ?: progress.statusDetail
                        if (alertText != lastAlertShown) {
                            lastAlertShown = alertText
                            notificationManager.notify(
                                NOTIFICATION_ID_ALERT,
                                buildAlertNotification(
                                    title = "Action Required • Sheet Sender Paused",
                                    body = alertText
                                )
                            )
                        }
                    }
                    RunStatus.RUNNING,
                    RunStatus.PAUSED,
                    RunStatus.WAITING_FLOOD -> {
                        lastAlertShown = null
                        notificationManager.notify(
                            NOTIFICATION_ID_PROGRESS,
                            buildProgressNotification(progress)
                        )
                    }
                    RunStatus.IDLE -> Unit
                }
            }
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID_PROGRESS, notification)
        }
    }

    private fun buildProgressNotification(progress: SenderProgress): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            progress.totalTargetRows > 0 && progress.currentRowIndex > 0 ->
                "Row ${progress.currentRowIndex} of ${progress.totalTargetRows} is running"
            progress.status == RunStatus.PAUSED -> "Sheet Sender Paused"
            else -> "Sheet Sender is running"
        }

        val isPausedState = progress.status == RunStatus.PAUSED ||
            progress.status == RunStatus.WAITING_NO_INTERNET ||
            progress.status == RunStatus.BOT_ERROR_PAUSED

        val pauseOrResumeAction = if (isPausedState) {
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_play,
                "Resume",
                servicePendingIntent(ACTION_RESUME, 101)
            ).build()
        } else {
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_media_pause,
                "Pause",
                servicePendingIntent(ACTION_PAUSE, 102)
            ).build()
        }

        val stopAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Stop",
            servicePendingIntent(ACTION_STOP, 103)
        ).build()

        val builder = NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(progress.statusDetail)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(pauseOrResumeAction)
            .addAction(stopAction)

        if (progress.totalTargetRows > 0) {
            builder.setProgress(progress.totalTargetRows, progress.currentRowIndex, false)
        }

        return builder.build()
    }

    private fun buildAlertNotification(title: String, body: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, SheetSenderService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannels() {
        val progressChannel = NotificationChannel(
            CHANNEL_PROGRESS,
            "Sheet Sender Progress",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Live progress notification while sending Google Sheet rows"
        }
        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Sheet Sender Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Completion, bot error, and pause alerts"
        }
        notificationManager.createNotificationChannel(progressChannel)
        notificationManager.createNotificationChannel(alertChannel)
    }

    @Suppress("WakelockTimeout")
    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SheetSender::ExecutionWakeLock")
            .apply { acquire(6 * 60 * 60 * 1000L) }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_PROGRESS = "sheet_sender_progress"
        private const val CHANNEL_ALERTS = "sheet_sender_alerts"
        private const val NOTIFICATION_ID_PROGRESS = 1001
        private const val NOTIFICATION_ID_ALERT = 1002
        private const val NOTIFICATION_ID_SKIP_BASE = 2000

        const val ACTION_START = "com.example.action.START"
        const val ACTION_PAUSE = "com.example.action.PAUSE"
        const val ACTION_RESUME = "com.example.action.RESUME"
        const val ACTION_STOP = "com.example.action.STOP"
        const val EXTRA_TEST_SINGLE_ROW = "extra_test_single_row"

        fun startRun(context: Context, testSingleRow: Boolean) {
            val intent = Intent(context, SheetSenderService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TEST_SINGLE_ROW, testSingleRow)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, SheetSenderService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}
