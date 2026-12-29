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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.logic.FocusModeLogic
import com.focusguard.app.logic.FocusModeType
import com.focusguard.app.service.PomodoroService
import com.focusguard.app.ui.theme.CrispOffWhite
import com.focusguard.app.ui.theme.MidnightNavy
import com.focusguard.app.ui.theme.MutedPeriwinkle
import com.focusguard.app.ui.theme.SageGreen
import com.focusguard.app.ui.theme.SlateNavy
import com.focusguard.app.ui.theme.SlateNavyLight
import com.focusguard.app.ui.theme.SoftLavender
import com.focusguard.app.ui.theme.WarmPeach
import com.focusguard.app.util.DndController
import java.util.Locale
import kotlin.math.roundToInt

private val FocusGreen = Color(0xFF4ADE80)
private val FocusTrack = Color(0xFF232C5C)

@Composable
fun ModesScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by PomodoroService.state.collectAsState()

    var selectedMode by remember {
        mutableStateOf<FocusModeType?>(if (uiState.isRunning) uiState.activeMode else null)
    }
    var focusMinutes by remember { mutableIntStateOf(prefs.pomodoroFocusMinutes) }
    var breakMinutes by remember { mutableIntStateOf(prefs.pomodoroBreakMinutes) }
    var quickSprintMinutes by remember { mutableIntStateOf(prefs.quickSprintMinutes) }
    var studyMinutes by remember { mutableIntStateOf(prefs.studyTimeMinutes) }
    var showDndDialogForMode by remember { mutableStateOf<FocusModeType?>(null) }

    LaunchedEffect(Unit) {
        PomodoroService.syncTodayFocusSeconds(prefs.getTodayFocusSeconds())
    }

    LaunchedEffect(uiState.isRunning, uiState.activeMode) {
        if (uiState.isRunning) {
            selectedMode = uiState.activeMode
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                PomodoroService.syncTodayFocusSeconds(prefs.getTodayFocusSeconds())
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openMode(mode: FocusModeType) {
        selectedMode = mode
        if (!uiState.isRunning) {
            val mins = when (mode) {
                FocusModeType.POMODORO -> focusMinutes
                FocusModeType.QUICK_SPRINT -> quickSprintMinutes
                FocusModeType.STUDY_TIME -> studyMinutes
                FocusModeType.NONE -> focusMinutes
            }
            PomodoroService.updateIdleState(
                totalMillis = mins * 60_000L,
                isFocus = true,
                mode = mode,
                todayFocusSeconds = prefs.getTodayFocusSeconds()
            )
        }
    }

    fun startTimer(mode: FocusModeType, enableDnd: Boolean) {
        val duration = if (uiState.remainingMillis > 0L && uiState.activeMode == mode) {
            uiState.remainingMillis
        } else {
            uiState.totalMillis
        }
        val intent = Intent(context, PomodoroService::class.java).apply {
            action = PomodoroService.ACTION_START
            putExtra(PomodoroService.EXTRA_DURATION_MILLIS, duration)
            putExtra(PomodoroService.EXTRA_TOTAL_MILLIS, uiState.totalMillis)
            putExtra(PomodoroService.EXTRA_IS_FOCUS, uiState.isFocusMode)
            putExtra(PomodoroService.EXTRA_MODE, mode.name)
            putExtra(PomodoroService.EXTRA_ENABLE_DND, enableDnd)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Compact Today's Focus Summary Bar
        TodaysFocusBar(todayFocusSeconds = uiState.todayFocusSeconds)

        val currentMode = selectedMode
        if (currentMode == null) {
            Text(
                text = "Focus Modes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite
            )

            ModeCard(
                title = "Pomodoro",
                subtitle = "25m focus • 5m break • Customizable",
                icon = Icons.Rounded.Timer,
                accentColor = SoftLavender,
                onClick = { openMode(FocusModeType.POMODORO) }
            )

            ModeCard(
                title = "Quick Sprint",
                subtitle = "15m or 20m • Locks social apps • Silences alerts",
                icon = Icons.Rounded.Bolt,
                accentColor = WarmPeach,
                onClick = { openMode(FocusModeType.QUICK_SPRINT) }
            )

            ModeCard(
                title = "Study Time",
                subtitle = "Custom duration • Calls only • YouTube study allowed",
                icon = Icons.Rounded.MenuBook,
                accentColor = SageGreen,
                onClick = { openMode(FocusModeType.STUDY_TIME) }
            )
        } else {
            ModeTimerView(
                mode = currentMode,
                uiState = uiState,
                focusMinutes = focusMinutes,
                breakMinutes = breakMinutes,
                quickSprintMinutes = quickSprintMinutes,
                studyMinutes = studyMinutes,
                onBackToModes = {
                    if (!uiState.isRunning) {
                        selectedMode = null
                    }
                },
                onSwitchPomodoroPhase = { toFocus ->
                    if (!uiState.isRunning) {
                        val mins = if (toFocus) focusMinutes else breakMinutes
                        PomodoroService.updateIdleState(
                            totalMillis = mins * 60_000L,
                            isFocus = toFocus,
                            mode = FocusModeType.POMODORO,
                            todayFocusSeconds = prefs.getTodayFocusSeconds()
                        )
                    }
                },
                onUpdateFocusMinutes = { newMins ->
                    focusMinutes = newMins
                    prefs.pomodoroFocusMinutes = newMins
                    if (uiState.isFocusMode) {
                        PomodoroService.updateIdleState(
                            totalMillis = newMins * 60_000L,
                            isFocus = true,
                            mode = FocusModeType.POMODORO,
                            todayFocusSeconds = prefs.getTodayFocusSeconds()
                        )
                    }
                },
                onUpdateBreakMinutes = { newMins ->
                    breakMinutes = newMins
                    prefs.pomodoroBreakMinutes = newMins
                    if (!uiState.isFocusMode) {
                        PomodoroService.updateIdleState(
                            totalMillis = newMins * 60_000L,
                            isFocus = false,
                            mode = FocusModeType.POMODORO,
                            todayFocusSeconds = prefs.getTodayFocusSeconds()
                        )
                    }
                },
                onSelectQuickSprintMinutes = { mins ->
                    quickSprintMinutes = mins
                    prefs.quickSprintMinutes = mins
                    PomodoroService.updateIdleState(
                        totalMillis = mins * 60_000L,
                        isFocus = true,
                        mode = FocusModeType.QUICK_SPRINT,
                        todayFocusSeconds = prefs.getTodayFocusSeconds()
                    )
                },
                onSelectStudyMinutes = { mins ->
                    studyMinutes = mins
                    prefs.studyTimeMinutes = mins
                    PomodoroService.updateIdleState(
                        totalMillis = mins * 60_000L,
                        isFocus = true,
                        mode = FocusModeType.STUDY_TIME,
                        todayFocusSeconds = prefs.getTodayFocusSeconds()
                    )
                },
                onStartPause = {
                    if (uiState.isRunning) {
                        val intent = Intent(context, PomodoroService::class.java).apply {
                            action = PomodoroService.ACTION_PAUSE
                        }
                        context.startService(intent)
                    } else if (currentMode == FocusModeType.QUICK_SPRINT || currentMode == FocusModeType.STUDY_TIME) {
                        if (DndController.hasDndAccess(context)) {
                            startTimer(currentMode, enableDnd = true)
                        } else {
                            showDndDialogForMode = currentMode
                        }
                    } else {
                        startTimer(FocusModeType.POMODORO, enableDnd = false)
                    }
                },
                onReset = {
                    val mins = when (currentMode) {
                        FocusModeType.POMODORO -> if (uiState.isFocusMode) focusMinutes else breakMinutes
                        FocusModeType.QUICK_SPRINT -> quickSprintMinutes
                        FocusModeType.STUDY_TIME -> studyMinutes
                        FocusModeType.NONE -> focusMinutes
                    }
                    val intent = Intent(context, PomodoroService::class.java).apply {
                        action = PomodoroService.ACTION_RESET
                        putExtra(PomodoroService.EXTRA_TOTAL_MILLIS, mins * 60_000L)
                        putExtra(PomodoroService.EXTRA_IS_FOCUS, if (currentMode == FocusModeType.POMODORO) uiState.isFocusMode else true)
                        putExtra(PomodoroService.EXTRA_MODE, currentMode.name)
                    }
                    context.startService(intent)
                }
            )
        }
    }

    showDndDialogForMode?.let { modeNeedingDnd ->
        AlertDialog(
            onDismissRequest = { showDndDialogForMode = null },
            containerColor = SlateNavy,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Do Not Disturb Access",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite
                )
            },
            text = {
                Text(
                    text = "Allow Do Not Disturb access so Study Time can silence notifications while keeping phone calls ringing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedPeriwinkle
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDndDialogForMode = null
                        DndController.openDndSettings(context)
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SoftLavender,
                        contentColor = MidnightNavy
                    )
                ) {
                    Text("Open DND Settings", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDndDialogForMode = null
                        startTimer(modeNeedingDnd, enableDnd = false)
                    }
                ) {
                    Text("Start Without DND", color = WarmPeach)
                }
            }
        )
    }
}

@Composable
private fun TodaysFocusBar(todayFocusSeconds: Long) {
    val progress = FocusModeLogic.computeFocusProgress(todayFocusSeconds)
    val formatted = FocusModeLogic.formatFocusDuration(todayFocusSeconds)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SlateNavy
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Today's Focus",
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedPeriwinkle
                    )
                    Text(
                        text = formatted,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrispOffWhite
                    )
                }
                Text(
                    text = "Goal 2h",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedPeriwinkle
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(FocusTrack)
            ) {
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(FocusGreen)
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = SlateNavy
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispOffWhite
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPeriwinkle
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MutedPeriwinkle
            )
        }
    }
}

@Composable
private fun ModeTimerView(
    mode: FocusModeType,
    uiState: com.focusguard.app.service.PomodoroUiState,
    focusMinutes: Int,
    breakMinutes: Int,
    quickSprintMinutes: Int,
    studyMinutes: Int,
    onBackToModes: () -> Unit,
    onSwitchPomodoroPhase: (Boolean) -> Unit,
    onUpdateFocusMinutes: (Int) -> Unit,
    onUpdateBreakMinutes: (Int) -> Unit,
    onSelectQuickSprintMinutes: (Int) -> Unit,
    onSelectStudyMinutes: (Int) -> Unit,
    onStartPause: () -> Unit,
    onReset: () -> Unit
) {
    val accentColor = when (mode) {
        FocusModeType.POMODORO -> if (uiState.isFocusMode) SoftLavender else SageGreen
        FocusModeType.QUICK_SPRINT -> WarmPeach
        FocusModeType.STUDY_TIME -> SageGreen
        FocusModeType.NONE -> SoftLavender
    }

    val progress = if (uiState.totalMillis > 0L) {
        (uiState.remainingMillis.toFloat() / uiState.totalMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val timeFormatted = formatCountdown(uiState.remainingMillis)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header + Back button when idle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!uiState.isRunning) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onBackToModes)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MutedPeriwinkle,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Modes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedPeriwinkle
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            Text(
                text = mode.displayTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite
            )

            Spacer(modifier = Modifier.width(48.dp))
        }

        // Mode-specific top selector (Pomodoro Focus/Break OR Quick Sprint/Study presets)
        if (mode == FocusModeType.POMODORO) {
            Surface(shape = RoundedCornerShape(50), color = SlateNavy) {
                Row(modifier = Modifier.padding(4.dp)) {
                    ModePill(
                        label = "Focus • ${focusMinutes}m",
                        selected = uiState.isFocusMode,
                        selectedColor = SoftLavender,
                        onClick = { onSwitchPomodoroPhase(true) }
                    )
                    ModePill(
                        label = "Break • ${breakMinutes}m",
                        selected = !uiState.isFocusMode,
                        selectedColor = SageGreen,
                        onClick = { onSwitchPomodoroPhase(false) }
                    )
                }
            }
        } else if (mode == FocusModeType.QUICK_SPRINT && !uiState.isRunning) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(15, 20).forEach { mins ->
                    PresetDurationChip(
                        minutes = mins,
                        selected = quickSprintMinutes == mins,
                        accentColor = WarmPeach,
                        onClick = { onSelectQuickSprintMinutes(mins) }
                    )
                }
            }
        } else if (mode == FocusModeType.STUDY_TIME && !uiState.isRunning) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(45, 60, 90).forEach { mins ->
                    PresetDurationChip(
                        minutes = mins,
                        selected = studyMinutes == mins,
                        accentColor = SageGreen,
                        onClick = { onSelectStudyMinutes(mins) }
                    )
                }
            }
        }

        // Glowing Circular Progress Ring
        Box(
            modifier = Modifier.size(250.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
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

                drawArc(
                    color = SlateNavy,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (progress > 0f) {
                    drawArc(
                        color = accentColor.copy(alpha = 0.28f),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = glowStroke, cap = StrokeCap.Round)
                    )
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
                    fontSize = 50.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite,
                    letterSpacing = 2.sp
                )
                Text(
                    text = when {
                        !uiState.isRunning -> "READY"
                        mode == FocusModeType.POMODORO && !uiState.isFocusMode -> "BREATHE"
                        mode == FocusModeType.STUDY_TIME -> "STUDYING"
                        else -> "STAY FOCUSED"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedPeriwinkle,
                    letterSpacing = 1.5.sp
                )
            }
        }

        // Start / Pause + Reset buttons
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onStartPause,
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(54.dp),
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

            TextButton(onClick = onReset) {
                Text(
                    text = "Reset Timer",
                    color = MutedPeriwinkle,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Mode-specific customization sliders when idle
        if (!uiState.isRunning && mode == FocusModeType.POMODORO) {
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
                        onValueChange = { onUpdateFocusMinutes(it.roundToInt().coerceIn(1, 90)) },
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
                        onValueChange = { onUpdateBreakMinutes(it.roundToInt().coerceIn(1, 30)) },
                        valueRange = 1f..30f,
                        colors = SliderDefaults.colors(
                            thumbColor = SageGreen,
                            activeTrackColor = SageGreen,
                            inactiveTrackColor = MidnightNavy
                        )
                    )
                }
            }
        } else if (!uiState.isRunning && mode == FocusModeType.STUDY_TIME) {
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
                        text = "Study Duration: $studyMinutes min",
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispOffWhite
                    )
                    Slider(
                        value = studyMinutes.toFloat(),
                        onValueChange = { onSelectStudyMinutes(it.roundToInt().coerceIn(15, 180)) },
                        valueRange = 15f..180f,
                        colors = SliderDefaults.colors(
                            thumbColor = SageGreen,
                            activeTrackColor = SageGreen,
                            inactiveTrackColor = MidnightNavy
                        )
                    )
                    Text(
                        text = "Social apps locked • YouTube study open • Calls & Alarms allowed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPeriwinkle
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetDurationChip(
    minutes: Int,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = "${minutes}m",
                fontWeight = FontWeight.SemiBold
            )
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = SlateNavy,
            labelColor = MutedPeriwinkle,
            selectedContainerColor = accentColor,
            selectedLabelColor = MidnightNavy
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = SlateNavyLight
        )
    )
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
