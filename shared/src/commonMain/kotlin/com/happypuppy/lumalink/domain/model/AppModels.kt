package com.happypuppy.lumalink.domain.model

import kotlinx.serialization.Serializable

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED;

    fun resolve(isSystemDark: Boolean): ThemeMode = when (this) {
        SYSTEM -> if (isSystemDark) DARK else LIGHT
        else -> this
    }

    fun isDark(isSystemDark: Boolean): Boolean = resolve(isSystemDark) != LIGHT
}

data class GameSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val colorBlindMode: Boolean = false,
    val reducedMotionEnabled: Boolean = false,
    val lastPackId: String = "pack_5x5",
    val lastLevelIndex: Int = 0,
)

@Serializable
data class LevelProgress(
    val bestMoves: Int,
    val isPerfect: Boolean,
)

@Serializable
data class DailyResult(
    val dateIso: String,
    val moves: Int,
    val isPerfect: Boolean,
)

data class GameProgress(
    val solvedLevels: Map<String, LevelProgress> = emptyMap(),
    val dailyResults: Map<String, DailyResult> = emptyMap(),
    val totalMoves: Int = 0,
    val totalHintsUsed: Int = 0,
)
