package com.happypuppy.lumalink.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object PacksRoute

@Serializable
data class LevelGridRoute(val packId: String)

@Serializable
data class GameRoute(
    val packId: String = "pack_5x5",
    val levelIndex: Int = 0,
    val isDaily: Boolean = false,
    val dailyDateIso: String = "",
)

@Serializable
data object DailyRoute

@Serializable
data object StatsRoute

@Serializable
data object SettingsRoute

@Serializable
data object AboutRoute
