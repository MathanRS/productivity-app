package com.focusguard.app.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusguard.app.data.AppUsageItem
import com.focusguard.app.data.DailyUsageSummary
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

@Composable
fun UsageScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember { mutableStateOf(UsageStatsRepository.hasUsagePermission(context)) }
    var summary by remember {
        mutableStateOf(
            if (hasPermission) UsageStatsRepository.getTodayUsageSummary(context, prefs)
            else DailyUsageSummary(0L, emptyList())
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = UsageStatsRepository.hasUsagePermission(context)
                hasPermission = granted
                if (granted) {
                    summary = UsageStatsRepository.getTodayUsageSummary(context, prefs)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Screen Time",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite
            )
            Text(
                text = "Uninstall-proof daily usage ledger",
                style = MaterialTheme.typography.bodyLarge,
                color = MutedPeriwinkle
            )
        }

        if (!hasPermission) {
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
                        onClick = { PermissionNavigator.openUsageAccessSettings(context) },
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
        } else {
            // Today's Total Screen Time Summary Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SlateNavy
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Today's Total Screen Time",
                            style = MaterialTheme.typography.labelLarge,
                            color = MutedPeriwinkle
                        )
                        Text(
                            text = UsageLedgerLogic.formatScreenTime(summary.totalMs),
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrispOffWhite
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SoftLavender.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            if (summary.apps.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = SlateNavy
                ) {
                    Text(
                        text = "No app activity recorded yet today.",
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
                    items(summary.apps, key = { it.packageName }) { item ->
                        AppUsageRowCard(item = item, totalMs = summary.totalMs)
                    }
                }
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
