package com.focusguard.app.ui

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focusguard.app.R
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.logic.UnblockTimerLogic
import com.focusguard.app.service.FocusAccessibilityService
import com.focusguard.app.ui.theme.CrispOffWhite
import com.focusguard.app.ui.theme.MidnightNavy
import com.focusguard.app.ui.theme.MutedPeriwinkle
import com.focusguard.app.ui.theme.SlateNavy
import com.focusguard.app.ui.theme.SlateNavyLight
import com.focusguard.app.ui.theme.SoftCoral
import com.focusguard.app.ui.theme.SoftLavender
import com.focusguard.app.ui.theme.WarmPeach
import com.focusguard.app.util.PermissionNavigator
import kotlinx.coroutines.delay
import java.util.Calendar

private enum class UnblockTarget(val pkg: String, val label: String) {
    INSTAGRAM(FocusPrefs.PKG_INSTAGRAM, "Instagram Reels"),
    YOUTUBE(FocusPrefs.PKG_YOUTUBE, "YouTube Shorts")
}

@Composable
fun DashboardScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isAccessibilityEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    var isNotificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var blockIgReels by remember { mutableStateOf(prefs.isInstagramReelsBlockedNow(nowMs)) }
    var blockYtShorts by remember { mutableStateOf(prefs.isYouTubeShortsBlockedNow(nowMs)) }
    var igUnblockUntil by remember { mutableLongStateOf(prefs.instagramUnblockUntilMs) }
    var ytUnblockUntil by remember { mutableLongStateOf(prefs.youtubeUnblockUntilMs) }
    var scrollState by remember { mutableStateOf(prefs.getActiveScrollState(nowMs)) }

    var pendingUnblockTarget by remember { mutableStateOf<UnblockTarget?>(null) }

    val greeting = remember {
        getGreetingForHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationsGranted = granted
    }

    fun syncProtectionState() {
        val current = System.currentTimeMillis()
        nowMs = current
        blockIgReels = prefs.isInstagramReelsBlockedNow(current)
        blockYtShorts = prefs.isYouTubeShortsBlockedNow(current)
        igUnblockUntil = prefs.instagramUnblockUntilMs
        ytUnblockUntil = prefs.youtubeUnblockUntilMs
        scrollState = prefs.getActiveScrollState(current)
    }

    // Live 1-second countdown badge update ONLY while a temporary unblock pass is active
    val hasActivePass = UnblockTimerLogic.isTemporarilyUnblocked(igUnblockUntil, nowMs) ||
        UnblockTimerLogic.isTemporarilyUnblocked(ytUnblockUntil, nowMs)

    LaunchedEffect(hasActivePass, igUnblockUntil, ytUnblockUntil) {
        while (UnblockTimerLogic.isTemporarilyUnblocked(igUnblockUntil, nowMs) ||
            UnblockTimerLogic.isTemporarilyUnblocked(ytUnblockUntil, nowMs)
        ) {
            delay(1_000L)
            syncProtectionState()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = isAccessibilityServiceEnabled(context)
                isNotificationsGranted = hasNotificationPermission(context)
                syncProtectionState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val showPermissionBanner = !isAccessibilityEnabled || !isNotificationsGranted

    val igRelockBadge = if (UnblockTimerLogic.isTemporarilyUnblocked(igUnblockUntil, nowMs)) {
        UnblockTimerLogic.formatRelockBadge(UnblockTimerLogic.getRemainingUnblockMs(igUnblockUntil, nowMs))
    } else {
        null
    }
    val ytRelockBadge = if (UnblockTimerLogic.isTemporarilyUnblocked(ytUnblockUntil, nowMs)) {
        UnblockTimerLogic.formatRelockBadge(UnblockTimerLogic.getRemainingUnblockMs(ytUnblockUntil, nowMs))
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 28.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Silent Moon Header Greeting
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                    tint = SoftLavender,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Compact Permission Banner (hidden once Accessibility & Notifications are granted)
        AnimatedVisibility(visible = showPermissionBanner) {
            CompactPermissionBanner(
                needsAccessibility = !isAccessibilityEnabled,
                needsNotifications = !isNotificationsGranted,
                onEnableAccessibility = {
                    PermissionNavigator.openAccessibilitySettings(context, prefs)
                },
                onEnableNotifications = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // App Card 1: Instagram (Block Reels)
        AppProtectionCard(
            appName = "Instagram",
            toggleLabel = "Block Reels",
            subtitle = "Keeps Stories, DMs & Feed working",
            relockBadge = igRelockBadge,
            icon = Icons.Rounded.PhotoCamera,
            badgeColor = SoftCoral,
            checked = blockIgReels,
            onCheckedChange = { enable ->
                if (enable) {
                    prefs.relockImmediately(FocusPrefs.PKG_INSTAGRAM)
                    syncProtectionState()
                } else {
                    pendingUnblockTarget = UnblockTarget.INSTAGRAM
                }
            }
        )

        // App Card 2: YouTube (Block Shorts)
        AppProtectionCard(
            appName = "YouTube",
            toggleLabel = "Block Shorts",
            subtitle = "Keeps regular videos & Search working",
            relockBadge = ytRelockBadge,
            icon = Icons.Rounded.PlayArrow,
            badgeColor = WarmPeach,
            checked = blockYtShorts,
            onCheckedChange = { enable ->
                if (enable) {
                    prefs.relockImmediately(FocusPrefs.PKG_YOUTUBE)
                    syncProtectionState()
                } else {
                    pendingUnblockTarget = UnblockTarget.YOUTUBE
                }
            }
        )

        // 24h Short-Form Activity Summary Card (Count Only)
        ShortFormActivityCard(count = scrollState.count)
    }

    pendingUnblockTarget?.let { target ->
        HoldOnUnblockDialog(
            targetLabel = target.label,
            onKeepBlocked = { pendingUnblockTarget = null },
            onSelectDuration = { minutes ->
                prefs.activateTemporaryUnblock(target.pkg, minutes)
                pendingUnblockTarget = null
                syncProtectionState()
            }
        )
    }
}

@Composable
private fun HoldOnUnblockDialog(
    targetLabel: String,
    onKeepBlocked: () -> Unit,
    onSelectDuration: (Int) -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(UnblockTimerLogic.FRICTION_COUNTDOWN_SECONDS) }
    var stepTwoVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft = UnblockTimerLogic.nextCountdownTick(secondsLeft)
        }
    }

    AlertDialog(
        onDismissRequest = onKeepBlocked,
        containerColor = SlateNavy,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Hold on",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Do you really want to unblock $targetLabel? Last time you did this, your day got spoiled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedPeriwinkle
                )

                if (stepTwoVisible) {
                    Text(
                        text = "Choose a timed pass (auto-relocks):",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispOffWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UnblockTimerLogic.ALLOWED_PASS_MINUTES.forEach { mins ->
                            FilterChip(
                                selected = false,
                                onClick = { onSelectDuration(mins) },
                                label = {
                                    Text(
                                        text = "$mins min",
                                        fontWeight = FontWeight.SemiBold,
                                        color = CrispOffWhite
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MidnightNavy.copy(alpha = 0.7f),
                                    labelColor = CrispOffWhite
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = false,
                                    borderColor = SoftLavender.copy(alpha = 0.6f)
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!stepTwoVisible) {
                Button(
                    onClick = onKeepBlocked,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SoftLavender,
                        contentColor = MidnightNavy
                    )
                ) {
                    Text("Keep Blocked", fontWeight = FontWeight.SemiBold)
                }
            } else {
                TextButton(onClick = onKeepBlocked) {
                    Text("Cancel", color = MutedPeriwinkle)
                }
            }
        },
        dismissButton = {
            if (!stepTwoVisible) {
                val canProceed = secondsLeft == 0
                OutlinedButton(
                    onClick = { stepTwoVisible = true },
                    enabled = canProceed,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (canProceed) WarmPeach else SlateNavyLight
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = WarmPeach,
                        disabledContentColor = MutedPeriwinkle.copy(alpha = 0.55f)
                    )
                ) {
                    Text(
                        text = if (canProceed) "Yes, Unblock" else "Yes, Unblock (${secondsLeft}s)",
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    )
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
                        Text("Enable Accessibility", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                        Text("Enable Notifications", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppProtectionCard(
    appName: String,
    toggleLabel: String,
    subtitle: String,
    relockBadge: String?,
    icon: ImageVector,
    badgeColor: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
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
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "$appName • $toggleLabel",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispOffWhite
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPeriwinkle
                    )
                    if (relockBadge != null) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(WarmPeach.copy(alpha = 0.2f))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = relockBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = WarmPeach
                            )
                        }
                    }
                }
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
}

@Composable
private fun ShortFormActivityCard(count: Int) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0x6612141D),
        border = BorderStroke(1.dp, Color(0x4DFFFFFF))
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
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.brain),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "24h Short-Form Activity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "Reels + Shorts scrolled",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedPeriwinkle
                    )
                }
            }

            Text(
                text = count.toString(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color.White
            )
        }
    }
}

private fun getGreetingForHour(hourOfDay: Int): String {
    return when (hourOfDay) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        else -> "Good Evening"
    }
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
