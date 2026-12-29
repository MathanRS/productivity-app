package com.focusguard.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focusguard.app.ui.theme.FocusGuardTheme
import kotlinx.coroutines.delay

class FreezeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: ""
        val freezeUntil = intent.getLongExtra(EXTRA_FREEZE_UNTIL, 0L)

        val appLabel = try {
            val appInfo = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: Exception) {
            pkg.ifBlank { "This app" }
        }

        setContent {
            FocusGuardTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FreezeScreen(
                        appLabel = appLabel,
                        freezeUntilTimestamp = freezeUntil,
                        onGoHome = {
                            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(homeIntent)
                            finish()
                        }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_FREEZE_UNTIL = "extra_freeze_until"
    }
}

@Composable
private fun FreezeScreen(
    appLabel: String,
    freezeUntilTimestamp: Long,
    onGoHome: () -> Unit
) {
    var remainingMillis by remember {
        mutableLongStateOf((freezeUntilTimestamp - System.currentTimeMillis()).coerceAtLeast(0L))
    }

    LaunchedEffect(freezeUntilTimestamp) {
        while (remainingMillis > 0L) {
            delay(1000L)
            remainingMillis = (freezeUntilTimestamp - System.currentTimeMillis()).coerceAtLeast(0L)
        }
    }

    val totalSeconds = (remainingMillis / 1000L).toInt().coerceAtLeast(0)
    val formatted = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.LockClock,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "$appLabel is Frozen",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "You reached your continuous scroll limit. Take a break and come back when the cooldown ends.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = formatted,
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(28.dp))
        Button(onClick = onGoHome) {
            Text("Back to Home")
        }
    }
}
