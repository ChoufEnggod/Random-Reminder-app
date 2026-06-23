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
        success = Color(0xFFE2F4E8),
        onSuccess = Color(0xFF24563D),
        warning = Color(0xFFFFF1D6),
        onWarning = Color(0xFF7A4C14),
        error = Color(0xFFFFE2DE),
        onError = Color(0xFF8F3A32),
        info = Color(0xFFE0F0F4),
        onInfo = Color(0xFF245760),
        surface = Color(0xFFFFFBFF),
        onSurface = Color(0xFF1B1B1F),
        outline = Color(0xFF74777F)
    )

    val dark = AppColorPreset(
        primary = Color(0xFFA9C7FF),
        onPrimary = Color(0xFF00315F),
        secondary = Color(0xFFBBC7D4),
        onSecondary = Color(0xFF25313C),
        success = Color(0xFF264938),
        onSuccess = Color(0xFFBFE8CF),
        warning = Color(0xFF51412A),
        onWarning = Color(0xFFF1D4A5),
        error = Color(0xFF5A3330),
        onError = Color(0xFFF2C0BA),
        info = Color(0xFF2A4650),
        onInfo = Color(0xFFB7DDE7),
        surface = Color(0xFF1B1B1F),
        onSurface = Color(0xFFE4E2E6),
        outline = Color(0xFF8E9099)
    )
}
