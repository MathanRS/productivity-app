package com.focusguard.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.QueryStats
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusguard.app.data.AppUsageItem
import com.focusguard.app.data.FocusHistoryDbHelper
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.data.UsageStatsRepository
import com.focusguard.app.logic.UsageLedgerLogic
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

private enum class UsagePeriod(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

@Composable
fun UsageScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val dbHelper = remember(context) { FocusHistoryDbHelper(context) }

    var hasPermission by remember { mutableStateOf(UsageStatsRepository.hasUsagePermission(context)) }
    var selectedPeriod by remember { mutableStateOf(UsagePeriod.DAY) }

    var dayOffset by remember { mutableIntStateOf(0) } // 0 = today, -1 = yesterday, down to -364
    var weekOffset by remember { mutableIntStateOf(0) } // 0 = current 7d window
    var selectedWeekBarIdx by remember { mutableIntStateOf(6) } // 0..6 within active week
    var monthOffset by remember { mutableIntStateOf(0) } // 0 = current month, down to -11
    var syncTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = UsageStatsRepository.hasUsagePermission(context)
                hasPermission = granted
                if (granted) {
                    UsageStatsRepository.syncTodayAndRecentHistory(context, prefs, dbHelper)
                    syncTick += 1
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val todayKey = remember(syncTick) {
        UsageStatsRepository.formatDateKey(System.currentTimeMillis())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Screen Time",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite
            )
            Text(
                text = "1-year local history • uninstall-proof",
                style = MaterialTheme.typography.bodyLarge,
                color = MutedPeriwinkle
            )
        }

        if (!hasPermission) {
            UsagePermissionCard(
                onEnable = { PermissionNavigator.openUsageAccessSettings(context) }
            )
        } else {
            // Day / Week / Month Switcher
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                color = SlateNavy
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    UsagePeriod.entries.forEach { period ->
                        val selected = selectedPeriod == period
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) SoftLavender else Color.Transparent)
                                .clickable { selectedPeriod = period }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = period.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) MidnightNavy else MutedPeriwinkle
                            )
                        }
                    }
                }
            }

            when (selectedPeriod) {
                UsagePeriod.DAY -> {
                    val targetCal = remember(dayOffset, syncTick) {
                        Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, dayOffset)
                        }
                    }
                    val targetDateKey = UsageStatsRepository.formatDateKey(targetCal.timeInMillis)
                    val items = remember(targetDateKey, syncTick) {
                        if (targetDateKey == todayKey) {
                            UsageStatsRepository.getTodayUsageSummary(context, prefs).apps
                        } else {
                            dbHelper.getUsageForDate(targetDateKey)
                        }
                    }
                    val totalMs = items.sumOf { it.durationMs }

                    PeriodNavigatorRow(
                        label = formatDayLabel(dayOffset, targetCal),
                        canGoPrev = dayOffset > -364,
                        canGoNext = dayOffset < 0,
                        onPrev = { dayOffset -= 1 },
                        onNext = { dayOffset += 1 }
                    )

                    TotalSummaryCard(
                        title = if (dayOffset == 0) "Today's Total Screen Time" else "Daily Total Screen Time",
                        totalMs = totalMs,
                        secondaryText = null
                    )

                    AppUsageList(items = items, totalMs = totalMs)
                }

                UsagePeriod.WEEK -> {
                    val weekDays = remember(weekOffset, syncTick) {
                        buildWeekDates(weekOffset)
                    }
                    val startKey = weekDays.first().first
                    val endKey = weekDays.last().first
                    val totalsByDate = remember(startKey, endKey, syncTick) {
                        val stored = dbHelper.getDailyTotalsInRange(startKey, endKey).toMutableMap()
                        if (todayKey in startKey..endKey) {
                            stored[todayKey] = UsageStatsRepository.getTodayUsageSummary(context, prefs).totalMs
                        }
                        stored
                    }
                    val barValues = weekDays.map { (key, _) -> totalsByDate[key] ?: 0L }
                    val weekTotalMs = barValues.sum()
                    val activeDaysCount = barValues.count { it > 0L }.coerceAtLeast(1)
                    val selectedDateKey = weekDays[selectedWeekBarIdx.coerceIn(0, 6)].first
                    val selectedDayItems = remember(selectedDateKey, syncTick) {
                        if (selectedDateKey == todayKey) {
                            UsageStatsRepository.getTodayUsageSummary(context, prefs).apps
                        } else {
                            dbHelper.getUsageForDate(selectedDateKey)
                        }
                    }

                    PeriodNavigatorRow(
                        label = "${weekDays.first().second} – ${weekDays.last().second}",
                        canGoPrev = weekOffset > -51,
                        canGoNext = weekOffset < 0,
                        onPrev = {
                            weekOffset -= 1
                            selectedWeekBarIdx = 6
                        },
                        onNext = {
                            weekOffset += 1
                            selectedWeekBarIdx = 6
                        }
                    )

                    TotalSummaryCard(
                        title = "Weekly Screen Time",
                        totalMs = weekTotalMs,
                        secondaryText = "Avg ${UsageLedgerLogic.formatScreenTime(weekTotalMs / activeDaysCount)} / day"
                    )

                    // 7-day interactive vertical bar chart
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
                            Text(
                                text = "Tap a day to inspect (${weekDays[selectedWeekBarIdx].third})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedPeriwinkle
                            )
                            WeeklyBarChart(
                                labels = weekDays.map { it.third },
                                valuesMs = barValues,
                                selectedIndex = selectedWeekBarIdx,
                                onSelectIndex = { selectedWeekBarIdx = it }
                            )
                        }
                    }

                    AppUsageList(
                        items = selectedDayItems,
                        totalMs = selectedDayItems.sumOf { it.durationMs }
                    )
                }

                UsagePeriod.MONTH -> {
                    val monthCal = remember(monthOffset, syncTick) {
                        Calendar.getInstance().apply {
                            set(Calendar.DAY_OF_MONTH, 1)
                            add(Calendar.MONTH, monthOffset)
                        }
                    }
                    val monthDays = remember(monthOffset, syncTick) {
                        buildMonthDateKeys(monthCal)
                    }
                    val totalsByDate = remember(monthDays.first(), monthDays.last(), syncTick) {
                        val stored = dbHelper.getDailyTotalsInRange(monthDays.first(), monthDays.last()).toMutableMap()
                        if (todayKey in monthDays.first()..monthDays.last()) {
                            stored[todayKey] = UsageStatsRepository.getTodayUsageSummary(context, prefs).totalMs
                        }
                        stored
                    }
                    val dailyValues = monthDays.map { totalsByDate[it] ?: 0L }
                    val monthTotalMs = dailyValues.sum()
                    val activeDays = dailyValues.count { it > 0L }.coerceAtLeast(1)
                    val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.US).format(monthCal.time)

                    PeriodNavigatorRow(
                        label = monthTitle,
                        canGoPrev = monthOffset > -11,
                        canGoNext = monthOffset < 0,
                        onPrev = { monthOffset -= 1 },
                        onNext = { monthOffset += 1 }
                    )

                    TotalSummaryCard(
                        title = "$monthTitle Total",
                        totalMs = monthTotalMs,
                        secondaryText = "Avg ${UsageLedgerLogic.formatScreenTime(monthTotalMs / activeDays)} / active day"
                    )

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
                            Text(
                                text = "Daily Screen Time (Day 1 – ${monthDays.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedPeriwinkle
                            )
                            MonthlyBarChart(valuesMs = dailyValues)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsagePermissionCard(onEnable: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SlateNavy
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(WarmPeach.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueryStats,
                        contentDescription = null,
                        tint = WarmPeach,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Usage Access Needed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispOffWhite
                    )
                    Text(
                        text = "Grant Usage Access to view your screen time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPeriwinkle
                    )
                }
            }

            Button(
                onClick = onEnable,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftLavender,
                    contentColor = MidnightNavy
                ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Enable Usage Access",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun PeriodNavigatorRow(
    label: String,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onPrev, enabled = canGoPrev) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = "Previous",
                tint = if (canGoPrev) CrispOffWhite else MutedPeriwinkle.copy(alpha = 0.35f)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = CrispOffWhite
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Next",
                tint = if (canGoNext) CrispOffWhite else MutedPeriwinkle.copy(alpha = 0.35f)
            )
        }
    }
}

@Composable
private fun TotalSummaryCard(
    title: String,
    totalMs: Long,
    secondaryText: String?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SlateNavy
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MutedPeriwinkle
                )
                Text(
                    text = UsageLedgerLogic.formatScreenTime(totalMs),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite
                )
                if (secondaryText != null) {
                    Text(
                        text = secondaryText,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLavender
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SoftLavender.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = SoftLavender,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun WeeklyBarChart(
    labels: List<String>,
    valuesMs: List<Long>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit
) {
    val maxMs = (valuesMs.maxOrNull() ?: 0L).coerceAtLeast(1L)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        valuesMs.forEachIndexed { index, value ->
            val ratio = (value.toFloat() / maxMs.toFloat()).coerceIn(0.05f, 1f)
            val isSelected = index == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { onSelectIndex(index) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .fillMaxHeight(if (value == 0L) 0.06f else ratio)
                    ) {
                        drawRoundRect(
                            color = if (isSelected) SoftLavender else SoftLavender.copy(alpha = 0.45f),
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
                Text(
                    text = labels[index],
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 11.sp,
                    color = if (isSelected) CrispOffWhite else MutedPeriwinkle,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MonthlyBarChart(valuesMs: List<Long>) {
    val maxMs = (valuesMs.maxOrNull() ?: 0L).coerceAtLeast(1L)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
        ) {
            val count = valuesMs.size.coerceAtLeast(1)
            val slotWidth = size.width / count
            val barWidth = (slotWidth * 0.62f).coerceAtLeast(4f)
            valuesMs.forEachIndexed { index, value ->
                val ratio = if (value == 0L) 0.04f else (value.toFloat() / maxMs.toFloat()).coerceIn(0.06f, 1f)
                val barHeight = size.height * ratio
                val left = (index * slotWidth) + ((slotWidth - barWidth) / 2f)
                drawRoundRect(
                    color = if (value > 0L) SoftLavender else SoftLavender.copy(alpha = 0.25f),
                    topLeft = Offset(left, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("1", style = MaterialTheme.typography.labelSmall, color = MutedPeriwinkle)
            Text("${valuesMs.size / 2}", style = MaterialTheme.typography.labelSmall, color = MutedPeriwinkle)
            Text("${valuesMs.size}", style = MaterialTheme.typography.labelSmall, color = MutedPeriwinkle)
        }
    }
}

@Composable
private fun AppUsageList(
    items: List<AppUsageItem>,
    totalMs: Long
) {
    if (items.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SlateNavy
        ) {
            Text(
                text = "No app activity recorded for this day.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedPeriwinkle,
                modifier = Modifier.padding(20.dp)
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { it.packageName }) { item ->
                AppUsageRowCard(item = item, totalMs = totalMs)
            }
        }
    }
}

@Composable
private fun AppUsageRowCard(
    item: AppUsageItem,
    totalMs: Long
) {
    val fraction = if (totalMs > 0L) {
        (item.durationMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = CrispOffWhite,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = UsageLedgerLogic.formatScreenTime(item.durationMs),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SoftLavender
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MidnightNavy.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(SoftLavender)
                )
            }
        }
    }
}

private fun formatDayLabel(dayOffset: Int, cal: Calendar): String {
    return when (dayOffset) {
        0 -> "Today"
        -1 -> "Yesterday"
        else -> SimpleDateFormat("MMM d, yyyy", Locale.US).format(cal.time)
    }
}

private fun buildWeekDates(weekOffset: Int): List<Triple<String, String, String>> {
    val shortDateFmt = SimpleDateFormat("MMM d", Locale.US)
    val dayOfWeekFmt = SimpleDateFormat("EEE", Locale.US)
    val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, (weekOffset * 7) - 6)
    }
    return (0..6).map {
        val key = UsageStatsRepository.formatDateKey(cal.timeInMillis)
        val shortDate = shortDateFmt.format(cal.time)
        val dow = dayOfWeekFmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        Triple(key, shortDate, dow)
    }
}

private fun buildMonthDateKeys(monthCal: Calendar): List<String> {
    val maxDay = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cal = (monthCal.clone() as Calendar).apply {
        set(Calendar.DAY_OF_MONTH, 1)
    }
    return (1..maxDay).map {
        val key = UsageStatsRepository.formatDateKey(cal.timeInMillis)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        key
    }
}
