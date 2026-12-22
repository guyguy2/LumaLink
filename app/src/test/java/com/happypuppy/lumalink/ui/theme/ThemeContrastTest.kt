package com.happypuppy.lumalink.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val effective = foreground.compositeOver(background)
        val l1 = effective.luminance().toDouble() + 0.05
        val l2 = background.luminance().toDouble() + 0.05
        return maxOf(l1, l2) / minOf(l1, l2)
    }

    private fun assertTextContrast(label: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "$label contrast is %.2f:1 (need >= 4.5:1)".format(ratio),
            ratio >= 4.5,
        )
    }

    private fun assertNonTextContrast(label: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "$label contrast is %.2f:1 (need >= 3.0:1)".format(ratio),
            ratio >= 3.0,
        )
    }

    private fun verifyScheme(name: String, s: ColorScheme, accents: LumaAccentColors, pipes: PipePalette) {
        assertTextContrast("$name onSurface/surface", s.onSurface, s.surface)
        assertTextContrast("$name onSurface/surfaceContainerLow", s.onSurface, s.surfaceContainerLow)
        assertTextContrast("$name onSurface/surfaceContainer", s.onSurface, s.surfaceContainer)
        assertTextContrast("$name onSurface/surfaceContainerHigh", s.onSurface, s.surfaceContainerHigh)
        assertTextContrast("$name onSurface/surfaceContainerHighest", s.onSurface, s.surfaceContainerHighest)

        assertTextContrast("$name onSurfaceVariant/surface", s.onSurfaceVariant, s.surface)
        assertTextContrast("$name onSurfaceVariant/surfaceContainerLow", s.onSurfaceVariant, s.surfaceContainerLow)
        assertTextContrast("$name onSurfaceVariant/surfaceContainerHigh", s.onSurfaceVariant, s.surfaceContainerHigh)
        assertTextContrast("$name onSurfaceVariant/surfaceContainerHighest", s.onSurfaceVariant, s.surfaceContainerHighest)

        assertTextContrast("$name onPrimary/primary", s.onPrimary, s.primary)
        assertTextContrast("$name onPrimaryContainer/primaryContainer", s.onPrimaryContainer, s.primaryContainer)
        assertTextContrast("$name onSecondary/secondary", s.onSecondary, s.secondary)
        assertTextContrast("$name onSecondaryContainer/secondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
        assertTextContrast("$name onTertiary/tertiary", s.onTertiary, s.tertiary)
        assertTextContrast("$name onTertiaryContainer/tertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer)
        assertTextContrast("$name onError/error", s.onError, s.error)
        assertTextContrast("$name onErrorContainer/errorContainer", s.onErrorContainer, s.errorContainer)

        assertTextContrast("$name primary/surfaceContainerHigh", s.primary, s.surfaceContainerHigh)
        assertTextContrast("$name error/surfaceContainerHigh", s.error, s.surfaceContainerHigh)

        assertNonTextContrast("$name outline/surface", s.outline, s.surface)
        assertNonTextContrast("$name outline/surfaceContainerHigh", s.outline, s.surfaceContainerHigh)
        assertNonTextContrast("$name outline/surfaceContainerHighest", s.outline, s.surfaceContainerHighest)

        // Semantic game accents on card surfaces
        listOf(
            "starGold" to accents.starGold,
            "solvedGreen" to accents.solvedGreen,
            "streakFlame" to accents.streakFlame,
        ).forEach { (accentName, fg) ->
            assertTextContrast("$name $accentName/surface", fg, s.surface)
            assertTextContrast("$name $accentName/surfaceContainerLow", fg, s.surfaceContainerLow)
        }

        // All 12 pipe colors contrast against board background (>= 3:1) and colorblind symbol text (>= 4.5:1)
        pipes.styles.forEachIndexed { idx, style ->
            assertNonTextContrast("$name pipe[$idx]/boardBackground", style.fill, accents.boardBackground)
            assertTextContrast("$name pipe[$idx] symbol/fill", style.symbolColor, style.fill)
        }
    }

    @Test
    fun lightScheme_meetsWcagContrast() {
        verifyScheme("Light", LightColorScheme, LightLumaAccentColors, LightPipePalette)
    }

    @Test
    fun darkScheme_meetsWcagContrast() {
        verifyScheme("Dark", DarkColorScheme, DarkLumaAccentColors, NeonPipePalette)
    }

    @Test
    fun amoledScheme_meetsWcagContrast() {
        verifyScheme("AMOLED", AmoledColorScheme, AmoledLumaAccentColors, NeonPipePalette)
    }
}
