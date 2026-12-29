package com.focusguard.app.ui

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.focusguard.app.logic.FreezeTimerLogic
import com.focusguard.app.service.FocusAccessibilityService
import com.focusguard.app.ui.theme.CrispOffWhite
import com.focusguard.app.ui.theme.MidnightNavy
import com.focusguard.app.ui.theme.MutedPeriwinkle
import com.focusguard.app.ui.theme.SageGreen
import com.focusguard.app.ui.theme.SlateNavy
import com.focusguard.app.ui.theme.SlateNavyLight
import com.focusguard.app.ui.theme.SoftCoral
import com.focusguard.app.ui.theme.SoftLavender
import com.focusguard.app.ui.theme.WarmPeach
import java.util.Calendar
import kotlin.math.roundToInt

private data class OtherAppItem(
    val packageName: String,
    val label: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isAccessibilityEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    var isNotificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }

    var sessionLimitMinutes by remember { mutableIntStateOf(prefs.sessionLimitMinutes) }
    var freezeDurationMinutes by remember { mutableIntStateOf(prefs.freezeDurationMinutes) }
    var monitoredPackages by remember { mutableStateOf(prefs.monitoredPackages) }

    var blockIgReels by remember { mutableStateOf(prefs.blockInstagramReels) }
    var blockIgStories by remember { mutableStateOf(prefs.blockInstagramStories) }
    var blockYtShorts by remember { mutableStateOf(prefs.blockYouTubeShorts) }

    var activeFreezes by remember { mutableStateOf(prefs.getActiveFreezes()) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showOtherAppsSheet by remember { mutableStateOf(false) }

    var igExpanded by remember { mutableStateOf(true) }
    var ytExpanded by remember { mutableStateOf(true) }
    var xExpanded by remember { mutableStateOf(false) }
    var waExpanded by remember { mutableStateOf(false) }

    val greeting = remember {
        FreezeTimerLogic.getGreetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationsGranted = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = isAccessibilityServiceEnabled(context)
                isNotificationsGranted = hasNotificationPermission(context)
                activeFreezes = prefs.getActiveFreezes()
                monitoredPackages = prefs.monitoredPackages
                sessionLimitMinutes = prefs.sessionLimitMinutes
                freezeDurationMinutes = prefs.freezeDurationMinutes
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val showPermissionBanner = !isAccessibilityEnabled || !isNotificationsGranted

    fun setMonitored(pkg: String, enabled: Boolean) {
        prefs.setPackageMonitored(pkg, enabled)
        monitoredPackages = prefs.monitoredPackages
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Greeting
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite
            )
            Text(
                text = "Stay in control of your focus",
                style = MaterialTheme.typography.bodyLarge,
                color = MutedPeriwinkle
            )
        }

        // Compact Permission Banner (hidden once Accessibility & Notifications are granted)
        AnimatedVisibility(visible = showPermissionBanner) {
            CompactPermissionBanner(
                needsAccessibility = !isAccessibilityEnabled,
                needsNotifications = !isNotificationsGranted,
                onEnableAccessibility = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                onEnableNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }

        // Global Timer Pill Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SoftLavender.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = SoftLavender,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Global Scroll Rule",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedPeriwinkle
                        )
                        Text(
                            text = "$sessionLimitMinutes min scroll → $freezeDurationMinutes min freeze",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = CrispOffWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showTimerDialog = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SoftLavender,
                        contentColor = MidnightNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Edit",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Text(
            text = "Protected Apps",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = CrispOffWhite,
            modifier = Modifier.padding(top = 4.dp)
        )

        // Featured App 1: Instagram
        val igFrozen = activeFreezes.containsKey(FocusPrefs.PKG_INSTAGRAM)
        val igMonitored = FocusPrefs.PKG_INSTAGRAM in monitoredPackages
        FeaturedAppCard(
            name = "Instagram",
            subtitle = buildInstagramSubtitle(blockIgReels, blockIgStories, igMonitored, sessionLimitMinutes),
            icon = Icons.Rounded.PhotoCamera,
            badgeColor = SoftCoral,
            isFrozen = igFrozen,
            expanded = igExpanded,
            onToggleExpand = { igExpanded = !igExpanded }
        ) {
            SilentSwitchRow(
                label = "Block Reels",
                description = "Blocks Reels tab without touching Home feed",
                checked = blockIgReels,
                onCheckedChange = {
                    blockIgReels = it
                    prefs.blockInstagramReels = it
                }
            )
            SilentSwitchRow(
                label = "Block Stories",
                description = "Blocks the Stories viewer separately",
                checked = blockIgStories,
                onCheckedChange = {
                    blockIgStories = it
                    prefs.blockInstagramStories = it
                }
            )
            SilentSwitchRow(
                label = "${sessionLimitMinutes}m Scroll Limit",
                description = "Triggers ${freezeDurationMinutes}m cooldown",
                checked = igMonitored,
                onCheckedChange = { setMonitored(FocusPrefs.PKG_INSTAGRAM, it) }
            )
        }

        // Featured App 2: YouTube
        val ytFrozen = activeFreezes.containsKey(FocusPrefs.PKG_YOUTUBE)
        val ytMonitored = FocusPrefs.PKG_YOUTUBE in monitoredPackages
        FeaturedAppCard(
            name = "YouTube",
            subtitle = buildYouTubeSubtitle(blockYtShorts, ytMonitored, sessionLimitMinutes),
            icon = Icons.Rounded.PlayArrow,
            badgeColor = WarmPeach,
            isFrozen = ytFrozen,
            expanded = ytExpanded,
            onToggleExpand = { ytExpanded = !ytExpanded }
        ) {
            SilentSwitchRow(
                label = "Block Shorts",
                description = "Keeps Search & long-form videos open",
                checked = blockYtShorts,
                onCheckedChange = {
                    blockYtShorts = it
                    prefs.blockYouTubeShorts = it
                }
            )
            SilentSwitchRow(
                label = "${sessionLimitMinutes}m Scroll Limit",
                description = "Triggers ${freezeDurationMinutes}m cooldown",
                checked = ytMonitored,
                onCheckedChange = { setMonitored(FocusPrefs.PKG_YOUTUBE, it) }
            )
        }

        // Featured App 3: X (Twitter)
        val xFrozen = activeFreezes.containsKey(FocusPrefs.PKG_X)
        val xMonitored = FocusPrefs.PKG_X in monitoredPackages
        FeaturedAppCard(
            name = "X (Twitter)",
            subtitle = if (xMonitored) "${sessionLimitMinutes}m Scroll Limit active" else "Not limited",
            icon = Icons.Rounded.AlternateEmail,
            badgeColor = SoftLavender,
            isFrozen = xFrozen,
            expanded = xExpanded,
            onToggleExpand = { xExpanded = !xExpanded }
        ) {
            SilentSwitchRow(
                label = "${sessionLimitMinutes}m Scroll Limit",
                description = "Triggers ${freezeDurationMinutes}m cooldown",
                checked = xMonitored,
                onCheckedChange = { setMonitored(FocusPrefs.PKG_X, it) }
            )
        }

        // Featured App 4: WhatsApp
        val waFrozen = activeFreezes.containsKey(FocusPrefs.PKG_WHATSAPP)
        val waMonitored = FocusPrefs.PKG_WHATSAPP in monitoredPackages
        FeaturedAppCard(
            name = "WhatsApp",
            subtitle = if (waMonitored) "${sessionLimitMinutes}m Scroll Limit active" else "Not limited",
            icon = Icons.Rounded.ChatBubble,
            badgeColor = SageGreen,
            isFrozen = waFrozen,
            expanded = waExpanded,
            onToggleExpand = { waExpanded = !waExpanded }
        ) {
            SilentSwitchRow(
                label = "${sessionLimitMinutes}m Scroll Limit",
                description = "Triggers ${freezeDurationMinutes}m cooldown",
                checked = waMonitored,
                onCheckedChange = { setMonitored(FocusPrefs.PKG_WHATSAPP, it) }
            )
        }

        // Manage Other Apps button
        val extraCount = monitoredPackages.count { it !in FocusPrefs.FEATURED_PACKAGES }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable { showOtherAppsSheet = true },
            shape = RoundedCornerShape(20.dp),
            color = SlateNavy.copy(alpha = 0.7f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = SoftLavender,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (extraCount > 0) {
                        "Manage Other Apps ($extraCount selected)"
                    } else {
                        "Manage Other Apps"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = SoftLavender
                )
            }
        }
    }

    // Edit Global Timer Dialog
    if (showTimerDialog) {
        EditTimerDialog(
            initialSessionMinutes = sessionLimitMinutes,
            initialFreezeMinutes = freezeDurationMinutes,
            onDismiss = { showTimerDialog = false },
            onSave = { newSession, newFreeze ->
                sessionLimitMinutes = newSession
                freezeDurationMinutes = newFreeze
                prefs.sessionLimitMinutes = newSession
                prefs.freezeDurationMinutes = newFreeze
                showTimerDialog = false
            }
        )
    }

    // Manage Other Installed Apps Sheet
    if (showOtherAppsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var searchQuery by remember { mutableStateOf("") }
        val otherApps = remember {
            loadOtherInstalledApps(context.packageManager, context.packageName)
        }
        val filteredApps = remember(searchQuery, otherApps, monitoredPackages) {
            otherApps
                .filter {
                    searchQuery.isBlank() ||
                        it.label.contains(searchQuery, ignoreCase = true) ||
                        it.packageName.contains(searchQuery, ignoreCase = true)
                }
                .sortedWith(
                    compareByDescending<OtherAppItem> { it.packageName in monitoredPackages }
                        .thenBy { it.label.lowercase() }
                )
        }

        ModalBottomSheet(
            onDismissRequest = { showOtherAppsSheet = false },
            sheetState = sheetState,
            containerColor = SlateNavy,
            contentColor = CrispOffWhite,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Manage Other Apps",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite
                )
                Text(
                    text = "Apply the ${sessionLimitMinutes}m limit → ${freezeDurationMinutes}m freeze",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedPeriwinkle
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search apps...", color = MutedPeriwinkle) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MutedPeriwinkle
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SoftLavender,
                        unfocusedBorderColor = SlateNavyLight,
                        focusedTextColor = CrispOffWhite,
                        unfocusedTextColor = CrispOffWhite,
                        cursorColor = SoftLavender,
                        focusedContainerColor = MidnightNavy.copy(alpha = 0.5f),
                        unfocusedContainerColor = MidnightNavy.copy(alpha = 0.35f)
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val checked = app.packageName in monitoredPackages
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { setMonitored(app.packageName, !checked) },
                            shape = RoundedCornerShape(16.dp),
                            color = MidnightNavy.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CrispOffWhite
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedPeriwinkle
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { setMonitored(app.packageName, it) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = SoftLavender,
                                        uncheckedColor = MutedPeriwinkle,
                                        checkmarkColor = MidnightNavy
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactPermissionBanner(
    needsAccessibility: Boolean,
    needsNotifications: Boolean,
    onEnableAccessibility: () -> Unit,
    onEnableNotifications: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = WarmPeach.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = WarmPeach,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Finish setup to activate protection",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = CrispOffWhite
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (needsAccessibility) {
                    Button(
                        onClick = onEnableAccessibility,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmPeach,
                            contentColor = MidnightNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Accessibility", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (needsNotifications) {
                    Button(
                        onClick = onEnableNotifications,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SoftLavender,
                            contentColor = MidnightNavy
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Notifications", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedAppCard(
    name: String,
    subtitle: String,
    icon: ImageVector,
    badgeColor: Color,
    isFrozen: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SlateNavy
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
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
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(badgeColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CrispOffWhite
                            )
                            if (isFrozen) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(SoftCoral.copy(alpha = 0.22f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Frozen",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftCoral,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedPeriwinkle
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MutedPeriwinkle
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HorizontalDivider(
                        color = SlateNavyLight,
                        thickness = 1.dp,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    content()
                }
            }
        }
    }
}

@Composable
private fun SilentSwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = CrispOffWhite
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MutedPeriwinkle
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = CrispOffWhite,
                checkedTrackColor = SoftLavender,
                uncheckedThumbColor = MutedPeriwinkle,
                uncheckedTrackColor = MidnightNavy.copy(alpha = 0.6f),
                uncheckedBorderColor = SlateNavyLight
            )
        )
    }
}

@Composable
private fun EditTimerDialog(
    initialSessionMinutes: Int,
    initialFreezeMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    var session by remember { mutableIntStateOf(initialSessionMinutes) }
    var freeze by remember { mutableIntStateOf(initialFreezeMinutes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateNavy,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Edit Global Scroll Rule",
                color = CrispOffWhite,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column {
                    Text(
                        text = "Scroll Limit: $session min",
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispOffWhite
                    )
                    Slider(
                        value = session.toFloat(),
                        onValueChange = { session = it.roundToInt().coerceIn(1, 60) },
                        valueRange = 1f..60f,
                        colors = SliderDefaults.colors(
                            thumbColor = SoftLavender,
                            activeTrackColor = SoftLavender,
                            inactiveTrackColor = MidnightNavy
                        )
                    )
                }
                Column {
                    Text(
                        text = "Freeze Cooldown: $freeze min",
                        style = MaterialTheme.typography.titleSmall,
                        color = CrispOffWhite
                    )
                    Slider(
                        value = freeze.toFloat(),
                        onValueChange = { freeze = it.roundToInt().coerceIn(1, 120) },
                        valueRange = 1f..120f,
                        colors = SliderDefaults.colors(
                            thumbColor = WarmPeach,
                            activeTrackColor = WarmPeach,
                            inactiveTrackColor = MidnightNavy
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(session, freeze) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftLavender,
                    contentColor = MidnightNavy
                )
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedPeriwinkle)
            }
        }
    )
}

private fun buildInstagramSubtitle(
    blockReels: Boolean,
    blockStories: Boolean,
    monitored: Boolean,
    limitMinutes: Int
): String {
    val active = buildList {
        if (blockReels) add("Reels")
        if (blockStories) add("Stories")
        if (monitored) add("${limitMinutes}m limit")
    }
    return if (active.isEmpty()) "All protections off" else active.joinToString(" • ")
}

private fun buildYouTubeSubtitle(
    blockShorts: Boolean,
    monitored: Boolean,
    limitMinutes: Int
): String {
    val active = buildList {
        if (blockShorts) add("Shorts blocked")
        if (monitored) add("${limitMinutes}m limit")
    }
    return if (active.isEmpty()) "All protections off" else active.joinToString(" • ")
}

private fun loadOtherInstalledApps(
    pm: PackageManager,
    ownPackage: String
): List<OtherAppItem> {
    val intent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    return pm.queryIntentActivities(intent, 0)
        .asSequence()
        .mapNotNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == ownPackage || pkg in FocusPrefs.FEATURED_PACKAGES) return@mapNotNull null
            val label = resolveInfo.loadLabel(pm)?.toString() ?: pkg
            OtherAppItem(pkg, label)
        }
        .distinctBy { it.packageName }
        .toList()
}

private fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    return enabledServices.any {
        it.resolveInfo.serviceInfo.packageName == context.packageName &&
            it.resolveInfo.serviceInfo.name == FocusAccessibilityService::class.java.name
    }
}

private fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}
