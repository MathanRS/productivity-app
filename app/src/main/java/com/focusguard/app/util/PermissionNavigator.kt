package com.focusguard.app.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import com.focusguard.app.data.FocusPrefs
import com.focusguard.app.service.FocusAccessibilityService

object PermissionNavigator {

    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGS = ":settings:show_fragment_args"

    fun openAccessibilitySettings(context: Context, prefs: FocusPrefs) {
        prefs.pendingAccessibilityReturn = true
        val componentName = ComponentName(context, FocusAccessibilityService::class.java).flattenToString()
        val highlightedIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            val bundle = Bundle().apply {
                putString(EXTRA_FRAGMENT_ARG_KEY, componentName)
            }
            putExtra(EXTRA_FRAGMENT_ARG_KEY, componentName)
            putExtra(EXTRA_SHOW_FRAGMENT_ARGS, bundle)
        }
        try {
            context.startActivity(highlightedIntent)
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
    }

    fun openUsageAccessSettings(context: Context) {
        val pkg = context.packageName
        val highlightedIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            val bundle = Bundle().apply {
                putString(EXTRA_FRAGMENT_ARG_KEY, pkg)
            }
            putExtra(EXTRA_FRAGMENT_ARG_KEY, pkg)
            putExtra(EXTRA_SHOW_FRAGMENT_ARGS, bundle)
        }
        try {
            context.startActivity(highlightedIntent)
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    }
}
