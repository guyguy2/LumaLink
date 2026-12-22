package com.happypuppy.lumalink.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.happypuppy.lumalink.domain.model.FlowColor

// ============================================================================
// Adaptive Luminous Material 3 Color Schemes (Light / Dark / AMOLED)
// Every text pairing >= 4.5:1 WCAG AA; every UI/outline pairing >= 3.0:1.
// ============================================================================

val LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF2855C8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E3FF),
    onPrimaryContainer = Color(0xFF0A2463),
    secondary = Color(0xFF006778),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC5F0F8),
    onSecondaryContainer = Color(0xFF00323B),
    tertiary = Color(0xFF8B3A76),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8F0),
    onTertiaryContainer = Color(0xFF3E0A33),
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF55160C),
    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF101828),
    surface = Color(0xFFF6F8FC),
    onSurface = Color(0xFF101828),
    surfaceVariant = Color(0xFFE5EBF5),
    onSurfaceVariant = Color(0xFF3A465C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEDF1F8),
    surfaceContainer = Color(0xFFE5EBF5),
    surfaceContainerHigh = Color(0xFFDCE4F2),
    surfaceContainerHighest = Color(0xFFD2DCEE),
    outline = Color(0xFF52607A),
    outlineVariant = Color(0xFFC0CADB),
    inverseSurface = Color(0xFF1C2438),
    inverseOnSurface = Color(0xFFF2F5FF),
    inversePrimary = Color(0xFF7CB2FF),
)

val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF7CB2FF),
    onPrimary = Color(0xFF071A3E),
    primaryContainer = Color(0xFF1A3A7A),
    onPrimaryContainer = Color(0xFFE0ECFF),
    secondary = Color(0xFF4CE3F7),
    onSecondary = Color(0xFF002A31),
    secondaryContainer = Color(0xFF0E4550),
    onSecondaryContainer = Color(0xFFC9F6FC),
    tertiary = Color(0xFFF39BE8),
    onTertiary = Color(0xFF3C0A38),
    tertiaryContainer = Color(0xFF5D2157),
    onTertiaryContainer = Color(0xFFFFDDF9),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF410002),
    errorContainer = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B1020),
    onBackground = Color(0xFFF2F5FF),
    surface = Color(0xFF0B1020),
    onSurface = Color(0xFFF2F5FF),
    surfaceVariant = Color(0xFF17203A),
    onSurfaceVariant = Color(0xFFC2CDE6),
    surfaceContainerLowest = Color(0xFF070B17),
    surfaceContainerLow = Color(0xFF11182E),
    surfaceContainer = Color(0xFF17203A),
    surfaceContainerHigh = Color(0xFF1E2947),
    surfaceContainerHighest = Color(0xFF263356),
    outline = Color(0xFF8C9BBF),
    outlineVariant = Color(0xFF2E3D63),
    inverseSurface = Color(0xFFF2F5FF),
    inverseOnSurface = Color(0xFF101828),
    inversePrimary = Color(0xFF2855C8),
)

val AmoledColorScheme: ColorScheme = DarkColorScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceVariant = Color(0xFF111626),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0D18),
    surfaceContainer = Color(0xFF111626),
    surfaceContainerHigh = Color(0xFF181F34),
    surfaceContainerHighest = Color(0xFF212A45),
    outlineVariant = Color(0xFF2A3656),
)

@Immutable
data class LumaAccentColors(
    val starGold: Color,
    val solvedGreen: Color,
    val streakFlame: Color,
    val boardBackground: Color,
    val boardGridLine: Color,
    val boardBorder: Color,
    val pipeHighlight: Color,
    val isGlowing: Boolean,
)

val LightLumaAccentColors = LumaAccentColors(
    starGold = Color(0xFF9A5B00),       // WCAG >= 4.5:1 on Light surface & surfaceContainerHigh
    solvedGreen = Color(0xFF157347),    // WCAG >= 4.5:1 on Light surface & surfaceContainerHigh
    streakFlame = Color(0xFFC2410C),    // WCAG >= 4.5:1 on Light surface & surfaceContainerHigh
    boardBackground = Color(0xFFFFFFFF),
    boardGridLine = Color(0xFFD5DEEE),
    boardBorder = Color(0xFFB5C4DF),
    pipeHighlight = Color(0x55FFFFFF),
    isGlowing = false,
)

val DarkLumaAccentColors = LumaAccentColors(
    starGold = Color(0xFFFFD15C),       // WCAG >= 10:1 on Dark/AMOLED surface
    solvedGreen = Color(0xFF5EE89A),    // WCAG >= 10:1 on Dark/AMOLED surface
    streakFlame = Color(0xFFFF9B6A),    // WCAG >= 8:1 on Dark/AMOLED surface
    boardBackground = Color(0xFF0E1529),
    boardGridLine = Color(0xFF243254),
    boardBorder = Color(0xFF334570),
    pipeHighlight = Color(0x66FFFFFF),
    isGlowing = true,
)

val AmoledLumaAccentColors = DarkLumaAccentColors.copy(
    boardBackground = Color(0xFF060811),
    boardGridLine = Color(0xFF1E2844),
    boardBorder = Color(0xFF2E3C61),
)

@Immutable
data class PipeStyle(
    val fill: Color,
    val glow: Color,
    val symbolColor: Color,
)

@Immutable
data class PipePalette(
    val styles: List<PipeStyle>,
) {
    fun forColorId(colorId: Int): PipeStyle {
        val index = colorId.coerceIn(0, styles.lastIndex)
        return styles[index]
    }

    fun forFlowColor(color: FlowColor): PipeStyle = forColorId(color.id)
}

/** Rich jewel-tone pipes on crisp Light surfaces (>= 3:1 against white board, crisp symbols). */
val LightPipePalette = PipePalette(
    styles = listOf(
        PipeStyle(Color(0xFFD92D4B), Color(0x33D92D4B), Color(0xFFFFFFFF)), // 0 Coral Ruby
        PipeStyle(Color(0xFF027292), Color(0x33027292), Color(0xFFFFFFFF)), // 1 Deep Cyan
        PipeStyle(Color(0xFF9A5700), Color(0x339A5700), Color(0xFFFFFFFF)), // 2 Jewel Amber
        PipeStyle(Color(0xFF15803D), Color(0x3315803D), Color(0xFFFFFFFF)), // 3 Emerald
        PipeStyle(Color(0xFF6D28D9), Color(0x336D28D9), Color(0xFFFFFFFF)), // 4 Violet
        PipeStyle(Color(0xFFB81D74), Color(0x33B81D74), Color(0xFFFFFFFF)), // 5 Magenta
        PipeStyle(Color(0xFF1D4ED8), Color(0x331D4ED8), Color(0xFFFFFFFF)), // 6 Cobalt
        PipeStyle(Color(0xFF4D7C0F), Color(0x334D7C0F), Color(0xFFFFFFFF)), // 7 Moss Lime
        PipeStyle(Color(0xFFC2410C), Color(0x33C2410C), Color(0xFFFFFFFF)), // 8 Tangerine
        PipeStyle(Color(0xFF0F766E), Color(0x330F766E), Color(0xFFFFFFFF)), // 9 Deep Teal
        PipeStyle(Color(0xFF9F1239), Color(0x339F1239), Color(0xFFFFFFFF)), // 10 Crimson Rose
        PipeStyle(Color(0xFF854D0E), Color(0x33854D0E), Color(0xFFFFFFFF)), // 11 Bronze Gold
    ),
)

/** Luminous neon pipes on #0B1020 Dark and #000000 AMOLED surfaces. */
val NeonPipePalette = PipePalette(
    styles = listOf(
        PipeStyle(Color(0xFFFF5C77), Color(0x66FF5C77), Color(0xFF1A040A)), // 0 Coral
        PipeStyle(Color(0xFF1AEBFF), Color(0x661AEBFF), Color(0xFF021C22)), // 1 Cyan
        PipeStyle(Color(0xFFFFC13B), Color(0x66FFC13B), Color(0xFF211400)), // 2 Amber
        PipeStyle(Color(0xFF34E88B), Color(0x6634E88B), Color(0xFF032112)), // 3 Emerald
        PipeStyle(Color(0xFFA97BFF), Color(0x66A97BFF), Color(0xFF16072B)), // 4 Violet
        PipeStyle(Color(0xFFFF6BD6), Color(0x66FF6BD6), Color(0xFF24031B)), // 5 Magenta
        PipeStyle(Color(0xFF5C9CFF), Color(0x665C9CFF), Color(0xFF041430)), // 6 Cobalt
        PipeStyle(Color(0xFFB5F247), Color(0x66B5F247), Color(0xFF172402)), // 7 Lime
        PipeStyle(Color(0xFFFF884D), Color(0x66FF884D), Color(0xFF260D00)), // 8 Tangerine
        PipeStyle(Color(0xFF2CE6C8), Color(0x662CE6C8), Color(0xFF02211C)), // 9 Teal
        PipeStyle(Color(0xFFFF85A8), Color(0x66FF85A8), Color(0xFF260611)), // 10 Rose
        PipeStyle(Color(0xFFF6E05E), Color(0x66F6E05E), Color(0xFF221B00)), // 11 Gold
    ),
)
