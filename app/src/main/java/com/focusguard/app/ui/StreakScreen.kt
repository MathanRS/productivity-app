package com.focusguard.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusguard.app.data.BedtimeStreakRecord
import com.focusguard.app.data.FocusHistoryDbHelper
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.data.UsageStatsRepository
import com.focusguard.app.logic.BedtimeStreakLogic
import com.focusguard.app.logic.StreakStatus
import com.focusguard.app.ui.theme.CrispOffWhite
import com.focusguard.app.ui.theme.MidnightNavy
import com.focusguard.app.ui.theme.MutedPeriwinkle
import com.focusguard.app.ui.theme.SlateNavy
import com.focusguard.app.ui.theme.SoftLavender
import com.focusguard.app.ui.theme.WarmPeach
import com.focusguard.app.util.PermissionNavigator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val StreakBlue = Color(0xFF4DA6FF)
private val StreakRed = Color(0xFFFF5C5C)

@Composable
fun StreakScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val dbHelper = remember(context) { FocusHistoryDbHelper(context) }

    var hasPermission by remember { mutableStateOf(UsageStatsRepository.hasUsagePermission(context)) }
    var streakMap by remember { mutableStateOf<Map<String, BedtimeStreakRecord>>(emptyMap()) }
    var monthOffset by remember { mutableIntStateOf(0) }

    val todayKey = remember {
        UsageStatsRepository.formatDateKey(System.currentTimeMillis())
    }
    val installDateKey = remember {
        prefs.ensureInstallDate(todayKey)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = UsageStatsRepository.hasUsagePermission(context)
                hasPermission = granted
                if (granted) {
                    UsageStatsRepository.syncTodayAndRecentHistory(context, prefs, dbHelper)
                }
                streakMap = dbHelper.getAllBedtimeStreaks()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val orderedStatuses = remember(streakMap, installDateKey) {
        streakMap.values
            .filter { it.date >= installDateKey }
            .sortedBy { it.date }
            .map { it.status }
    }
    val summary = remember(orderedStatuses) {
        BedtimeStreakLogic.computeStreaks(orderedStatuses)
    }

    val installMonthOffset = remember(installDateKey) {
        computeMonthsSinceInstall(installDateKey)
    }

    val displayedMonthCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.US).format(displayedMonthCal.time)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Bedtime Streak",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite
                )
                Text(
                    text = "10:00 PM – 4:00 AM phone-free nights",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedPeriwinkle
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SlateNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = StreakBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        if (!hasPermission) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = WarmPeach.copy(alpha = 0.14f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Enable Usage Access to track 10 PM – 4 AM bedtime streaks.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispOffWhite
                    )
                    Button(
                        onClick = { PermissionNavigator.openUsageAccessSettings(context) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmPeach,
                            contentColor = MidnightNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Enable Usage Access", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Top Summary Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SlateNavy
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Current Streak",
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedPeriwinkle
                    )
                    Text(
                        text = "${summary.currentStreak} ${if (summary.currentStreak == 1) "Night" else "Nights"}",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = StreakBlue
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Best Streak",
                        style = MaterialTheme.typography.labelLarge,
                        color = MutedPeriwinkle
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "${summary.bestStreak}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrispOffWhite
                        )
                    }
                }
            }
        }

        // Monthly Calendar Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SlateNavy
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val canGoPrev = monthOffset > -installMonthOffset
                val canGoNext = monthOffset < 0

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { monthOffset -= 1 }, enabled = canGoPrev) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous Month",
                            tint = if (canGoPrev) CrispOffWhite else MutedPeriwinkle.copy(alpha = 0.3f)
                        )
                    }
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispOffWhite
                    )
                    IconButton(onClick = { monthOffset += 1 }, enabled = canGoNext) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next Month",
                            tint = if (canGoNext) CrispOffWhite else MutedPeriwinkle.copy(alpha = 0.3f)
                        )
                    }
                }

                // Weekday Header Row (Mon - Sun)
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                        Text(
                            text = day,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedPeriwinkle
                        )
                    }
                }

                CalendarMonthGrid(
                    monthCal = displayedMonthCal,
                    installDateKey = installDateKey,
                    todayKey = todayKey,
                    streakMap = streakMap
                )

                // Legend
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = StreakBlue, label = "Clean (≤2m)")
                    LegendDot(color = StreakRed, label = "Broken (>2m)")
                    Text(
                        text = "Calls & Alarms exempt",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedPeriwinkle
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthGrid(
    monthCal: Calendar,
    installDateKey: String,
    todayKey: String,
    streakMap: Map<String, BedtimeStreakRecord>
) {
    val firstDayOfMonth = (monthCal.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    // Convert Sunday=1..Saturday=7 to Monday-first offset 0..6
    val dayOfWeek = firstDayOfMonth.get(Calendar.DAY_OF_WEEK)
    val leadingBlanks = (dayOfWeek + 5) % 7
    val daysInMonth = firstDayOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCells = leadingBlanks + daysInMonth
    val rows = (totalCells + 6) / 7

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (col in 0 until 7) {
                    val cellIndex = (row * 7) + col
                    val dayNum = cellIndex - leadingBlanks + 1
                    if (dayNum < 1 || dayNum > daysInMonth) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val cellCal = (firstDayOfMonth.clone() as Calendar).apply {
                            set(Calendar.DAY_OF_MONTH, dayNum)
                        }
                        val dateKey = UsageStatsRepository.formatDateKey(cellCal.timeInMillis)
                        val isBeforeInstall = dateKey < installDateKey
                        val isFutureOrCurrentNight = dateKey >= todayKey
                        val record = streakMap[dateKey]

                        val bgColor = when {
                            isBeforeInstall || isFutureOrCurrentNight -> Color.Transparent
                            record?.status == StreakStatus.BLUE -> StreakBlue
                            record?.status == StreakStatus.RED -> StreakRed
                            else -> MidnightNavy.copy(alpha = 0.45f)
                        }
                        val textColor = when {
                            isBeforeInstall || isFutureOrCurrentNight -> MutedPeriwinkle.copy(alpha = 0.35f)
                            record != null -> Color.White
                            else -> MutedPeriwinkle
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(bgColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayNum.toString(),
                                fontSize = 13.sp,
                                fontWeight = if (record != null) FontWeight.Bold else FontWeight.Medium,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CrispOffWhite
        )
    }
}

private fun computeMonthsSinceInstall(installDateKey: String): Int {
    val installCal = UsageStatsRepository.parseDateKey(installDateKey) ?: return 0
    val nowCal = Calendar.getInstance()
    val yearDiff = nowCal.get(Calendar.YEAR) - installCal.get(Calendar.YEAR)
    val monthDiff = nowCal.get(Calendar.MONTH) - installCal.get(Calendar.MONTH)
    return ((yearDiff * 12) + monthDiff).coerceAtLeast(0)
}
