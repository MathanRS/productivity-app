package com.focusguard.app.ui

import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusguard.app.data.FocusPrefs
import kotlin.math.roundToInt

private data class InstalledAppItem(
    val packageName: String,
    val label: String
)

@Composable
fun AppLimitsScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    var sessionLimitMinutes by remember { mutableIntStateOf(prefs.sessionLimitMinutes) }
    var freezeMinutes by remember { mutableIntStateOf(prefs.freezeDurationMinutes) }
    var monitoredPackages by remember { mutableStateOf(prefs.monitoredPackages) }

    val installedApps = remember(monitoredPackages) {
        loadInstalledApps(context.packageManager, context.packageName, monitoredPackages)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "App Limits & Cooldown",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Max Continuous Session: $sessionLimitMinutes min",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = sessionLimitMinutes.toFloat(),
                        onValueChange = {
                            val value = it.roundToInt().coerceIn(1, 60)
                            sessionLimitMinutes = value
                            prefs.sessionLimitMinutes = value
                        },
                        valueRange = 1f..60f
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Freeze / Cooldown Duration: $freezeMinutes min",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Slider(
                        value = freezeMinutes.toFloat(),
                        onValueChange = {
                            val value = it.roundToInt().coerceIn(1, 120)
                            freezeMinutes = value
                            prefs.freezeDurationMinutes = value
                        },
                        valueRange = 1f..120f
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Monitored Apps (${monitoredPackages.size} selected)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        items(installedApps, key = { it.packageName }) { app ->
            val isChecked = app.packageName in monitoredPackages
            val remainingFreeze = prefs.getRemainingFreezeMillis(app.packageName)

            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (remainingFreeze > 0L) {
                            val mins = (remainingFreeze / 60_000L) + 1
                            Text(
                                text = "Frozen (~${mins}m left)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            val updated = monitoredPackages.toMutableSet()
                            if (checked) updated.add(app.packageName) else updated.remove(app.packageName)
                            monitoredPackages = updated
                            prefs.monitoredPackages = updated
                        }
                    )
                }
            }
        }
    }
}

private fun loadInstalledApps(
    pm: PackageManager,
    ownPackage: String,
    monitoredPackages: Set<String>
): List<InstalledAppItem> {
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    return pm.queryIntentActivities(intent, 0)
        .asSequence()
        .mapNotNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == ownPackage) return@mapNotNull null
            val label = resolveInfo.loadLabel(pm)?.toString() ?: pkg
            InstalledAppItem(pkg, label)
        }
        .distinctBy { it.packageName }
        .sortedWith(
            compareByDescending<InstalledAppItem> { it.packageName in monitoredPackages }
                .thenBy { it.label.lowercase() }
        )
        .toList()
}
