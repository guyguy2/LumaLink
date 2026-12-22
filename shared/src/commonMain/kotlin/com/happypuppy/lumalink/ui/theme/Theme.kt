package com.happypuppy.lumalink.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.domain.model.ThemeMode
import com.happypuppy.lumalink.platform.rememberSystemReducedMotion

val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalReducedMotion = staticCompositionLocalOf { false }
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalLumaAccentColors = staticCompositionLocalOf { DarkLumaAccentColors }
val LocalPipePalette = staticCompositionLocalOf { NeonPipePalette }

@Composable
@ReadOnlyComposable
fun darkModeCardBorder(): BorderStroke? {
    return if (LocalIsDarkTheme.current) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        null
    }
}

@Composable
fun LumaLinkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    hapticsEnabled: Boolean = true,
    reducedMotionOverride: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val systemReducedMotion = rememberSystemReducedMotion()
    val effectiveReducedMotion = reducedMotionOverride || systemReducedMotion
    val resolved = themeMode.resolve(systemDark)
    val isDark = resolved != ThemeMode.LIGHT

    val colorScheme = when (resolved) {
        ThemeMode.LIGHT -> LightColorScheme
        ThemeMode.AMOLED -> AmoledColorScheme
        ThemeMode.DARK, ThemeMode.SYSTEM -> DarkColorScheme
    }
    val accents = when (resolved) {
        ThemeMode.LIGHT -> LightLumaAccentColors
        ThemeMode.AMOLED -> AmoledLumaAccentColors
        ThemeMode.DARK, ThemeMode.SYSTEM -> DarkLumaAccentColors
    }
    val pipePalette = if (isDark) NeonPipePalette else LightPipePalette
    val typography = rememberAppTypography()

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalReducedMotion provides effectiveReducedMotion,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalLumaAccentColors provides accents,
        LocalPipePalette provides pipePalette,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
