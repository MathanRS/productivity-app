package com.focusguard.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.focusguard.app.logic.FreezeTimerLogic
import com.focusguard.app.ui.FreezeScreenContent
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
                var remainingMillis by remember {
                    mutableLongStateOf(
                        FreezeTimerLogic.getRemainingFreezeMillis(freezeUntil, System.currentTimeMillis())
                    )
                }

                LaunchedEffect(freezeUntil) {
                    while (remainingMillis > 0L) {
                        delay(1000L)
                        remainingMillis = FreezeTimerLogic.getRemainingFreezeMillis(
                            freezeUntil,
                            System.currentTimeMillis()
                        )
                    }
                }

                FreezeScreenContent(
                    title = "$appLabel is Frozen",
                    remainingMillis = remainingMillis,
                    subtitle = "Take a breath. Your app unlocks soon.",
                    actionLabel = "Back to Home",
                    onActionClick = {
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

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_FREEZE_UNTIL = "extra_freeze_until"
    }
}
