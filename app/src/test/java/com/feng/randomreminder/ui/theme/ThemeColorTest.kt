package com.feng.randomreminder.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorTest {
    @Test
    fun eachThemeColorCreatesReadableLightAndDarkSchemes() {
        ThemeColor.entries.forEach { color ->
            listOf(false, true).forEach { isDark ->
                val scheme = color.colorScheme(isDark)

                assertTrue(
                    "${color.name} primary contrast is too low for isDark=$isDark",
                    contrastRatio(scheme.primary, scheme.onPrimary) >= MinimumBodyTextContrast
                )
                assertTrue(
                    "${color.name} primaryContainer contrast is too low for isDark=$isDark",
                    contrastRatio(
                        scheme.primaryContainer,
                        scheme.onPrimaryContainer
                    ) >= MinimumBodyTextContrast
                )
                assertTrue(
                    "${color.name} surface contrast is too low for isDark=$isDark",
                    contrastRatio(scheme.surface, scheme.onSurface) >= MinimumBodyTextContrast
                )
                assertTrue(
                    "${color.name} background contrast is too low for isDark=$isDark",
                    contrastRatio(scheme.background, scheme.onBackground) >= MinimumBodyTextContrast
                )
                assertTrue(
                    "${color.name} surfaceVariant contrast is too low for isDark=$isDark",
                    contrastRatio(
                        scheme.surfaceVariant,
                        scheme.onSurfaceVariant
                    ) >= MinimumBodyTextContrast
                )
            }
        }
    }

    @Test
    fun baseLayersAvoidPureBlackAndPureWhite() {
        ThemeColor.entries.forEach { color ->
            listOf(false, true).forEach { isDark ->
                val scheme = color.colorScheme(isDark)

                listOf(
                    scheme.background,
                    scheme.surface,
                    scheme.surfaceVariant,
                    scheme.outline,
                    scheme.outlineVariant
                ).forEach { token ->
                    assertNotEquals(
                        "${color.name} uses pure white for isDark=$isDark",
                        PureWhite,
                        token
                    )
                    assertNotEquals(
                        "${color.name} uses pure black for isDark=$isDark",
                        PureBlack,
                        token
                    )
                }
            }
        }
    }

    @Test
    fun baseLayersAreSharedAcrossAccentColors() {
        listOf(false, true).forEach { isDark ->
            val reference = ThemeColor.Default.colorScheme(isDark)

            ThemeColor.entries.forEach { color ->
                val scheme = color.colorScheme(isDark)

                assertEquals(reference.background, scheme.background)
                assertEquals(reference.surface, scheme.surface)
                assertEquals(reference.surfaceVariant, scheme.surfaceVariant)
                assertEquals(reference.outline, scheme.outline)
            }
        }
    }

    @Test
    fun baseLayersKeepStableLightAndDarkDepth() {
        val light = ThemeColor.Default.colorScheme(isDark = false)
        assertTrue(light.surface.luminance() > light.background.luminance())
        assertTrue(light.background.luminance() > light.surfaceVariant.luminance())

        val dark = ThemeColor.Default.colorScheme(isDark = true)
        assertTrue(dark.surfaceVariant.luminance() > dark.surface.luminance())
        assertTrue(dark.surface.luminance() > dark.background.luminance())
    }

    private fun contrastRatio(
        background: Color,
        foreground: Color
    ): Float {
        val backgroundLuminance = background.luminance()
        val foregroundLuminance = foreground.luminance()
        val lighter = maxOf(backgroundLuminance, foregroundLuminance)
        val darker = minOf(backgroundLuminance, foregroundLuminance)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        const val MinimumBodyTextContrast = 4.5f
        val PureWhite = Color(0xFFFFFFFF)
        val PureBlack = Color(0xFF000000)
    }
}
