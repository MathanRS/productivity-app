package com.focusguard.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Silent Moon inspired palette
val MidnightNavy = Color(0xFF03174C)
val SlateNavy = Color(0xFF1C2559)
val SlateNavyLight = Color(0xFF273373)
val SoftLavender = Color(0xFF8E97FD)
val WarmPeach = Color(0xFFFFC97E)
val SageGreen = Color(0xFF6CB28E)
val SoftCoral = Color(0xFFFA6E5A)
val CrispOffWhite = Color(0xFFE6E7F2)
val MutedPeriwinkle = Color(0xFF98A1BD)

private val SilentMoonColorScheme = darkColorScheme(
    primary = SoftLavender,
    onPrimary = MidnightNavy,
    primaryContainer = Color(0xFF2D3878),
    onPrimaryContainer = CrispOffWhite,
    secondary = WarmPeach,
    onSecondary = MidnightNavy,
    secondaryContainer = Color(0xFF333E7A),
    onSecondaryContainer = CrispOffWhite,
    tertiary = SageGreen,
    onTertiary = MidnightNavy,
    error = SoftCoral,
    onError = MidnightNavy,
    errorContainer = Color(0xFF3E2238),
    onErrorContainer = CrispOffWhite,
    background = MidnightNavy,
    onBackground = CrispOffWhite,
    surface = SlateNavy,
    onSurface = CrispOffWhite,
    surfaceVariant = SlateNavyLight,
    onSurfaceVariant = MutedPeriwinkle,
    outline = Color(0xFF364280)
)

@Composable
fun FocusGuardTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = MidnightNavy.toArgb()
            window.navigationBarColor = MidnightNavy.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = SilentMoonColorScheme,
        content = content
    )
}
