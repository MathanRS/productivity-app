package com.focusguard.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focusguard.app.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PomodoroUiState(
    val isRunning: Boolean = false,
    val isFocusMode: Boolean = true,
    val remainingMillis: Long = 25 * 60_000L,
    val totalMillis: Long = 25 * 60_000L
)

class PomodoroService : Service() {

    private var timer: CountDownTimer? = null
    private lateinit var notificationManager: NotificationManager

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val durationMillis = intent.getLongExtra(EXTRA_DURATION_MILLIS, _state.value.remainingMillis)
                val isFocus = intent.getBooleanExtra(EXTRA_IS_FOCUS, _state.value.isFocusMode)
                val totalMillis = intent.getLongExtra(EXTRA_TOTAL_MILLIS, _state.value.totalMillis)
                startTimer(durationMillis, totalMillis, isFocus)
            }
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESET -> {
                val totalMillis = intent.getLongExtra(EXTRA_TOTAL_MILLIS, 25 * 60_000L)
                val isFocus = intent.getBooleanExtra(EXTRA_IS_FOCUS, true)
                resetTimer(totalMillis, isFocus)
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer(durationMillis: Long, totalMillis: Long, isFocus: Boolean) {
        timer?.cancel()
        _state.value = PomodoroUiState(
            isRunning = true,
            isFocusMode = isFocus,
            remainingMillis = durationMillis,
            totalMillis = totalMillis
        )
        startForeground(NOTIFICATION_ID, buildNotification(durationMillis, isFocus))

        timer = object : CountDownTimer(durationMillis, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                _state.value = _state.value.copy(remainingMillis = millisUntilFinished)
                notificationManager.notify(NOTIFICATION_ID, buildNotification(millisUntilFinished, isFocus))
            }

            override fun onFinish() {
                _state.value = PomodoroUiState(
                    isRunning = false,
                    isFocusMode = isFocus,
                    remainingMillis = 0L,
                    totalMillis = totalMillis
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.start()
    }

    private fun pauseTimer() {
        timer?.cancel()
        timer = null
        _state.value = _state.value.copy(isRunning = false)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun resetTimer(totalMillis: Long, isFocus: Boolean) {
        timer?.cancel()
        timer = null
        _state.value = PomodoroUiState(
            isRunning = false,
            isFocusMode = isFocus,
            remainingMillis = totalMillis,
            totalMillis = totalMillis
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(remainingMillis: Long, isFocus: Boolean): Notification {
        val totalSeconds = (remainingMillis / 1000L).toInt().coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val timeText = String.format("%02d:%02d", minutes, seconds)
        val modeLabel = if (isFocus) "Focus Session" else "Break Time"

        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FocusGuard • $modeLabel")
            .setContentText("$timeText remaining")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pomodoro Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active Pomodoro countdown"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.focusguard.app.ACTION_POMODORO_START"
        const val ACTION_PAUSE = "com.focusguard.app.ACTION_POMODORO_PAUSE"
        const val ACTION_RESET = "com.focusguard.app.ACTION_POMODORO_RESET"
        const val EXTRA_DURATION_MILLIS = "extra_duration_millis"
        const val EXTRA_TOTAL_MILLIS = "extra_total_millis"
        const val EXTRA_IS_FOCUS = "extra_is_focus"

        private const val CHANNEL_ID = "focusguard_pomodoro_channel"
        private const val NOTIFICATION_ID = 1001

        private val _state = MutableStateFlow(PomodoroUiState())
        val state: StateFlow<PomodoroUiState> = _state.asStateFlow()

        fun updateIdleState(totalMillis: Long, isFocus: Boolean) {
            if (!_state.value.isRunning) {
                _state.value = PomodoroUiState(
                    isRunning = false,
                    isFocusMode = isFocus,
                    remainingMillis = totalMillis,
                    totalMillis = totalMillis
                )
            }
        }
    }
}
