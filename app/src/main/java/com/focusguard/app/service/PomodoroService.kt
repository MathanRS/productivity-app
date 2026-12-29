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
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.focusguard.app.MainActivity
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.logic.FocusModeType
import com.focusguard.app.util.DndController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class PomodoroUiState(
    val isRunning: Boolean = false,
    val isFocusMode: Boolean = true,
    val activeMode: FocusModeType = FocusModeType.POMODORO,
    val remainingMillis: Long = 25 * 60_000L,
    val totalMillis: Long = 25 * 60_000L,
    val todayFocusSeconds: Long = 0L
)

class PomodoroService : Service() {

    private var timer: CountDownTimer? = null
    private lateinit var notificationManager: NotificationManager
    private lateinit var prefs: FocusPrefs
    private var lastFocusSyncElapsedMs: Long = 0L

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        prefs = FocusPrefs(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val durationMillis = intent.getLongExtra(EXTRA_DURATION_MILLIS, _state.value.remainingMillis)
                val isFocus = intent.getBooleanExtra(EXTRA_IS_FOCUS, _state.value.isFocusMode)
                val totalMillis = intent.getLongExtra(EXTRA_TOTAL_MILLIS, _state.value.totalMillis)
                val mode = FocusModeType.fromName(intent.getStringExtra(EXTRA_MODE))
                    .let { if (it == FocusModeType.NONE) FocusModeType.POMODORO else it }
                val enableDnd = intent.getBooleanExtra(EXTRA_ENABLE_DND, false)
                startTimer(durationMillis, totalMillis, isFocus, mode, enableDnd)
            }
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESET -> {
                val totalMillis = intent.getLongExtra(EXTRA_TOTAL_MILLIS, 25 * 60_000L)
                val isFocus = intent.getBooleanExtra(EXTRA_IS_FOCUS, true)
                val mode = FocusModeType.fromName(intent.getStringExtra(EXTRA_MODE))
                    .let { if (it == FocusModeType.NONE) FocusModeType.POMODORO else it }
                resetTimer(totalMillis, isFocus, mode)
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer(
        durationMillis: Long,
        totalMillis: Long,
        isFocus: Boolean,
        mode: FocusModeType,
        enableDnd: Boolean
    ) {
        timer?.cancel()
        lastFocusSyncElapsedMs = SystemClock.elapsedRealtime()

        if (isFocus && (mode == FocusModeType.QUICK_SPRINT || mode == FocusModeType.STUDY_TIME)) {
            prefs.activeFocusMode = mode.name
            prefs.activeFocusEndsAtMs = System.currentTimeMillis() + durationMillis
            if (enableDnd) {
                DndController.enableFocusDnd(this, prefs)
            }
        } else {
            prefs.clearActiveFocusMode()
            DndController.restoreDnd(this, prefs)
        }

        val currentTodaySeconds = prefs.getTodayFocusSeconds()
        _state.value = PomodoroUiState(
            isRunning = true,
            isFocusMode = isFocus,
            activeMode = mode,
            remainingMillis = durationMillis,
            totalMillis = totalMillis,
            todayFocusSeconds = currentTodaySeconds
        )
        startForeground(NOTIFICATION_ID, buildNotification(durationMillis, isFocus, mode))

        timer = object : CountDownTimer(durationMillis, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val updatedToday = flushElapsedFocusSeconds(isFocus)
                _state.value = _state.value.copy(
                    remainingMillis = millisUntilFinished,
                    todayFocusSeconds = updatedToday
                )
                notificationManager.notify(
                    NOTIFICATION_ID,
                    buildNotification(millisUntilFinished, isFocus, mode)
                )
            }

            override fun onFinish() {
                val updatedToday = flushElapsedFocusSeconds(isFocus)
                prefs.clearActiveFocusMode()
                DndController.restoreDnd(this@PomodoroService, prefs)
                _state.value = PomodoroUiState(
                    isRunning = false,
                    isFocusMode = isFocus,
                    activeMode = mode,
                    remainingMillis = 0L,
                    totalMillis = totalMillis,
                    todayFocusSeconds = updatedToday
                )
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }.start()
    }

    private fun pauseTimer() {
        val currentState = _state.value
        val updatedToday = flushElapsedFocusSeconds(currentState.isFocusMode)
        timer?.cancel()
        timer = null
        prefs.clearActiveFocusMode()
        DndController.restoreDnd(this, prefs)
        _state.value = currentState.copy(
            isRunning = false,
            todayFocusSeconds = updatedToday
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun resetTimer(totalMillis: Long, isFocus: Boolean, mode: FocusModeType) {
        val currentState = _state.value
        val updatedToday = if (currentState.isRunning) {
            flushElapsedFocusSeconds(currentState.isFocusMode)
        } else {
            prefs.getTodayFocusSeconds()
        }
        timer?.cancel()
        timer = null
        prefs.clearActiveFocusMode()
        DndController.restoreDnd(this, prefs)
        _state.value = PomodoroUiState(
            isRunning = false,
            isFocusMode = isFocus,
            activeMode = mode,
            remainingMillis = totalMillis,
            totalMillis = totalMillis,
            todayFocusSeconds = updatedToday
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun flushElapsedFocusSeconds(isFocus: Boolean): Long {
        if (!isFocus) return prefs.getTodayFocusSeconds()
        val nowElapsed = SystemClock.elapsedRealtime()
        val elapsedSeconds = (nowElapsed - lastFocusSyncElapsedMs) / 1_000L
        return if (elapsedSeconds > 0L) {
            lastFocusSyncElapsedMs += elapsedSeconds * 1_000L
            prefs.addFocusSeconds(elapsedSeconds)
        } else {
            prefs.getTodayFocusSeconds()
        }
    }

    private fun buildNotification(
        remainingMillis: Long,
        isFocus: Boolean,
        mode: FocusModeType
    ): Notification {
        val totalSeconds = (remainingMillis / 1000L).toInt().coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val timeText = String.format(Locale.US, "%02d:%02d", minutes, seconds)
        val modeLabel = when (mode) {
            FocusModeType.POMODORO -> if (isFocus) "Pomodoro • Focus" else "Pomodoro • Break"
            FocusModeType.QUICK_SPRINT -> "Quick Sprint"
            FocusModeType.STUDY_TIME -> "Study Time"
            FocusModeType.NONE -> "Focus Session"
        }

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
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active FocusGuard session countdown"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        timer?.cancel()
        prefs.clearActiveFocusMode()
        DndController.restoreDnd(this, prefs)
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
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_ENABLE_DND = "extra_enable_dnd"

        private const val CHANNEL_ID = "focusguard_pomodoro_channel"
        private const val NOTIFICATION_ID = 1001

        private val _state = MutableStateFlow(PomodoroUiState())
        val state: StateFlow<PomodoroUiState> = _state.asStateFlow()

        fun updateIdleState(
            totalMillis: Long,
            isFocus: Boolean,
            mode: FocusModeType,
            todayFocusSeconds: Long
        ) {
            if (!_state.value.isRunning) {
                _state.value = PomodoroUiState(
                    isRunning = false,
                    isFocusMode = isFocus,
                    activeMode = mode,
                    remainingMillis = totalMillis,
                    totalMillis = totalMillis,
                    todayFocusSeconds = todayFocusSeconds
                )
            }
        }

        fun syncTodayFocusSeconds(todayFocusSeconds: Long) {
            _state.value = _state.value.copy(todayFocusSeconds = todayFocusSeconds)
        }
    }
}
