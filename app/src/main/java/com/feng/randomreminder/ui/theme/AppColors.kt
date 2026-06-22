package com.feng.randomreminder.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class AppColorPreset(
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val success: Color,
    val onSuccess: Color,
    val warning: Color,
    val onWarning: Color,
    val error: Color,
    val onError: Color,
    val info: Color,
    val onInfo: Color,
    val surface: Color,
    val onSurface: Color,
    val outline: Color
)

object AppColors {
    val light = AppColorPreset(
        primary = Color(0xFF2367D1),
        onPrimary = Color.White,
        secondary = Color(0xFF52606D),
        onSecondary = Color.White,
        success = Color(0xFF168253),
        onSuccess = Color.White,
        warning = Color(0xFFB46800),
        onWarning = Color.White,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        info = Color(0xFF006C84),
        onInfo = Color.White,
        surface = Color(0xFFFFFBFF),
        onSurface = Color(0xFF1B1B1F),
        outline = Color(0xFF74777F)
    )

    val dark = AppColorPreset(
        primary = Color(0xFFA9C7FF),
        onPrimary = Color(0xFF00315F),
        secondary = Color(0xFFBBC7D4),
        onSecondary = Color(0xFF25313C),
        success = Color(0xFF76D9A7),
        onSuccess = Color(0xFF00391F),
        warning = Color(0xFFFFC26D),
        onWarning = Color(0xFF442B00),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        info = Color(0xFF84D2E8),
        onInfo = Color(0xFF003641),
        surface = Color(0xFF1B1B1F),
        onSurface = Color(0xFFE4E2E6),
        outline = Color(0xFF8E9099)
    )
}
