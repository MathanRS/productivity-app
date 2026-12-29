package com.focusguard.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.logic.FreezeTimerLogic
import com.focusguard.app.ui.theme.CrispOffWhite
import com.focusguard.app.ui.theme.MidnightNavy
import com.focusguard.app.ui.theme.MutedPeriwinkle
import com.focusguard.app.ui.theme.SlateNavy
import com.focusguard.app.ui.theme.SoftLavender
import kotlinx.coroutines.delay

@Composable
fun FreezeScreenContent(
    title: String,
    remainingMillis: Long,
    subtitle: String = "Take a breath. Your app unlocks soon.",
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val formatted = FreezeTimerLogic.formatCountdown(remainingMillis)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SoftLavender.copy(alpha = 0.30f),
                                SoftLavender.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.LockClock,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = SoftLavender
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = CrispOffWhite,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MutedPeriwinkle,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = SlateNavy
            ) {
                Text(
                    text = formatted,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite,
                    letterSpacing = 3.sp,
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 20.dp)
                )
            }

            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SoftLavender,
                        contentColor = MidnightNavy
                    ),
                    contentPadding = PaddingValues(horizontal = 36.dp, vertical = 14.dp)
                ) {
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
fun FreezeTabScreen(prefs: FocusPrefs) {
    val context = LocalContext.current
    var activeFreezes by remember { mutableStateOf(prefs.getActiveFreezes()) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            activeFreezes = prefs.getActiveFreezes(nowMillis)
            delay(1000L)
        }
    }

    val nextFreeze = activeFreezes.entries.minByOrNull { it.value }

    if (nextFreeze != null) {
        val appLabel = remember(nextFreeze.key) {
            try {
                val info = context.packageManager.getApplicationInfo(nextFreeze.key, 0)
                context.packageManager.getApplicationLabel(info).toString()
            } catch (_: Exception) {
                nextFreeze.key
            }
        }
        val remaining = FreezeTimerLogic.getRemainingFreezeMillis(nextFreeze.value, nowMillis)
        FreezeScreenContent(
            title = "$appLabel is Frozen",
            remainingMillis = remaining,
            subtitle = "Take a breath. Your app unlocks soon."
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightNavy)
                .padding(horizontal = 28.dp)
                .padding(bottom = 80.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(132.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SoftLavender.copy(alpha = 0.25f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        modifier = Modifier.size(60.dp),
                        tint = SoftLavender
                    )
                }

                Text(
                    text = "All Clear",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = CrispOffWhite
                )

                Text(
                    text = "No apps are currently frozen. When a monitored app reaches its scroll limit, your cooldown countdown will appear here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedPeriwinkle,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SlateNavy
                ) {
                    Text(
                        text = "${prefs.sessionLimitMinutes} min scroll → ${prefs.freezeDurationMinutes} min freeze",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SoftLavender,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                    )
                }
            }
        }
    }
}
