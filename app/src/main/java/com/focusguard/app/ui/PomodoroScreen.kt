package com.focusguard.app.ui

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.service.PomodoroService
import java.util.Locale
import com.focusguard.app.ui.theme.CrispOffWhite
import com.focusguard.app.ui.theme.MidnightNavy
import com.focusguard.app.ui.theme.MutedPeriwinkle
import com.focusguard.app.ui.theme.SageGreen
import com.focusguard.app.ui.theme.SlateNavy
import com.focusguard.app.ui.theme.SoftLavender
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

    val timeFormatted = formatCountdown(uiState.remainingMillis)
    val accentColor = if (uiState.isFocusMode) SoftLavender else SageGreen

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 32.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Pomodoro",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite
            )
            Text(
                text = if (uiState.isFocusMode) "Deep focus session" else "Rest & recharge",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedPeriwinkle
            )
        }

        // Clean Focus / Break pill switcher
        Surface(
            shape = RoundedCornerShape(50),
            color = SlateNavy
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                ModePill(
                    label = "Focus • ${focusMinutes}m",
                    selected = uiState.isFocusMode,
                    selectedColor = SoftLavender,
                    onClick = {
                        if (!uiState.isRunning) {
                            PomodoroService.updateIdleState(focusMinutes * 60_000L, true)
                        }
                    }
                )
                ModePill(
                    label = "Break • ${breakMinutes}m",
                    selected = !uiState.isFocusMode,
                    selectedColor = SageGreen,
                    onClick = {
                        if (!uiState.isRunning) {
                            PomodoroService.updateIdleState(breakMinutes * 60_000L, false)
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Glowing Lavender Circular Progress Ring
        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Soft ambient radial glow behind the ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.22f),
                            accentColor.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension * 0.56f
                )

                val strokeWidth = 14.dp.toPx()
                val glowStroke = 26.dp.toPx()

                // Outer track
                drawArc(
                    color = SlateNavy,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                // Soft glowing arc layer
                if (progress > 0f) {
                    drawArc(
                        color = accentColor.copy(alpha = 0.28f),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = glowStroke, cap = StrokeCap.Round)
                    )
                    // Crisp foreground arc
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeFormatted,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite,
                    letterSpacing = 2.sp
                )
                Text(
                    text = if (uiState.isRunning) {
                        if (uiState.isFocusMode) "STAY FOCUSED" else "BREATHE"
                    } else {
                        "READY"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedPeriwinkle,
                    letterSpacing = 1.5.sp
                )
            }
        }

        // Large rounded pill START / PAUSE button
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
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
                },
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = MidnightNavy
                ),
                contentPadding = PaddingValues(horizontal = 32.dp)
            ) {
                Text(
                    text = if (uiState.isRunning) "PAUSE" else "START",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
            }

            TextButton(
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
                Text(
                    text = "Reset Timer",
                    color = MutedPeriwinkle,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Calm duration sliders shown only when idle
        if (!uiState.isRunning) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SlateNavy
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Focus Duration: $focusMinutes min",
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispOffWhite
                    )
                    Slider(
                        value = focusMinutes.toFloat(),
                        onValueChange = {
                            val v = it.roundToInt().coerceIn(1, 90)
                            focusMinutes = v
                            prefs.pomodoroFocusMinutes = v
                            if (uiState.isFocusMode) {
                                PomodoroService.updateIdleState(v * 60_000L, true)
                            }
                        },
                        valueRange = 1f..90f,
                        colors = SliderDefaults.colors(
                            thumbColor = SoftLavender,
                            activeTrackColor = SoftLavender,
                            inactiveTrackColor = MidnightNavy
                        )
                    )

                    Text(
                        text = "Break Duration: $breakMinutes min",
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispOffWhite
                    )
                    Slider(
                        value = breakMinutes.toFloat(),
                        onValueChange = {
                            val v = it.roundToInt().coerceIn(1, 30)
                            breakMinutes = v
                            prefs.pomodoroBreakMinutes = v
                            if (!uiState.isFocusMode) {
                                PomodoroService.updateIdleState(v * 60_000L, false)
                            }
                        },
                        valueRange = 1f..30f,
                        colors = SliderDefaults.colors(
                            thumbColor = SageGreen,
                            activeTrackColor = SageGreen,
                            inactiveTrackColor = MidnightNavy
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) selectedColor else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MidnightNavy else MutedPeriwinkle
        )
    }
}

private fun formatCountdown(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
