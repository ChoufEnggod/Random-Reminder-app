package com.feng.randomreminder.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

enum class ThemeColor(
    val preferenceValue: String,
    val label: String,
    private val lightPalette: AccentPalette,
    private val darkPalette: AccentPalette
) {
    DefaultPurple(
        preferenceValue = "default_purple",
        label = "默认紫",
        lightPalette = AccentPalette(
            primary = Color(0xFF6F5A8F),
            onPrimary = Color(0xFFFFFBFE),
            primaryContainer = Color(0xFFE8DFF4),
            onPrimaryContainer = Color(0xFF2A2038),
            secondary = Color(0xFF6C6478),
            onSecondary = Color(0xFFFFFBFE),
            secondaryContainer = Color(0xFFE7E0EC),
            onSecondaryContainer = Color(0xFF272432),
            tertiary = Color(0xFF786074),
            onTertiary = Color(0xFFFFFBFE),
            tertiaryContainer = Color(0xFFF2DDEB),
            onTertiaryContainer = Color(0xFF2F2230)
        ),
        darkPalette = AccentPalette(
            primary = Color(0xFFBFADE3),
            onPrimary = Color(0xFF2D213F),
            primaryContainer = Color(0xFF514163),
            onPrimaryContainer = Color(0xFFECE3F8),
            secondary = Color(0xFFC8C0D4),
            onSecondary = Color(0xFF302B3A),
            secondaryContainer = Color(0xFF484253),
            onSecondaryContainer = Color(0xFFE8E0ED),
            tertiary = Color(0xFFD7B8CC),
            onTertiary = Color(0xFF3D2838),
            tertiaryContainer = Color(0xFF5B4052),
            onTertiaryContainer = Color(0xFFF4DCEA)
        )
    ),
    Blue(
        preferenceValue = "blue",
        label = "蓝色",
        lightPalette = AccentPalette(
            primary = Color(0xFF4E6590),
            onPrimary = Color(0xFFFFFBFE),
            primaryContainer = Color(0xFFDCE6F8),
            onPrimaryContainer = Color(0xFF17243A),
            secondary = Color(0xFF626C7E),
            onSecondary = Color(0xFFFFFBFE),
            secondaryContainer = Color(0xFFE0E5EF),
            onSecondaryContainer = Color(0xFF222A36),
            tertiary = Color(0xFF536D88),
            onTertiary = Color(0xFFFFFBFE),
            tertiaryContainer = Color(0xFFD7E8F6),
            onTertiaryContainer = Color(0xFF172838)
        ),
        darkPalette = AccentPalette(
            primary = Color(0xFFAFC5EA),
            onPrimary = Color(0xFF1D2E48),
            primaryContainer = Color(0xFF3E4F6E),
            onPrimaryContainer = Color(0xFFE1E9F8),
            secondary = Color(0xFFBEC8DA),
            onSecondary = Color(0xFF29313E),
            secondaryContainer = Color(0xFF424A5A),
            onSecondaryContainer = Color(0xFFE2E7F0),
            tertiary = Color(0xFFAFCBDF),
            onTertiary = Color(0xFF213444),
            tertiaryContainer = Color(0xFF3E5365),
            onTertiaryContainer = Color(0xFFDCEAF4)
        )
    ),
    Cyan(
        preferenceValue = "cyan",
        label = "青色",
        lightPalette = AccentPalette(
            primary = Color(0xFF477079),
            onPrimary = Color(0xFFFFFBFE),
            primaryContainer = Color(0xFFD6EAEE),
            onPrimaryContainer = Color(0xFF10292E),
            secondary = Color(0xFF607176),
            onSecondary = Color(0xFFFFFBFE),
            secondaryContainer = Color(0xFFDDE8EB),
            onSecondaryContainer = Color(0xFF202C30),
            tertiary = Color(0xFF507177),
            onTertiary = Color(0xFFFFFBFE),
            tertiaryContainer = Color(0xFFD9EAED),
            onTertiaryContainer = Color(0xFF162A2E)
        ),
        darkPalette = AccentPalette(
            primary = Color(0xFFA6CCD4),
            onPrimary = Color(0xFF1B353B),
            primaryContainer = Color(0xFF38545C),
            onPrimaryContainer = Color(0xFFD7EEF2),
            secondary = Color(0xFFBBCBD0),
            onSecondary = Color(0xFF283438),
            secondaryContainer = Color(0xFF414E53),
            onSecondaryContainer = Color(0xFFE0EAED),
            tertiary = Color(0xFFAFCFD5),
            onTertiary = Color(0xFF20363B),
            tertiaryContainer = Color(0xFF3F565C),
            onTertiaryContainer = Color(0xFFDAEEF2)
        )
    ),
    Green(
        preferenceValue = "green",
        label = "绿色",
        lightPalette = AccentPalette(
            primary = Color(0xFF55745D),
            onPrimary = Color(0xFFFFFBFE),
            primaryContainer = Color(0xFFDCEAD9),
            onPrimaryContainer = Color(0xFF1D2B1F),
            secondary = Color(0xFF657265),
            onSecondary = Color(0xFFFFFBFE),
            secondaryContainer = Color(0xFFE0E8DC),
            onSecondaryContainer = Color(0xFF242B24),
            tertiary = Color(0xFF5C735F),
            onTertiary = Color(0xFFFFFBFE),
            tertiaryContainer = Color(0xFFDDE9DC),
            onTertiaryContainer = Color(0xFF202B21)
        ),
        darkPalette = AccentPalette(
            primary = Color(0xFFB7CFB4),
            onPrimary = Color(0xFF263627),
            primaryContainer = Color(0xFF435643),
            onPrimaryContainer = Color(0xFFE0F0DE),
            secondary = Color(0xFFC1CABD),
            onSecondary = Color(0xFF2C332B),
            secondaryContainer = Color(0xFF454F43),
            onSecondaryContainer = Color(0xFFE3EBDF),
            tertiary = Color(0xFFB8D0B8),
            onTertiary = Color(0xFF273628),
            tertiaryContainer = Color(0xFF445744),
            onTertiaryContainer = Color(0xFFE1F0DF)
        )
    ),
    Orange(
        preferenceValue = "orange",
        label = "橙色",
        lightPalette = AccentPalette(
            primary = Color(0xFF7F6242),
            onPrimary = Color(0xFFFFFBFE),
            primaryContainer = Color(0xFFF4E2CD),
            onPrimaryContainer = Color(0xFF302313),
            secondary = Color(0xFF746755),
            onSecondary = Color(0xFFFFFBFE),
            secondaryContainer = Color(0xFFEDE4D8),
            onSecondaryContainer = Color(0xFF2D271D),
            tertiary = Color(0xFF806244),
            onTertiary = Color(0xFFFFFBFE),
            tertiaryContainer = Color(0xFFF4E2D0),
            onTertiaryContainer = Color(0xFF302313)
        ),
        darkPalette = AccentPalette(
            primary = Color(0xFFD9BE9F),
            onPrimary = Color(0xFF3E2D1B),
            primaryContainer = Color(0xFF604A32),
            onPrimaryContainer = Color(0xFFF6E4CF),
            secondary = Color(0xFFD2C3B2),
            onSecondary = Color(0xFF392F25),
            secondaryContainer = Color(0xFF52473B),
            onSecondaryContainer = Color(0xFFF0E4D8),
            tertiary = Color(0xFFD9BEA2),
            onTertiary = Color(0xFF3E2D1E),
            tertiaryContainer = Color(0xFF604A34),
            onTertiaryContainer = Color(0xFFF7E3D0)
        )
    );

    fun colorScheme(isDark: Boolean): ColorScheme {
        val palette = if (isDark) darkPalette else lightPalette
        return if (isDark) {
            darkColorScheme(
                background = DarkBase.background,
                onBackground = DarkBase.onBackground,
                surface = DarkBase.surface,
                onSurface = DarkBase.onSurface,
                surfaceVariant = DarkBase.surfaceVariant,
                onSurfaceVariant = DarkBase.onSurfaceVariant,
                surfaceTint = palette.primary,
                outline = DarkBase.outline,
                outlineVariant = DarkBase.outlineVariant,
                inverseSurface = DarkBase.inverseSurface,
                inverseOnSurface = DarkBase.inverseOnSurface,
                inversePrimary = palette.inversePrimary,
                scrim = DarkBase.scrim,
                primary = palette.primary,
                onPrimary = palette.onPrimary,
                primaryContainer = palette.primaryContainer,
                onPrimaryContainer = palette.onPrimaryContainer,
                secondary = palette.secondary,
                onSecondary = palette.onSecondary,
                secondaryContainer = palette.secondaryContainer,
                onSecondaryContainer = palette.onSecondaryContainer,
                tertiary = palette.tertiary,
                onTertiary = palette.onTertiary,
                tertiaryContainer = palette.tertiaryContainer,
                onTertiaryContainer = palette.onTertiaryContainer
            )
        } else {
            lightColorScheme(
                background = LightBase.background,
                onBackground = LightBase.onBackground,
                surface = LightBase.surface,
                onSurface = LightBase.onSurface,
                surfaceVariant = LightBase.surfaceVariant,
                onSurfaceVariant = LightBase.onSurfaceVariant,
                surfaceTint = palette.primary,
                outline = LightBase.outline,
                outlineVariant = LightBase.outlineVariant,
                inverseSurface = LightBase.inverseSurface,
                inverseOnSurface = LightBase.inverseOnSurface,
                inversePrimary = palette.inversePrimary,
                scrim = LightBase.scrim,
                primary = palette.primary,
                onPrimary = palette.onPrimary,
                primaryContainer = palette.primaryContainer,
                onPrimaryContainer = palette.onPrimaryContainer,
                secondary = palette.secondary,
                onSecondary = palette.onSecondary,
                secondaryContainer = palette.secondaryContainer,
                onSecondaryContainer = palette.onSecondaryContainer,
                tertiary = palette.tertiary,
                onTertiary = palette.onTertiary,
                tertiaryContainer = palette.tertiaryContainer,
                onTertiaryContainer = palette.onTertiaryContainer
            )
        }
    }

    companion object {
        val Default: ThemeColor = DefaultPurple

        fun fromPreference(value: String?): ThemeColor =
            entries.firstOrNull { it.preferenceValue == value } ?: Default
    }
}

private data class AccentPalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color
) {
    val inversePrimary: Color = primaryContainer
}

private data class BasePalette(
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val scrim: Color
)

private val LightBase = BasePalette(
    background = Color(0xFFF6F4F8),
    onBackground = Color(0xFF1D1B22),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF1D1B22),
    surfaceVariant = Color(0xFFEFEAF3),
    onSurfaceVariant = Color(0xFF5E5667),
    outline = Color(0xFFD8D2E0),
    outlineVariant = Color(0xFFE4DDEA),
    inverseSurface = Color(0xFF313038),
    inverseOnSurface = Color(0xFFF3EFF7),
    scrim = Color(0xFF1D1B22)
)

private val DarkBase = BasePalette(
    background = Color(0xFF121216),
    onBackground = Color(0xFFE8E3EC),
    surface = Color(0xFF1B1B22),
    onSurface = Color(0xFFE8E3EC),
    surfaceVariant = Color(0xFF23232C),
    onSurfaceVariant = Color(0xFFC9C3D0),
    outline = Color(0xFF343445),
    outlineVariant = Color(0xFF2B2B38),
    inverseSurface = Color(0xFFE8E3EC),
    inverseOnSurface = Color(0xFF2E2D35),
    scrim = Color(0xFF121216)
)
