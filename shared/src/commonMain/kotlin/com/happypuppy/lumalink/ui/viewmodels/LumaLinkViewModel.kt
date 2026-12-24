package com.happypuppy.lumalink.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.lumalink.data.repository.ProgressRepository
import com.happypuppy.lumalink.data.repository.PuzzleCatalogRepository
import com.happypuppy.lumalink.data.repository.SettingsRepository
import com.happypuppy.lumalink.domain.engine.DailyScheduler
import com.happypuppy.lumalink.domain.engine.PuzzleEngine
import com.happypuppy.lumalink.domain.model.BoardState
import com.happypuppy.lumalink.domain.model.DragFeedbackEvent
import com.happypuppy.lumalink.domain.model.GameProgress
import com.happypuppy.lumalink.domain.model.GameSettings
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.domain.model.PackCatalog
import com.happypuppy.lumalink.domain.model.PuzzleLevel
import com.happypuppy.lumalink.domain.model.ThemeMode
import com.happypuppy.lumalink.platform.SoundEngine
import com.happypuppy.lumalink.platform.currentLocalDate
import com.happypuppy.lumalink.platform.logE
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

data class LumaLinkUiState(
    val isLoading: Boolean = true,
    val loadError: Boolean = false,
    val settingsLoaded: Boolean = false,
    val settings: GameSettings = GameSettings(),
    val progress: GameProgress = GameProgress(),
    val catalog: PackCatalog = PackCatalog(emptyList(), emptyMap()),
    val dailyPool: List<PuzzleLevel> = emptyList(),
    val today: LocalDate = currentLocalDate(),
    val activeBoard: BoardState? = null,
    val isDailyActive: Boolean = false,
    val activeDailyDateIso: String = "",
    val isPaused: Boolean = false,
    val showCompletionModal: Boolean = false,
) {
    val totalPackLevels: Int
        get() = catalog.packs.sumOf { it.levelCount }

    val totalSolvedPackLevels: Int
        get() {
            val packLevelIds = catalog.levelsByPack.values.flatten().map { it.id }.toSet()
            return progress.solvedLevels.keys.count { it in packLevelIds }
        }

    val totalPerfectStars: Int
        get() = progress.solvedLevels.values.count { it.isPerfect } +
            progress.dailyResults.values.count { it.isPerfect }

    val currentDailyStreak: Int
        get() = DailyScheduler.currentStreak(progress.dailyResults.keys, today)

    val longestDailyStreak: Int
        get() = DailyScheduler.longestStreak(progress.dailyResults.keys)

    val isTodayDailySolved: Boolean
        get() = progress.dailyResults.containsKey(today.toString())

    fun solvedCountForPack(packId: String): Int {
        val levels = catalog.levelsByPack[packId].orEmpty()
        return levels.count { progress.solvedLevels.containsKey(it.id) }
    }

    fun perfectCountForPack(packId: String): Int {
        val levels = catalog.levelsByPack[packId].orEmpty()
        return levels.count { progress.solvedLevels[it.id]?.isPerfect == true }
    }

    fun nextUnsolvedTarget(): Pair<String, Int> {
        val preferredPack = settings.lastPackId
        val preferredLevels = catalog.levelsByPack[preferredPack].orEmpty()
        if (preferredLevels.isNotEmpty()) {
            val idx = settings.lastLevelIndex.coerceIn(0, preferredLevels.lastIndex)
            if (!progress.solvedLevels.containsKey(preferredLevels[idx].id)) {
                return preferredPack to idx
            }
            val nextInPack = preferredLevels.indexOfFirst { !progress.solvedLevels.containsKey(it.id) }
            if (nextInPack >= 0) return preferredPack to nextInPack
        }
        for (pack in catalog.packs) {
            val levels = catalog.levelsByPack[pack.id].orEmpty()
            val firstUnsolved = levels.indexOfFirst { !progress.solvedLevels.containsKey(it.id) }
            if (firstUnsolved >= 0) return pack.id to firstUnsolved
        }
        return (catalog.packs.firstOrNull()?.id ?: "pack_5x5") to 0
    }

    fun previousPackTarget(): Pair<String, Int>? {
        val board = activeBoard ?: return null
        if (isDailyActive) return null
        val prevIdx = board.level.index - 1
        if (prevIdx >= 0) {
            val levels = catalog.levelsByPack[board.level.packId].orEmpty()
            if (prevIdx in levels.indices) return board.level.packId to prevIdx
        }
        val packIdx = catalog.packs.indexOfFirst { it.id == board.level.packId }
        if (packIdx > 0) {
            for (i in (packIdx - 1) downTo 0) {
                val prevPackId = catalog.packs[i].id
                val prevLevels = catalog.levelsByPack[prevPackId].orEmpty()
                if (prevLevels.isNotEmpty()) return prevPackId to prevLevels.lastIndex
            }
        }
        return null
    }

    fun nextPackTarget(): Pair<String, Int>? {
        val board = activeBoard ?: return null
        if (isDailyActive) return null
        val levels = catalog.levelsByPack[board.level.packId].orEmpty()
        val nextIdx = board.level.index + 1
        if (nextIdx in levels.indices) return board.level.packId to nextIdx
        val packIdx = catalog.packs.indexOfFirst { it.id == board.level.packId }
        if (packIdx >= 0) {
            for (i in (packIdx + 1) until catalog.packs.size) {
                val nextPackId = catalog.packs[i].id
                val nextLevels = catalog.levelsByPack[nextPackId].orEmpty()
                if (nextLevels.isNotEmpty()) return nextPackId to 0
            }
        }
        return null
    }
}

class LumaLinkViewModel(
    private val catalogRepository: PuzzleCatalogRepository,
    private val settingsRepository: SettingsRepository,
    private val progressRepository: ProgressRepository,
    private val soundEngine: SoundEngine,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val dateProvider: () -> LocalDate = { currentLocalDate() },
) : ViewModel() {

    companion object {
        private const val TAG = "LumaLinkViewModel"
    }

    private val _uiState = MutableStateFlow(LumaLinkUiState(today = dateProvider()))
    val uiState: StateFlow<LumaLinkUiState> = _uiState.asStateFlow()

    private var recordedCompletionForCurrentBoard = false

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                soundEngine.setSoundEnabled(settings.soundEnabled)
                soundEngine.setHapticsEnabled(settings.hapticsEnabled)
                _uiState.update { it.copy(settings = settings, settingsLoaded = true) }
            }
        }
        viewModelScope.launch {
            progressRepository.progress.collect { progress ->
                _uiState.update { it.copy(progress = progress) }
            }
        }
        loadCatalog()
    }

    fun loadCatalog() {
        viewModelScope.launch(ioDispatcher) {
            runCatching {
                val catalog = catalogRepository.getPackCatalog()
                val daily = catalogRepository.getDailyPool()
                catalog to daily
            }.onSuccess { (catalog, daily) ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = false,
                        catalog = catalog,
                        dailyPool = daily,
                        today = dateProvider(),
                    )
                }
            }.onFailure { err ->
                logE(TAG, "Failed to load puzzle catalog", err)
                _uiState.update { it.copy(isLoading = false, loadError = true) }
            }
        }
    }

    fun refreshToday() {
        _uiState.update { it.copy(today = dateProvider()) }
    }

    fun openPackLevel(packId: String, levelIndex: Int) {
        val state = _uiState.value
        val levels = state.catalog.levelsByPack[packId].orEmpty()
        if (levels.isEmpty()) return
        val clamped = levelIndex.coerceIn(0, levels.lastIndex)
        val level = levels[clamped]
        recordedCompletionForCurrentBoard = false
        _uiState.update {
            it.copy(
                activeBoard = PuzzleEngine.createInitialState(level),
                isDailyActive = false,
                activeDailyDateIso = "",
                isPaused = false,
                showCompletionModal = false,
            )
        }
        viewModelScope.launch {
            settingsRepository.setLastPlayed(packId, clamped)
        }
    }

    fun openDailyLevel(date: LocalDate = dateProvider()) {
        val state = _uiState.value
        val pool = state.dailyPool
        if (pool.isEmpty()) return
        val index = DailyScheduler.dailyPuzzleIndex(date, pool.size)
        val level = pool[index]
        recordedCompletionForCurrentBoard = false
        _uiState.update {
            it.copy(
                activeBoard = PuzzleEngine.createInitialState(level),
                isDailyActive = true,
                activeDailyDateIso = date.toString(),
                isPaused = false,
                showCompletionModal = false,
                today = dateProvider(),
            )
        }
    }

    fun onStartDrag(pos: GridPos) {
        val board = _uiState.value.activeBoard ?: return
        if (_uiState.value.isPaused || _uiState.value.showCompletionModal) return
        val next = PuzzleEngine.startDrag(board, pos)
        applyBoardTransition(next)
    }

    fun onDragTo(pos: GridPos) {
        val board = _uiState.value.activeBoard ?: return
        if (_uiState.value.isPaused || _uiState.value.showCompletionModal) return
        val next = PuzzleEngine.dragTo(board, pos)
        if (next != board) {
            applyBoardTransition(next)
        }
    }

    fun onEndDrag() {
        val board = _uiState.value.activeBoard ?: return
        val next = PuzzleEngine.endDrag(board)
        applyBoardTransition(next)
    }

    fun onTapCell(pos: GridPos) {
        val board = _uiState.value.activeBoard ?: return
        if (_uiState.value.isPaused || _uiState.value.showCompletionModal) return
        val next = PuzzleEngine.tapCell(board, pos)
        if (next != board) {
            applyBoardTransition(next)
        }
    }

    fun onUndo() {
        val board = _uiState.value.activeBoard ?: return
        if (!board.canUndo) return
        val next = PuzzleEngine.undo(board)
        applyBoardTransition(next)
    }

    fun onResetBoard() {
        val board = _uiState.value.activeBoard ?: return
        recordedCompletionForCurrentBoard = false
        val next = PuzzleEngine.reset(board)
        _uiState.update {
            it.copy(
                activeBoard = next,
                isPaused = false,
                showCompletionModal = false,
            )
        }
        soundEngine.playUndo()
    }

    fun onHint() {
        val board = _uiState.value.activeBoard ?: return
        if (_uiState.value.isPaused || _uiState.value.showCompletionModal) return
        val next = PuzzleEngine.applyHint(board)
        if (next != board) {
            applyBoardTransition(next)
        }
    }

    fun onPause() {
        _uiState.update { it.copy(isPaused = true) }
    }

    fun onResume() {
        _uiState.update { it.copy(isPaused = false) }
    }

    fun onDismissCompletionModal() {
        _uiState.update { it.copy(showCompletionModal = false) }
    }

    fun onNextPackLevel(): Boolean {
        val (packId, levelIndex) = _uiState.value.nextPackTarget() ?: return false
        openPackLevel(packId, levelIndex)
        return true
    }

    fun onPreviousPackLevel(): Boolean {
        val (packId, levelIndex) = _uiState.value.previousPackTarget() ?: return false
        openPackLevel(packId, levelIndex)
        return true
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setColorBlindMode(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setColorBlindMode(enabled) }
    }

    fun setReducedMotionEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReducedMotionEnabled(enabled) }
    }

    fun resetAllProgress() {
        val state = _uiState.value
        val firstPack = state.catalog.packs.firstOrNull {
            state.catalog.levelsByPack[it.id].orEmpty().isNotEmpty()
        }
        val firstPackId = firstPack?.id ?: state.catalog.packs.firstOrNull()?.id ?: "pack_5x5"
        val firstLevel = state.catalog.levelsByPack[firstPackId]?.firstOrNull()
        recordedCompletionForCurrentBoard = false
        _uiState.update { current ->
            val updatedBoard = when {
                current.activeBoard == null -> null
                firstLevel != null -> PuzzleEngine.createInitialState(firstLevel)
                else -> PuzzleEngine.reset(current.activeBoard)
            }
            current.copy(
                progress = GameProgress(),
                settings = current.settings.copy(
                    lastPackId = firstPackId,
                    lastLevelIndex = 0,
                ),
                activeBoard = updatedBoard,
                isDailyActive = if (firstLevel != null) false else current.isDailyActive,
                activeDailyDateIso = if (firstLevel != null) "" else current.activeDailyDateIso,
                isPaused = false,
                showCompletionModal = false,
            )
        }
        viewModelScope.launch {
            progressRepository.resetAllProgress()
            settingsRepository.setLastPlayed(firstPackId, 0)
        }
    }

    fun onAppBackground() {
        soundEngine.pause()
    }

    fun onAppForeground() {
        soundEngine.resume()
        refreshToday()
    }

    private fun applyBoardTransition(next: BoardState) {
        val justSolved = next.isSolved && !recordedCompletionForCurrentBoard

        when (next.lastEvent) {
            DragFeedbackEvent.STEP -> {
                val stepLen = next.activeColorId?.let { next.paths[it]?.size ?: 1 } ?: 1
                soundEngine.playStep(stepLen)
            }
            DragFeedbackEvent.BACKTRACK -> soundEngine.playUndo()
            DragFeedbackEvent.CONNECT -> soundEngine.playConnect()
            DragFeedbackEvent.CUT -> soundEngine.playCut()
            DragFeedbackEvent.CLEAR, DragFeedbackEvent.UNDO, DragFeedbackEvent.RESET -> soundEngine.playUndo()
            DragFeedbackEvent.HINT -> soundEngine.playHint()
            DragFeedbackEvent.SOLVED -> if (justSolved) soundEngine.playLevelComplete(isPerfect = false)
            DragFeedbackEvent.PERFECT_SOLVED -> if (justSolved) soundEngine.playLevelComplete(isPerfect = true)
            DragFeedbackEvent.NONE -> Unit
        }

        if (justSolved) {
            recordedCompletionForCurrentBoard = true
            val isDaily = _uiState.value.isDailyActive
            val dailyIso = _uiState.value.activeDailyDateIso
            viewModelScope.launch {
                if (isDaily && dailyIso.isNotBlank()) {
                    progressRepository.recordDailyCompletion(
                        dateIso = dailyIso,
                        moves = next.moveCount,
                        isPerfect = next.isPerfect,
                        hintsUsed = next.hintsUsed,
                    )
                } else {
                    progressRepository.recordLevelCompletion(
                        levelId = next.level.id,
                        moves = next.moveCount,
                        isPerfect = next.isPerfect,
                        hintsUsed = next.hintsUsed,
                    )
                }
            }
        }

        _uiState.update {
            it.copy(
                activeBoard = next,
                showCompletionModal = it.showCompletionModal || justSolved,
            )
        }
    }
}
