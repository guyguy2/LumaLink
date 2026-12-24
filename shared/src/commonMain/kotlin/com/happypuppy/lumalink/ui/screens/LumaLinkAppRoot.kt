package com.happypuppy.lumalink.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.happypuppy.lumalink.platform.PlatformAppInfo
import com.happypuppy.lumalink.platform.PlatformExternalActions
import com.happypuppy.lumalink.ui.navigation.AboutRoute
import com.happypuppy.lumalink.ui.navigation.DailyRoute
import com.happypuppy.lumalink.ui.navigation.GameRoute
import com.happypuppy.lumalink.ui.navigation.HomeRoute
import com.happypuppy.lumalink.ui.navigation.LevelGridRoute
import com.happypuppy.lumalink.ui.navigation.PacksRoute
import com.happypuppy.lumalink.ui.navigation.SettingsRoute
import com.happypuppy.lumalink.ui.navigation.StatsRoute
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkViewModel
import org.koin.compose.koinInject

@Composable
fun LumaLinkAppRoot(
    viewModel: LumaLinkViewModel,
    appInfo: PlatformAppInfo = koinInject(),
    externalActions: PlatformExternalActions = koinInject(),
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = HomeRoute,
    ) {
        composable<HomeRoute> {
            HomeScreen(
                uiState = uiState,
                onPlayContinue = { packId, levelIndex ->
                    viewModel.openPackLevel(packId, levelIndex)
                    navController.navigate(GameRoute(packId = packId, levelIndex = levelIndex))
                },
                onOpenDaily = { navController.navigate(DailyRoute) },
                onOpenPacks = { navController.navigate(PacksRoute) },
                onOpenStats = { navController.navigate(StatsRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
            )
        }

        composable<PacksRoute> {
            PacksScreen(
                uiState = uiState,
                onSelectPack = { packId ->
                    navController.navigate(LevelGridRoute(packId = packId))
                },
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<LevelGridRoute> { entry ->
            val route = entry.toRoute<LevelGridRoute>()
            LevelGridScreen(
                packId = route.packId,
                uiState = uiState,
                onSelectLevel = { levelIndex ->
                    viewModel.openPackLevel(route.packId, levelIndex)
                    navController.navigate(GameRoute(packId = route.packId, levelIndex = levelIndex))
                },
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<GameRoute> {
            GameScreen(
                uiState = uiState,
                onStartDrag = viewModel::onStartDrag,
                onDragTo = viewModel::onDragTo,
                onEndDrag = viewModel::onEndDrag,
                onTapCell = viewModel::onTapCell,
                onUndo = viewModel::onUndo,
                onReset = viewModel::onResetBoard,
                onHint = viewModel::onHint,
                onPause = viewModel::onPause,
                onResume = viewModel::onResume,
                onPrevLevel = { viewModel.onPreviousPackLevel() },
                onNextLevel = { viewModel.onNextPackLevel() },
                onToggleSound = { viewModel.setSoundEnabled(!uiState.settings.soundEnabled) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onNavigateBack = { navController.popBackStack() },
                onDismissComplete = viewModel::onDismissCompletionModal,
            )
        }

        composable<DailyRoute> {
            DailyScreen(
                uiState = uiState,
                onPlayDailyDate = { date ->
                    viewModel.openDailyLevel(date)
                    navController.navigate(GameRoute(isDaily = true, dailyDateIso = date.toString()))
                },
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<StatsRoute> {
            StatsScreen(
                uiState = uiState,
                onPlayNow = {
                    val (packId, idx) = uiState.nextUnsolvedTarget()
                    viewModel.openPackLevel(packId, idx)
                    navController.navigate(GameRoute(packId = packId, levelIndex = idx))
                },
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<SettingsRoute> {
            SettingsScreen(
                settings = uiState.settings,
                fullVersionInfo = appInfo.fullVersionInfo,
                onThemeModeChange = viewModel::setThemeMode,
                onOpenPacks = {
                    navController.navigate(PacksRoute) {
                        popUpTo(HomeRoute) { inclusive = false }
                        launchSingleTop = true
                    }
                },
                onColorBlindModeChange = viewModel::setColorBlindMode,
                onReducedMotionChange = viewModel::setReducedMotionEnabled,
                onSoundEnabledChange = viewModel::setSoundEnabled,
                onHapticsEnabledChange = viewModel::setHapticsEnabled,
                onResetProgress = viewModel::resetAllProgress,
                onRateApp = { externalActions.openStoreReview() },
                onOpenAbout = { navController.navigate(AboutRoute) },
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable<AboutRoute> {
            AboutScreen(
                fullVersionInfo = appInfo.fullVersionInfo,
                onOpenPrivacyPolicy = { externalActions.openUrl(PRIVACY_POLICY_URL) },
                onRateApp = { externalActions.openStoreReview() },
                onNavigateBack = { navController.popBackStack() },
            )
        }
    }
}
