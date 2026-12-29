package com.focusguard.app.ui

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.service.PomodoroService
import kotlin.math.roundToInt

@Composable
fun PomodoroScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    val uiState by PomodoroService.state.collectAsState()

    var focusMinutes by remember { mutableIntStateOf(prefs.pomodoroFocusMinutes) }
    var breakMinutes by remember { mutableIntStateOf(prefs.pomodoroBreakMinutes) }

    LaunchedEffect(Unit) {
        if (!uiState.isRunning && uiState.remainingMillis == uiState.totalMillis) {
            val mins = if (uiState.isFocusMode) focusMinutes else breakMinutes
            PomodoroService.updateIdleState(mins * 60_000L, uiState.isFocusMode)
        }
    }

    val progress = if (uiState.totalMillis > 0L) {
        (uiState.remainingMillis.toFloat() / uiState.totalMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val totalSeconds = (uiState.remainingMillis / 1000L).toInt().coerceAtLeast(0)
    val timeFormatted = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)

    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Pomodoro Timer",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(
                selected = uiState.isFocusMode,
                onClick = {
                    if (!uiState.isRunning) {
                        PomodoroService.updateIdleState(focusMinutes * 60_000L, true)
                    }
                },
                label = { Text("Focus ($focusMinutes min)") }
            )
            FilterChip(
                selected = !uiState.isFocusMode,
                onClick = {
                    if (!uiState.isRunning) {
                        PomodoroService.updateIdleState(breakMinutes * 60_000L, false)
                    }
                },
                label = { Text("Break ($breakMinutes min)") }
            )
        }

        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeFormatted,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (uiState.isFocusMode) "Focus" else "Break",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (uiState.isRunning) {
                        val intent = Intent(context, PomodoroService::class.java).apply {
                            action = PomodoroService.ACTION_PAUSE
                        }
                        context.startService(intent)
                    } else {
                        val duration = if (uiState.remainingMillis > 0L) {
                            uiState.remainingMillis
                        } else {
                            uiState.totalMillis
                        }
                        val intent = Intent(context, PomodoroService::class.java).apply {
                            action = PomodoroService.ACTION_START
                            putExtra(PomodoroService.EXTRA_DURATION_MILLIS, duration)
                            putExtra(PomodoroService.EXTRA_TOTAL_MILLIS, uiState.totalMillis)
                            putExtra(PomodoroService.EXTRA_IS_FOCUS, uiState.isFocusMode)
                        }
                        ContextCompat.startForegroundService(context, intent)
                    }
                }
            ) {
                Text(if (uiState.isRunning) "Pause" else "Start")
            }

            OutlinedButton(
                onClick = {
                    val total = (if (uiState.isFocusMode) focusMinutes else breakMinutes) * 60_000L
                    val intent = Intent(context, PomodoroService::class.java).apply {
                        action = PomodoroService.ACTION_RESET
                        putExtra(PomodoroService.EXTRA_TOTAL_MILLIS, total)
                        putExtra(PomodoroService.EXTRA_IS_FOCUS, uiState.isFocusMode)
                    }
                    context.startService(intent)
                }
            ) {
                Text("Reset")
            }
        }

        if (!uiState.isRunning) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Focus Duration: $focusMinutes min",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = focusMinutes.toFloat(),
                        onValueChange = {
                            val v = it.roundToInt().coerceIn(1, 120)
                            focusMinutes = v
                            prefs.pomodoroFocusMinutes = v
                            if (uiState.isFocusMode) {
                                PomodoroService.updateIdleState(v * 60_000L, true)
                            }
                        },
                        valueRange = 1f..90f
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Break Duration: $breakMinutes min",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = breakMinutes.toFloat(),
                        onValueChange = {
                            val v = it.roundToInt().coerceIn(1, 60)
                            breakMinutes = v
                            prefs.pomodoroBreakMinutes = v
                            if (!uiState.isFocusMode) {
                                PomodoroService.updateIdleState(v * 60_000L, false)
                            }
                        },
                        valueRange = 1f..30f
                    )
                }
            }
        }
    }
}
