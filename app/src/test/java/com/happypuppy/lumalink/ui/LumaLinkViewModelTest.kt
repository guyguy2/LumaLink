package com.happypuppy.lumalink.ui

import app.cash.turbine.test
import com.happypuppy.lumalink.data.repository.ProgressRepository
import com.happypuppy.lumalink.data.repository.PuzzleCatalogRepository
import com.happypuppy.lumalink.data.repository.SettingsRepository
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
import com.happypuppy.lumalink.platform.SoundEngine
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LumaLinkViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private class FakeSettingsRepo : SettingsRepository {
        val flow = MutableStateFlow(GameSettings())
        override val settings: Flow<GameSettings> = flow
        override suspend fun setThemeMode(mode: ThemeMode) { flow.value = flow.value.copy(themeMode = mode) }
        override suspend fun setSoundEnabled(enabled: Boolean) { flow.value = flow.value.copy(soundEnabled = enabled) }
        override suspend fun setHapticsEnabled(enabled: Boolean) { flow.value = flow.value.copy(hapticsEnabled = enabled) }
        override suspend fun setColorBlindMode(enabled: Boolean) { flow.value = flow.value.copy(colorBlindMode = enabled) }
        override suspend fun setReducedMotionEnabled(enabled: Boolean) { flow.value = flow.value.copy(reducedMotionEnabled = enabled) }
        override suspend fun setLastPlayed(packId: String, levelIndex: Int) {
            flow.value = flow.value.copy(lastPackId = packId, lastLevelIndex = levelIndex)
        }
    }

    private class FakeProgressRepo : ProgressRepository {
        val flow = MutableStateFlow(GameProgress())
        override val progress: Flow<GameProgress> = flow
        override suspend fun recordLevelCompletion(levelId: String, moves: Int, isPerfect: Boolean, hintsUsed: Int) {
            val cur = flow.value
            val prev = cur.solvedLevels[levelId]
            val next = if (prev == null) LevelProgress(moves, isPerfect) else LevelProgress(minOf(prev.bestMoves, moves), prev.isPerfect || isPerfect)
            flow.value = cur.copy(
                solvedLevels = cur.solvedLevels + (levelId to next),
                totalMoves = cur.totalMoves + moves,
                totalHintsUsed = cur.totalHintsUsed + hintsUsed,
            )
        }
        override suspend fun recordDailyCompletion(dateIso: String, moves: Int, isPerfect: Boolean, hintsUsed: Int) {
            val cur = flow.value
            flow.value = cur.copy(
                dailyResults = cur.dailyResults + (dateIso to DailyResult(dateIso, moves, isPerfect)),
                totalMoves = cur.totalMoves + moves,
                totalHintsUsed = cur.totalHintsUsed + hintsUsed,
            )
        }
        override suspend fun resetAllProgress() { flow.value = GameProgress() }
    }

    private class FakeSoundEngine : SoundEngine {
        var completeCalls = 0
        var perfectCalls = 0
        var hintCalls = 0
        override fun setSoundEnabled(enabled: Boolean) = Unit
        override fun setHapticsEnabled(enabled: Boolean) = Unit
        override fun playStep(stepIndex: Int) = Unit
        override fun playConnect() = Unit
        override fun playCut() = Unit
        override fun playUndo() = Unit
        override fun playHint() { hintCalls++ }
        override fun playLevelComplete(isPerfect: Boolean) {
            completeCalls++
            if (isPerfect) perfectCalls++
        }
        override fun pause() = Unit
        override fun resume() = Unit
        override fun release() = Unit
    }

    private fun sample3x3Level(id: String, packId: String, index: Int): PuzzleLevel {
        // 3x3 board with 2 pairs:
        // Color 0: (0,0)-(0,1)-(0,2)-(1,2)-(2,2)
        // Color 1: (1,0)-(2,0)-(2,1)-(1,1)
        val path0 = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 2), GridPos(2, 2))
        val path1 = listOf(GridPos(1, 0), GridPos(2, 0), GridPos(2, 1), GridPos(1, 1))
        return PuzzleLevel(
            id = id,
            packId = packId,
            index = index,
            size = 3,
            pairs = listOf(
                EndpointPair(0, path0.first(), path0.last()),
                EndpointPair(1, path1.first(), path1.last()),
            ),
            solution = mapOf(0 to path0, 1 to path1),
            difficultyScore = 10,
        )
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun solvingPackLevelInParMoves_awardsPerfectStarAndRecordsProgress() = runTest {
        val level0 = sample3x3Level("pack_5x5_01", "pack_5x5", 0)
        val level1 = sample3x3Level("pack_5x5_02", "pack_5x5", 1)
        val catalogRepo = object : PuzzleCatalogRepository {
            override suspend fun getPackCatalog() = PackCatalog(
                packs = listOf(PackInfo("pack_5x5", "pack_5x5", 5, 2)),
                levelsByPack = mapOf("pack_5x5" to listOf(level0, level1)),
            )
            override suspend fun getDailyPool() = listOf(sample3x3Level("daily_001", "daily", 0))
        }
        val settingsRepo = FakeSettingsRepo()
        val progressRepo = FakeProgressRepo()
        val sound = FakeSoundEngine()

        val vm = LumaLinkViewModel(
            catalogRepository = catalogRepo,
            settingsRepository = settingsRepo,
            progressRepository = progressRepo,
            soundEngine = sound,
            ioDispatcher = testDispatcher,
            dateProvider = { LocalDate(2026, 12, 22) },
        )

        vm.uiState.test {
            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertEquals(2, loaded.totalPackLevels)

            vm.openPackLevel("pack_5x5", 0)
            val opened = expectMostRecentItem()
            assertNotNull(opened.activeBoard)

            // Drag path 0 cleanly
            vm.onStartDrag(GridPos(0, 0))
            vm.onDragTo(GridPos(0, 1))
            vm.onDragTo(GridPos(0, 2))
            vm.onDragTo(GridPos(1, 2))
            vm.onDragTo(GridPos(2, 2))
            vm.onEndDrag()

            // Drag path 1 cleanly
            vm.onStartDrag(GridPos(1, 0))
            vm.onDragTo(GridPos(2, 0))
            vm.onDragTo(GridPos(2, 1))
            vm.onDragTo(GridPos(1, 1))
            vm.onEndDrag()

            val solved = expectMostRecentItem()
            assertTrue(solved.activeBoard!!.isSolved)
            assertTrue(solved.activeBoard!!.isPerfect)
            assertTrue(solved.showCompletionModal)
            assertEquals(1, solved.totalSolvedPackLevels)
            assertEquals(1, solved.totalPerfectStars)
            assertEquals(1, sound.perfectCalls)

            // Next level advances to index 1
            assertTrue(vm.onNextPackLevel())
            val next = expectMostRecentItem()
            assertEquals("pack_5x5_02", next.activeBoard?.level?.id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun dailyChallengeCompletion_recordsStreakAndSettingsUpdate() = runTest {
        val dailyLevel = sample3x3Level("daily_001", "daily", 0)
        val catalogRepo = object : PuzzleCatalogRepository {
            override suspend fun getPackCatalog() = PackCatalog(emptyList(), emptyMap())
            override suspend fun getDailyPool() = listOf(dailyLevel)
        }
        val settingsRepo = FakeSettingsRepo()
        val progressRepo = FakeProgressRepo()
        val sound = FakeSoundEngine()

        val vm = LumaLinkViewModel(
            catalogRepository = catalogRepo,
            settingsRepository = settingsRepo,
            progressRepository = progressRepo,
            soundEngine = sound,
            ioDispatcher = testDispatcher,
            dateProvider = { LocalDate(2026, 12, 22) },
        )

        vm.openDailyLevel(LocalDate(2026, 12, 22))
        // Solve via 2 hints
        vm.onHint()
        vm.onHint()

        val state = vm.uiState.value
        assertTrue(state.activeBoard!!.isSolved)
        assertFalse("Hinted solve should not award Perfect Star", state.activeBoard!!.isPerfect)
        assertTrue(state.isTodayDailySolved)
        assertEquals(1, state.currentDailyStreak)
        assertEquals(1, sound.hintCalls)
        assertEquals(1, sound.completeCalls)

        vm.setThemeMode(ThemeMode.AMOLED)
        vm.setColorBlindMode(true)
        assertEquals(ThemeMode.AMOLED, vm.uiState.value.settings.themeMode)
        assertTrue(vm.uiState.value.settings.colorBlindMode)
    }

    private fun multiPackCatalogRepo(): PuzzleCatalogRepository {
        val p5 = listOf(
            sample3x3Level("pack_5x5_01", "pack_5x5", 0),
            sample3x3Level("pack_5x5_02", "pack_5x5", 1),
        )
        val p6 = listOf(
            sample3x3Level("pack_6x6_01", "pack_6x6", 0),
            sample3x3Level("pack_6x6_02", "pack_6x6", 1),
        )
        val p7 = listOf(
            sample3x3Level("pack_7x7_01", "pack_7x7", 0),
            sample3x3Level("pack_7x7_02", "pack_7x7", 1),
        )
        return object : PuzzleCatalogRepository {
            override suspend fun getPackCatalog() = PackCatalog(
                packs = listOf(
                    PackInfo("pack_5x5", "pack_5x5", 5, 2),
                    PackInfo("pack_6x6", "pack_6x6", 6, 2),
                    PackInfo("pack_7x7", "pack_7x7", 7, 2),
                ),
                levelsByPack = mapOf(
                    "pack_5x5" to p5,
                    "pack_6x6" to p6,
                    "pack_7x7" to p7,
                ),
            )
            override suspend fun getDailyPool() = listOf(sample3x3Level("daily_001", "daily", 0))
        }
    }

    @Test
    fun resetAllProgress_resetsLastPlayedAndActiveBoardToFirst5x5Level() = runTest {
        val settingsRepo = FakeSettingsRepo()
        val progressRepo = FakeProgressRepo()
        val vm = LumaLinkViewModel(
            catalogRepository = multiPackCatalogRepo(),
            settingsRepository = settingsRepo,
            progressRepository = progressRepo,
            soundEngine = FakeSoundEngine(),
            ioDispatcher = testDispatcher,
            dateProvider = { LocalDate(2026, 12, 24) },
        )

        vm.openPackLevel("pack_7x7", 1)
        vm.onHint()
        vm.onHint()
        assertEquals("pack_7x7", vm.uiState.value.settings.lastPackId)
        assertEquals(1, vm.uiState.value.settings.lastLevelIndex)
        assertEquals(1, vm.uiState.value.totalSolvedPackLevels)

        vm.resetAllProgress()

        val state = vm.uiState.value
        assertEquals(0, state.totalSolvedPackLevels)
        assertEquals(0, state.totalPerfectStars)
        assertEquals("pack_5x5", state.settings.lastPackId)
        assertEquals(0, state.settings.lastLevelIndex)
        assertEquals("pack_5x5" to 0, state.nextUnsolvedTarget())
        assertEquals("pack_5x5_01", state.activeBoard?.level?.id)
        assertEquals("pack_5x5", state.activeBoard?.level?.packId)
        assertEquals(0, state.activeBoard?.level?.index)
        assertFalse(state.isDailyActive)
        assertFalse(state.showCompletionModal)
    }

    @Test
    fun resetAllProgress_withoutActiveBoard_resetsNextUnsolvedTargetTo5x5() = runTest {
        val settingsRepo = FakeSettingsRepo().apply {
            flow.value = GameSettings(lastPackId = "pack_7x7", lastLevelIndex = 1)
        }
        val progressRepo = FakeProgressRepo().apply {
            flow.value = GameProgress(
                solvedLevels = mapOf("pack_7x7_01" to LevelProgress(bestMoves = 2, isPerfect = true)),
                totalMoves = 2,
            )
        }
        val vm = LumaLinkViewModel(
            catalogRepository = multiPackCatalogRepo(),
            settingsRepository = settingsRepo,
            progressRepository = progressRepo,
            soundEngine = FakeSoundEngine(),
            ioDispatcher = testDispatcher,
            dateProvider = { LocalDate(2026, 12, 24) },
        )

        assertEquals("pack_7x7" to 1, vm.uiState.value.nextUnsolvedTarget())
        assertNull(vm.uiState.value.activeBoard)

        vm.resetAllProgress()

        val state = vm.uiState.value
        assertEquals("pack_5x5", state.settings.lastPackId)
        assertEquals(0, state.settings.lastLevelIndex)
        assertEquals("pack_5x5" to 0, state.nextUnsolvedTarget())
        assertNull(state.activeBoard)
    }

    @Test
    fun resetAllProgress_fromActiveDaily_switchesActiveBoardToFirst5x5Level() = runTest {
        val vm = LumaLinkViewModel(
            catalogRepository = multiPackCatalogRepo(),
            settingsRepository = FakeSettingsRepo().apply {
                flow.value = GameSettings(lastPackId = "pack_7x7", lastLevelIndex = 1)
            },
            progressRepository = FakeProgressRepo(),
            soundEngine = FakeSoundEngine(),
            ioDispatcher = testDispatcher,
            dateProvider = { LocalDate(2026, 12, 24) },
        )

        vm.openDailyLevel(LocalDate(2026, 12, 24))
        vm.onHint()
        assertTrue(vm.uiState.value.isDailyActive)

        vm.resetAllProgress()

        val state = vm.uiState.value
        assertFalse(state.isDailyActive)
        assertEquals("", state.activeDailyDateIso)
        assertEquals("pack_5x5_01", state.activeBoard?.level?.id)
        assertEquals("pack_5x5", state.settings.lastPackId)
        assertEquals(0, state.settings.lastLevelIndex)
    }

    @Test
    fun previousAndNextPackLevel_crossPackBoundariesSymmetrically() = runTest {
        val settingsRepo = FakeSettingsRepo()
        val progressRepo = FakeProgressRepo()
        val vm = LumaLinkViewModel(
            catalogRepository = multiPackCatalogRepo(),
            settingsRepository = settingsRepo,
            progressRepository = progressRepo,
            soundEngine = FakeSoundEngine(),
            ioDispatcher = testDispatcher,
            dateProvider = { LocalDate(2026, 12, 24) },
        )

        vm.openPackLevel("pack_7x7", 0)
        assertEquals("pack_7x7_01", vm.uiState.value.activeBoard?.level?.id)

        // Left arrow from 7x7 #1 crosses back into 6x6 #2, then 6x6 #1, then 5x5 #2, then 5x5 #1
        assertTrue(vm.onPreviousPackLevel())
        assertEquals("pack_6x6_02", vm.uiState.value.activeBoard?.level?.id)
        assertEquals("pack_6x6", vm.uiState.value.settings.lastPackId)
        assertEquals(1, vm.uiState.value.settings.lastLevelIndex)

        assertTrue(vm.onPreviousPackLevel())
        assertEquals("pack_6x6_01", vm.uiState.value.activeBoard?.level?.id)

        assertTrue(vm.onPreviousPackLevel())
        assertEquals("pack_5x5_02", vm.uiState.value.activeBoard?.level?.id)

        assertTrue(vm.onPreviousPackLevel())
        assertEquals("pack_5x5_01", vm.uiState.value.activeBoard?.level?.id)

        // Cannot go earlier than the first level of the first pack
        assertFalse(vm.onPreviousPackLevel())
        assertEquals("pack_5x5_01", vm.uiState.value.activeBoard?.level?.id)

        // Right arrow crosses forward symmetrically through all packs
        assertTrue(vm.onNextPackLevel())
        assertEquals("pack_5x5_02", vm.uiState.value.activeBoard?.level?.id)
        assertTrue(vm.onNextPackLevel())
        assertEquals("pack_6x6_01", vm.uiState.value.activeBoard?.level?.id)
        assertTrue(vm.onNextPackLevel())
        assertEquals("pack_6x6_02", vm.uiState.value.activeBoard?.level?.id)
        assertTrue(vm.onNextPackLevel())
        assertEquals("pack_7x7_01", vm.uiState.value.activeBoard?.level?.id)
        assertTrue(vm.onNextPackLevel())
        assertEquals("pack_7x7_02", vm.uiState.value.activeBoard?.level?.id)
        assertFalse(vm.onNextPackLevel())

        // Daily mode disables pack prev/next navigation
        vm.openDailyLevel(LocalDate(2026, 12, 24))
        assertFalse(vm.onPreviousPackLevel())
        assertFalse(vm.onNextPackLevel())
    }
}
