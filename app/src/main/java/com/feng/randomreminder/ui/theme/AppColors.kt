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
        primary = Color(0xFF5D6684),
        onPrimary = Color(0xFFFFFBFE),
        secondary = Color(0xFF6C6478),
        onSecondary = Color(0xFFFFFBFE),
        success = Color(0xFFE1ECDC),
        onSuccess = Color(0xFF2F4F36),
        warning = Color(0xFFF3E6D1),
        onWarning = Color(0xFF6B4C1F),
        error = Color(0xFFF1DEDB),
        onError = Color(0xFF7B3F3A),
        info = Color(0xFFDDE8EF),
        onInfo = Color(0xFF334C5B),
        surface = Color(0xFFFFFBFE),
        onSurface = Color(0xFF1D1B22),
        outline = Color(0xFFD8D2E0)
    )

    val dark = AppColorPreset(
        primary = Color(0xFFB8C4E8),
        onPrimary = Color(0xFF29324A),
        secondary = Color(0xFFC8C0D4),
        onSecondary = Color(0xFF302B3A),
        success = Color(0xFF2F4634),
        onSuccess = Color(0xFFC8DEC7),
        warning = Color(0xFF554A36),
        onWarning = Color(0xFFE7D1AA),
        error = Color(0xFF5A3B39),
        onError = Color(0xFFE9C5C0),
        info = Color(0xFF334852),
        onInfo = Color(0xFFC1D8E3),
        surface = Color(0xFF1B1B22),
        onSurface = Color(0xFFE8E3EC),
        outline = Color(0xFF343445)
    )
}
