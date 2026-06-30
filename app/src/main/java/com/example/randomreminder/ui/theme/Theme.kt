package com.example.randomreminder.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.feng.randomreminder.ui.theme.ThemeMode
import com.feng.randomreminder.ui.theme.ThemeState

private val LightColors = lightColorScheme()
private val DarkColors = darkColorScheme()

@Composable
fun RandomReminderTheme(
    themeMode: ThemeMode = ThemeMode.FollowSystem,
    content: @Composable () -> Unit
) {
    val systemDarkTheme = isSystemInDarkTheme()
    val themeState = ThemeState(
        mode = themeMode,
        isDark = when (themeMode) {
            ThemeMode.FollowSystem -> systemDarkTheme
            ThemeMode.Light -> false
            ThemeMode.Dark -> true
        }
    )
    val colorScheme = if (themeState.isDark) DarkColors else LightColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !themeState.isDark
                isAppearanceLightNavigationBars = !themeState.isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
