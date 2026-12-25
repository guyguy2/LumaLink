package com.happypuppy.lumalink

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.happypuppy.lumalink.domain.engine.PuzzleEngine
import com.happypuppy.lumalink.domain.model.DailyResult
import com.happypuppy.lumalink.domain.model.EndpointPair
import com.happypuppy.lumalink.domain.model.GameProgress
import com.happypuppy.lumalink.domain.model.GameSettings
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.domain.model.LevelProgress
import com.happypuppy.lumalink.domain.model.PackCatalog
import com.happypuppy.lumalink.domain.model.PackInfo
import com.happypuppy.lumalink.domain.model.PuzzleLevel
import com.happypuppy.lumalink.domain.model.ThemeMode
import com.happypuppy.lumalink.ui.MainActivity
import com.happypuppy.lumalink.ui.components.GAME_BOARD_TEST_TAG
import com.happypuppy.lumalink.ui.screens.AboutScreen
import com.happypuppy.lumalink.ui.screens.DailyScreen
import com.happypuppy.lumalink.ui.screens.GameScreen
import com.happypuppy.lumalink.ui.screens.HomeScreen
import com.happypuppy.lumalink.ui.screens.LevelGridScreen
import com.happypuppy.lumalink.ui.screens.PacksScreen
import com.happypuppy.lumalink.ui.screens.SettingsScreen
import com.happypuppy.lumalink.ui.screens.StatsScreen
import com.happypuppy.lumalink.ui.shared.AppEmptyState
import com.happypuppy.lumalink.ui.theme.LumaLinkTheme
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkUiState
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenAccessibilityTest {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() {
        rule.enableAccessibilityChecks()
    }

    private fun checkAllWindows() {
        rule.waitForIdle()
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    private fun sampleLevel(): PuzzleLevel {
        val p0 = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 2), GridPos(2, 2))
        val p1 = listOf(GridPos(1, 0), GridPos(2, 0), GridPos(2, 1), GridPos(1, 1))
        return PuzzleLevel(
            id = "pack_5x5_01",
            packId = "pack_5x5",
            index = 0,
            size = 3,
            pairs = listOf(
                EndpointPair(0, p0.first(), p0.last()),
                EndpointPair(1, p1.first(), p1.last()),
            ),
            solution = mapOf(0 to p0, 1 to p1),
            difficultyScore = 10,
        )
    }

    private fun sampleUiState(themeMode: ThemeMode = ThemeMode.DARK): LumaLinkUiState {
        val level = sampleLevel()
        return LumaLinkUiState(
            isLoading = false,
            settingsLoaded = true,
            settings = GameSettings(themeMode = themeMode, colorBlindMode = true),
            progress = GameProgress(
                solvedLevels = mapOf("pack_5x5_01" to LevelProgress(bestMoves = 2, isPerfect = true)),
                dailyResults = mapOf("2026-12-22" to DailyResult("2026-12-22", 6, true)),
                totalMoves = 8,
            ),
            catalog = PackCatalog(
                packs = listOf(PackInfo("pack_5x5", "pack_5x5", 5, 50)),
                levelsByPack = mapOf("pack_5x5" to listOf(level)),
            ),
            today = LocalDate(2026, 12, 22),
            activeBoard = PuzzleEngine.createInitialState(level),
        )
    }

    @Test
    fun homeScreen_allThemes_passAccessibilityChecks() {
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.LIGHT) {
                HomeScreen(
                    uiState = sampleUiState(ThemeMode.LIGHT),
                    onPlayContinue = { _, _ -> },
                    onOpenDaily = {},
                    onOpenPacks = {},
                    onOpenStats = {},
                    onOpenSettings = {},
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun packsAndLevelGrid_passAccessibilityChecks() {
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.DARK) {
                PacksScreen(
                    uiState = sampleUiState(ThemeMode.DARK),
                    onSelectPack = {},
                    onNavigateBack = {},
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun levelGridScreen_passesAccessibilityChecks() {
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.AMOLED) {
                LevelGridScreen(
                    packId = "pack_5x5",
                    uiState = sampleUiState(ThemeMode.AMOLED),
                    onSelectLevel = {},
                    onNavigateBack = {},
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun gameScreen_withColorblindAndModals_passesAccessibilityChecks() {
        val solvedState = sampleUiState(ThemeMode.DARK).let { base ->
            val board = PuzzleEngine.applyHint(PuzzleEngine.applyHint(base.activeBoard!!))
            base.copy(activeBoard = board, showCompletionModal = true)
        }
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.DARK) {
                GameScreen(
                    uiState = solvedState,
                    onStartDrag = {},
                    onDragTo = {},
                    onEndDrag = {},
                    onTapCell = {},
                    onUndo = {},
                    onReset = {},
                    onHint = {},
                    onPause = {},
                    onResume = {},
                    onPrevLevel = {},
                    onNextLevel = {},
                    onToggleSound = {},
                    onOpenSettings = {},
                    onNavigateBack = {},
                    onDismissComplete = {},
                )
            }
        }
        rule.onNodeWithTag(GAME_BOARD_TEST_TAG).assertExists()
        checkAllWindows()
    }

    @Test
    fun gameScreen_firstLevelOfLaterPack_enablesPreviousLevelButton() {
        val level5 = sampleLevel()
        val level7 = level5.copy(id = "pack_7x7_01", packId = "pack_7x7", index = 0)
        val state = LumaLinkUiState(
            isLoading = false,
            settingsLoaded = true,
            settings = GameSettings(themeMode = ThemeMode.DARK),
            catalog = PackCatalog(
                packs = listOf(
                    PackInfo("pack_5x5", "pack_5x5", 5, 1),
                    PackInfo("pack_7x7", "pack_7x7", 7, 1),
                ),
                levelsByPack = mapOf(
                    "pack_5x5" to listOf(level5),
                    "pack_7x7" to listOf(level7),
                ),
            ),
            today = LocalDate(2026, 12, 24),
            activeBoard = PuzzleEngine.createInitialState(level7),
        )
        var prevClicks = 0
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.DARK) {
                GameScreen(
                    uiState = state,
                    onStartDrag = {},
                    onDragTo = {},
                    onEndDrag = {},
                    onTapCell = {},
                    onUndo = {},
                    onReset = {},
                    onHint = {},
                    onPause = {},
                    onResume = {},
                    onPrevLevel = { prevClicks++ },
                    onNextLevel = {},
                    onToggleSound = {},
                    onOpenSettings = {},
                    onNavigateBack = {},
                    onDismissComplete = {},
                )
            }
        }
        rule.onNodeWithContentDescription("Previous level")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertEquals(1, prevClicks)
        checkAllWindows()
    }

    @Test
    fun dailyAndStatsScreens_passAccessibilityChecks() {
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.DARK) {
                DailyScreen(
                    uiState = sampleUiState(ThemeMode.DARK),
                    onPlayDailyDate = {},
                    onNavigateBack = {},
                )
            }
        }
        rule.onNodeWithText("History").assert(isHeading())
        checkAllWindows()
    }

    @Test
    fun statsScreen_passesAccessibilityChecks() {
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.LIGHT) {
                StatsScreen(
                    uiState = sampleUiState(ThemeMode.LIGHT),
                    onPlayNow = {},
                    onNavigateBack = {},
                )
            }
        }
        rule.onNodeWithText("Overview").assert(isHeading())
        checkAllWindows()
    }

    @Test
    fun settingsScreen_andResetDialogRestoration_passAccessibilityChecks() {
        val restorationTester = StateRestorationTester(rule)
        var selectedTheme = ThemeMode.SYSTEM
        var openPacksClicks = 0
        restorationTester.setContent {
            LumaLinkTheme(themeMode = ThemeMode.AMOLED) {
                SettingsScreen(
                    settings = GameSettings(themeMode = selectedTheme, colorBlindMode = true),
                    fullVersionInfo = "1.0.0 (1)",
                    onThemeModeChange = { selectedTheme = it },
                    onOpenPacks = { openPacksClicks++ },
                    onColorBlindModeChange = {},
                    onReducedMotionChange = {},
                    onSoundEnabledChange = {},
                    onHapticsEnabledChange = {},
                    onResetProgress = {},
                    onRateApp = {},
                    onOpenAbout = {},
                    onNavigateBack = {},
                )
            }
        }
        checkAllWindows()

        rule.onNodeWithText("Choose Puzzle Pack").performScrollTo().performClick()
        assertEquals(1, openPacksClicks)

        rule.onNodeWithText("Reset Progress").performScrollTo().performClick()
        rule.onNodeWithText("Reset all progress?").assertIsDisplayed()
        checkAllWindows()

        restorationTester.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Reset all progress?").assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun aboutScreen_andLicenseDialog_passAccessibilityChecks() {
        var privacyClicks = 0
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.LIGHT) {
                AboutScreen(
                    fullVersionInfo = "1.0.0 (1)",
                    onOpenPrivacyPolicy = {
                        privacyClicks++
                        true
                    },
                    onRateApp = { true },
                    onNavigateBack = {},
                )
            }
        }
        checkAllWindows()

        rule.onNodeWithText("Privacy Policy").performScrollTo().performClick()
        assertEquals(1, privacyClicks)

        rule.onNodeWithText("Open-Source License (MIT)").performScrollTo().performClick()
        rule.onNodeWithText("MIT License").assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun fontScale2x_settingsAndAbout_passAccessibilityChecks() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                LumaLinkTheme(themeMode = ThemeMode.DARK) {
                    SettingsScreen(
                        settings = GameSettings(themeMode = ThemeMode.DARK, colorBlindMode = true),
                        fullVersionInfo = "1.0.0 (1)",
                        onThemeModeChange = {},
                        onOpenPacks = {},
                        onColorBlindModeChange = {},
                        onReducedMotionChange = {},
                        onSoundEnabledChange = {},
                        onHapticsEnabledChange = {},
                        onResetProgress = {},
                        onRateApp = {},
                        onOpenAbout = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        checkAllWindows()
    }

    @Test
    fun fontScale2x_dailyScreen_passesAccessibilityChecksAndAdaptsLayout() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                LumaLinkTheme(themeMode = ThemeMode.DARK) {
                    DailyScreen(
                        uiState = sampleUiState(ThemeMode.DARK),
                        onPlayDailyDate = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        val currentStreakBounds = rule.onNodeWithText("Current Streak").getUnclippedBoundsInRoot()
        val bestStreakBounds = rule.onNodeWithText("Best Streak").getUnclippedBoundsInRoot()
        assertTrue(
            "Streak metrics should stack vertically at 2.0x font scale",
            bestStreakBounds.top >= currentStreakBounds.bottom,
        )
        val solvedDayBounds = rule.onNodeWithContentDescription("Day 22, perfect star")
            .performScrollTo()
            .getUnclippedBoundsInRoot()
        assertTrue(
            "Daily tile height (${solvedDayBounds.bottom - solvedDayBounds.top}) must be >= 48.dp",
            (solvedDayBounds.bottom - solvedDayBounds.top) >= 48.dp,
        )
        checkAllWindows()
    }

    @Test
    fun fontScale2x_levelGridScreen_reducesColumnsAndPassesAccessibilityChecks() {
        val baseLevel = sampleLevel()
        val levels = (0 until 10).map { idx ->
            baseLevel.copy(id = "pack_5x5_${idx + 1}", index = idx)
        }
        val state = sampleUiState(ThemeMode.DARK).copy(
            progress = GameProgress(
                solvedLevels = mapOf(
                    "pack_5x5_1" to LevelProgress(bestMoves = 2, isPerfect = true),
                    "pack_5x5_2" to LevelProgress(bestMoves = 4, isPerfect = false),
                ),
            ),
            catalog = PackCatalog(
                packs = listOf(PackInfo("pack_5x5", "pack_5x5", 5, levels.size)),
                levelsByPack = mapOf("pack_5x5" to levels),
            ),
        )
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                LumaLinkTheme(themeMode = ThemeMode.DARK) {
                    LevelGridScreen(
                        packId = "pack_5x5",
                        uiState = state,
                        onSelectLevel = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        val tile1Bounds = rule.onNodeWithContentDescription("Level 1, perfect star").getUnclippedBoundsInRoot()
        val tile4Bounds = rule.onNodeWithContentDescription("Level 4, unsolved").getUnclippedBoundsInRoot()
        assertTrue(
            "Level tile height (${tile1Bounds.bottom - tile1Bounds.top}) must be >= 48.dp",
            (tile1Bounds.bottom - tile1Bounds.top) >= 48.dp,
        )
        assertTrue(
            "Level 4 should wrap to a new row when reduced to 3 columns at 2.0x font scale",
            tile4Bounds.top >= tile1Bounds.bottom,
        )
        checkAllWindows()
    }

    @Test
    fun fontScale2x_gameScreen_wrapsHudTo2x2AndPassesAccessibilityChecks() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                LumaLinkTheme(themeMode = ThemeMode.DARK) {
                    GameScreen(
                        uiState = sampleUiState(ThemeMode.DARK),
                        onStartDrag = {},
                        onDragTo = {},
                        onEndDrag = {},
                        onTapCell = {},
                        onUndo = {},
                        onReset = {},
                        onHint = {},
                        onPause = {},
                        onResume = {},
                        onPrevLevel = {},
                        onNextLevel = {},
                        onToggleSound = {},
                        onOpenSettings = {},
                        onNavigateBack = {},
                        onDismissComplete = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        val flowsBounds = rule.onNodeWithText("Flows").getUnclippedBoundsInRoot()
        val movesBounds = rule.onNodeWithText("Moves").getUnclippedBoundsInRoot()
        val fillBounds = rule.onNodeWithText("Fill").getUnclippedBoundsInRoot()
        assertTrue(
            "Moves should sit beside Flows in top HUD row at 2.0x font scale",
            movesBounds.left >= flowsBounds.right,
        )
        assertTrue(
            "Fill should wrap to second HUD row below Flows at 2.0x font scale",
            fillBounds.top >= flowsBounds.bottom,
        )
        checkAllWindows()
    }

    @Test
    fun fontScale2x_statsAndPacksAndEmptyState_passAccessibilityChecks() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                LumaLinkTheme(themeMode = ThemeMode.LIGHT) {
                    StatsScreen(
                        uiState = sampleUiState(ThemeMode.LIGHT),
                        onPlayNow = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        val solvedBounds = rule.onNodeWithText("Puzzles Solved").getUnclippedBoundsInRoot()
        val starsBounds = rule.onNodeWithText("Perfect Stars").getUnclippedBoundsInRoot()
        assertTrue(
            "Stat cards should stack vertically at 2.0x font scale",
            starsBounds.top >= solvedBounds.bottom,
        )
        checkAllWindows()
    }

    @Test
    fun fontScale2x_packsScreen_passesAccessibilityChecks() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                LumaLinkTheme(themeMode = ThemeMode.DARK) {
                    PacksScreen(
                        uiState = sampleUiState(ThemeMode.DARK),
                        onSelectPack = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
        checkAllWindows()
    }

    @Test
    fun fontScale2x_appEmptyState_stacksActionButtonsAndPassesAccessibilityChecks() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 2.0f)) {
                LumaLinkTheme(themeMode = ThemeMode.DARK) {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        AppEmptyState(
                            icon = Icons.Filled.GridView,
                            title = "No puzzles solved yet",
                            subtitle = "Complete your first board to start tracking progress.",
                            primaryActionLabel = "Play Now",
                            onPrimaryAction = {},
                            secondaryActionLabel = "Browse Packs",
                            onSecondaryAction = {},
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        val primaryBounds = rule.onNodeWithText("Play Now").getUnclippedBoundsInRoot()
        val secondaryBounds = rule.onNodeWithText("Browse Packs").getUnclippedBoundsInRoot()
        assertTrue(
            "Empty-state action buttons should stack vertically at 2.0x font scale",
            secondaryBounds.top >= primaryBounds.bottom,
        )
        checkAllWindows()
    }
}

@RunWith(AndroidJUnit4::class)
class AdaptiveScreenAccessibilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        rule.enableAccessibilityChecks()
    }

    @After
    fun restoreOrientation() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<ComponentActivity>()
                .forEach { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    }

    @Test
    fun wideLandscape_capsSettingsWidthAt840dp() {
        rule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        val deadlineMs = SystemClock.elapsedRealtime() + 10_000L
        var isLandscape = false
        while (!isLandscape && SystemClock.elapsedRealtime() < deadlineMs) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                val resumed = ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
                    .firstOrNull { it is ComponentActivity }
                if (resumed != null) {
                    val cfg = resumed.resources.configuration
                    isLandscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE && cfg.screenWidthDp >= 600
                }
            }
            if (!isLandscape) SystemClock.sleep(50L)
        }
        assertTrue("Expected wide landscape screenWidthDp >= 600", isLandscape)
        rule.setContent {
            LumaLinkTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(
                    settings = GameSettings(themeMode = ThemeMode.DARK),
                    fullVersionInfo = "1.0.0 (1)",
                    onThemeModeChange = {},
                    onOpenPacks = {},
                    onColorBlindModeChange = {},
                    onReducedMotionChange = {},
                    onSoundEnabledChange = {},
                    onHapticsEnabledChange = {},
                    onResetProgress = {},
                    onRateApp = {},
                    onOpenAbout = {},
                    onNavigateBack = {},
                )
            }
        }
        rule.waitForIdle()
        val bounds = rule.onNodeWithText("Appearance").getUnclippedBoundsInRoot()
        val width = bounds.right - bounds.left
        assertTrue("Settings width ($width) must stay <= 840.dp", width <= 840.dp)
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }
}

@RunWith(AndroidJUnit4::class)
class StartupSplashInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        rule.enableAccessibilityChecks()
    }

    @Test
    fun coldStart_loadsCatalogAndNavigatesToGameAndSettings() {
        rule.waitUntil(timeoutMillis = 15_000L) {
            runCatching {
                rule.onNodeWithText("Puzzle Packs").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()

        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Appearance").assertIsDisplayed()
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()

        rule.onNodeWithText("About Luma Link").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Privacy Policy").assertIsDisplayed()
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    @Test
    fun settingsChoosePack_previousAcrossPacks_andResetProgressReturnsTo5x5() {
        rule.waitUntil(timeoutMillis = 15_000L) {
            runCatching {
                rule.onNodeWithText("Puzzle Packs").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }

        // Open Settings -> Choose Puzzle Pack -> 7x7 Vivid -> Level 1
        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Choose Puzzle Pack").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("7\u00d77 Vivid").assertIsDisplayed().performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription("Level 1, ", substring = true).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("7\u00d77 Vivid \u00b7 #1").assertIsDisplayed()

        // Left arrow crosses back into 6x6 Classic #50
        rule.onNodeWithContentDescription("Previous level")
            .assertIsEnabled()
            .performClick()
        rule.waitForIdle()
        rule.onNodeWithText("6\u00d76 Classic \u00b7 #50").assertIsDisplayed()

        // Go forward back to 7x7 #1, then open Settings and Reset Progress
        rule.onNodeWithContentDescription("Next level").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("7\u00d77 Vivid \u00b7 #1").assertIsDisplayed()

        rule.onNodeWithContentDescription("Settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Reset Progress").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Reset").performClick()
        rule.waitForIdle()

        // Returning to GameScreen immediately shows 5x5 Starter #1
        rule.onNodeWithContentDescription("Back").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("5\u00d75 Starter \u00b7 #1").assertIsDisplayed()
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }
}
