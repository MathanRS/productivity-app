package com.focusguard.app.util

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.focusguard.app.data.FocusPrefs

object DndController {

    fun hasDndAccess(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }

    fun openDndSettings(context: Context) {
        try {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        } catch (_: Exception) {
            // Ignore on unsupported OEMs
        }
    }

    fun enableFocusDnd(context: Context, prefs: FocusPrefs) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) return

        try {
            if (!prefs.dndSavedValid) {
                val currentFilter = nm.currentInterruptionFilter
                val currentPolicy = nm.notificationPolicy
                prefs.saveDndBackup(
                    filter = currentFilter,
                    categories = currentPolicy.priorityCategories,
                    callSenders = currentPolicy.priorityCallSenders,
                    messageSenders = currentPolicy.priorityMessageSenders,
                    suppressedVisualEffects = currentPolicy.suppressedVisualEffects
                )
            }

            val focusPolicy = NotificationManager.Policy(
                NotificationManager.Policy.PRIORITY_CATEGORY_CALLS or
                    NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS or
                    NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS,
                NotificationManager.Policy.PRIORITY_SENDERS_ANY,
                0
            )
            nm.notificationPolicy = focusPolicy
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        } catch (_: SecurityException) {
            // Safely ignore if OEM revokes policy access mid-call
        } catch (_: Exception) {
            // Fallback gracefully
        }
    }

    fun restoreDnd(context: Context, prefs: FocusPrefs) {
        if (!prefs.dndSavedValid) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!nm.isNotificationPolicyAccessGranted) {
            prefs.clearDndBackup()
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= 35) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            } else {
                val restoredPolicy = NotificationManager.Policy(
                    prefs.dndPrevCategories,
                    prefs.dndPrevCallSenders,
                    prefs.dndPrevMessageSenders,
                    prefs.dndPrevSuppressedEffects
                )
                nm.notificationPolicy = restoredPolicy
                nm.setInterruptionFilter(prefs.dndPrevFilter)
            }
        } catch (_: SecurityException) {
            // Safely ignore
        } catch (_: Exception) {
            try {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            } catch (_: Exception) {
                // Ignore
            }
        } finally {
            prefs.clearDndBackup()
        }
    }
}
