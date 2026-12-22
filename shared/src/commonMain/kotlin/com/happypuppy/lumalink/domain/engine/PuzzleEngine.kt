package com.happypuppy.lumalink.domain.engine

import com.happypuppy.lumalink.domain.model.BoardState
import com.happypuppy.lumalink.domain.model.DragFeedbackEvent
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.domain.model.MoveSnapshot
import com.happypuppy.lumalink.domain.model.PuzzleLevel

object PuzzleEngine {

    fun createInitialState(level: PuzzleLevel): BoardState = BoardState(level = level)

    fun startDrag(state: BoardState, pos: GridPos): BoardState {
        val base = if (state.activeColorId != null) endDrag(state) else state
        if (!base.level.inBounds(pos)) {
            return base.copy(
                activeColorId = null,
                lastCutCells = emptySet(),
                lastConnectedColorId = null,
                lastEvent = DragFeedbackEvent.NONE,
            )
        }

        val endpointColor = base.level.endpointColorAt(pos)
        if (endpointColor != null) {
            val snapshot = base.toSnapshot()
            val newPaths = base.paths.toMutableMap()
            newPaths[endpointColor] = listOf(pos)
            return base.copy(
                paths = newPaths,
                activeColorId = endpointColor,
                undoStack = base.undoStack + snapshot,
                lastCutCells = emptySet(),
                lastConnectedColorId = null,
                lastEvent = DragFeedbackEvent.NONE,
            )
        }

        val pathEntry = base.paths.entries.firstOrNull { (_, path) -> pos in path }
        if (pathEntry != null) {
            val (colorId, existingPath) = pathEntry
            val idx = existingPath.indexOf(pos)
            val snapshot = base.toSnapshot()
            val truncated = existingPath.subList(0, idx + 1)
            val newPaths = base.paths.toMutableMap()
            newPaths[colorId] = truncated
            return base.copy(
                paths = newPaths,
                activeColorId = colorId,
                undoStack = base.undoStack + snapshot,
                lastCutCells = emptySet(),
                lastConnectedColorId = null,
                lastEvent = DragFeedbackEvent.NONE,
            )
        }

        return base.copy(
            activeColorId = null,
            lastCutCells = emptySet(),
            lastConnectedColorId = null,
            lastEvent = DragFeedbackEvent.NONE,
        )
    }

    fun dragTo(state: BoardState, pos: GridPos): BoardState {
        val activeColor = state.activeColorId ?: return state
        if (!state.level.inBounds(pos)) return state
        val currentPath = state.paths[activeColor] ?: return state
        val tail = currentPath.lastOrNull() ?: return state
        if (pos == tail) return state

        return when (val dist = tail.manhattanDistanceTo(pos)) {
            1 -> stepSingleCell(state, pos)
            2 -> dragDistanceTwo(state, activeColor, tail, pos)
            in 3..4 -> dragFastJump(state, activeColor, tail, pos)
            else -> state
        }
    }

    fun endDrag(state: BoardState): BoardState {
        val activeColor = state.activeColorId ?: return state
        val newPaths = state.paths.toMutableMap()
        val activePath = newPaths[activeColor]
        val hadClearedExisting = activePath != null && activePath.size < 2
        if (hadClearedExisting) {
            newPaths.remove(activeColor)
        }

        val topSnapshot = state.undoStack.lastOrNull()
        if (topSnapshot != null && topSnapshot.paths == newPaths) {
            return state.copy(
                paths = newPaths,
                activeColorId = null,
                moveCount = topSnapshot.moveCount,
                lastMovedColorId = topSnapshot.lastMovedColorId,
                hintsUsed = topSnapshot.hintsUsed,
                undoStack = state.undoStack.dropLast(1),
                lastCutCells = emptySet(),
                lastConnectedColorId = null,
                lastEvent = DragFeedbackEvent.NONE,
            )
        }

        val finalized = state.copy(
            paths = newPaths,
            activeColorId = null,
        )
        val event = when {
            finalized.isPerfect -> DragFeedbackEvent.PERFECT_SOLVED
            finalized.isSolved -> DragFeedbackEvent.SOLVED
            hadClearedExisting -> DragFeedbackEvent.CLEAR
            else -> state.lastEvent
        }
        return finalized.copy(lastEvent = event)
    }

    fun tapCell(state: BoardState, pos: GridPos): BoardState {
        if (!state.level.inBounds(pos)) return state
        val endpointColor = state.level.endpointColorAt(pos) ?: return state
        val existing = state.paths[endpointColor]
        if (existing.isNullOrEmpty()) return state

        val snapshot = state.toSnapshot()
        return state.copy(
            paths = state.paths - endpointColor,
            activeColorId = null,
            undoStack = state.undoStack + snapshot,
            lastCutCells = emptySet(),
            lastConnectedColorId = null,
            lastEvent = DragFeedbackEvent.CLEAR,
        )
    }

    fun undo(state: BoardState): BoardState {
        if (state.undoStack.isEmpty()) return state
        val snapshot = state.undoStack.last()
        return state.copy(
            paths = snapshot.paths,
            activeColorId = null,
            moveCount = snapshot.moveCount,
            lastMovedColorId = snapshot.lastMovedColorId,
            hintsUsed = snapshot.hintsUsed,
            undoStack = state.undoStack.dropLast(1),
            lastCutCells = emptySet(),
            lastConnectedColorId = null,
            lastEvent = DragFeedbackEvent.UNDO,
        )
    }

    fun reset(state: BoardState): BoardState {
        if (state.paths.isEmpty() && state.moveCount == 0 && state.hintsUsed == 0) {
            return state.copy(
                activeColorId = null,
                lastCutCells = emptySet(),
                lastConnectedColorId = null,
                lastEvent = DragFeedbackEvent.NONE,
            )
        }
        val snapshot = state.toSnapshot()
        return state.copy(
            paths = emptyMap(),
            activeColorId = null,
            moveCount = 0,
            lastMovedColorId = null,
            hintsUsed = 0,
            undoStack = state.undoStack + snapshot,
            lastCutCells = emptySet(),
            lastConnectedColorId = null,
            lastEvent = DragFeedbackEvent.RESET,
        )
    }

    fun applyHint(state: BoardState): BoardState {
        val base = if (state.activeColorId != null) endDrag(state) else state
        val targetPair = base.level.pairs.firstOrNull { pair ->
            val solutionPath = base.level.solution[pair.colorId] ?: return@firstOrNull false
            val currentPath = base.paths[pair.colorId]
            currentPath != solutionPath && currentPath != solutionPath.reversed()
        } ?: return base

        val targetColor = targetPair.colorId
        val solutionPath = base.level.solution[targetColor] ?: return base
        val solutionCells = solutionPath.toSet()

        val snapshot = base.toSnapshot()
        val newPaths = base.paths.toMutableMap()
        val cutCells = mutableSetOf<GridPos>()

        for ((otherColor, otherPath) in base.paths) {
            if (otherColor == targetColor) continue
            val firstHit = otherPath.indexOfFirst { it in solutionCells }
            if (firstHit >= 0) {
                val kept = otherPath.subList(0, firstHit)
                if (kept.size < 2) {
                    cutCells.addAll(otherPath)
                    newPaths.remove(otherColor)
                } else {
                    cutCells.addAll(otherPath.subList(firstHit, otherPath.size))
                    newPaths[otherColor] = kept
                }
            }
        }

        newPaths[targetColor] = solutionPath
        val newHintsUsed = base.hintsUsed + 1
        val newMoveCount = if (base.lastMovedColorId != targetColor) base.moveCount + 1 else base.moveCount

        val nextState = base.copy(
            paths = newPaths,
            activeColorId = null,
            moveCount = newMoveCount,
            lastMovedColorId = targetColor,
            hintsUsed = newHintsUsed,
            undoStack = base.undoStack + snapshot,
            lastCutCells = cutCells,
            lastConnectedColorId = targetColor,
        )
        val event = if (nextState.isSolved) DragFeedbackEvent.SOLVED else DragFeedbackEvent.HINT
        return nextState.copy(lastEvent = event)
    }

    private fun dragDistanceTwo(
        state: BoardState,
        activeColor: Int,
        tail: GridPos,
        pos: GridPos,
    ): BoardState {
        if (!canAcceptFinalTarget(state, activeColor, pos)) return state

        if (tail.row == pos.row || tail.col == pos.col) {
            val mid = GridPos((tail.row + pos.row) / 2, (tail.col + pos.col) / 2)
            return applyStepSequence(state, activeColor, listOf(mid, pos))
        }

        // Diagonal jump: |dr| == 1 && |dc| == 1
        val e1 = GridPos(tail.row, pos.col)
        val e2 = GridPos(pos.row, tail.col)
        val s1 = scoreElbow(state, activeColor, e1)
        val s2 = scoreElbow(state, activeColor, e2)
        val orderedElbows = if (s1 >= s2) listOf(e1 to s1, e2 to s2) else listOf(e2 to s2, e1 to s1)

        for ((elbow, score) in orderedElbows) {
            if (score < 0) continue
            val candidate = applyStepSequence(state, activeColor, listOf(elbow, pos))
            if (candidate.paths[activeColor]?.lastOrNull() == pos) {
                return candidate
            }
        }
        return state
    }

    private fun dragFastJump(
        state: BoardState,
        activeColor: Int,
        tail: GridPos,
        pos: GridPos,
    ): BoardState {
        if (tail.row == pos.row || tail.col == pos.col) {
            val steps = buildStraightSteps(tail, pos)
            return applyStepSequence(state, activeColor, steps, allowPartial = true)
        }

        val corner1 = GridPos(tail.row, pos.col)
        val corner2 = GridPos(pos.row, tail.col)
        val seq1 = buildStraightSteps(tail, corner1) + buildStraightSteps(corner1, pos)
        val seq2 = buildStraightSteps(tail, corner2) + buildStraightSteps(corner2, pos)

        val score1 = scorePathSequence(state, activeColor, seq1)
        val score2 = scorePathSequence(state, activeColor, seq2)
        val ordered = if (score1 >= score2) listOf(seq1 to score1, seq2 to score2) else listOf(seq2 to score2, seq1 to score1)

        for ((seq, score) in ordered) {
            if (score < 0) continue
            val candidate = applyStepSequence(state, activeColor, seq)
            if (candidate.paths[activeColor]?.lastOrNull() == pos) {
                return candidate
            }
        }
        return state
    }

    private fun buildStraightSteps(from: GridPos, to: GridPos): List<GridPos> {
        val steps = ArrayList<GridPos>(from.manhattanDistanceTo(to))
        val dr = (to.row - from.row).coerceIn(-1, 1)
        val dc = (to.col - from.col).coerceIn(-1, 1)
        var r = from.row
        var c = from.col
        while (r != to.row || c != to.col) {
            r += dr
            c += dc
            steps.add(GridPos(r, c))
        }
        return steps
    }

    private fun scorePathSequence(
        state: BoardState,
        activeColor: Int,
        steps: List<GridPos>,
    ): Int {
        if (steps.isEmpty()) return -1
        var total = 0
        for (i in steps.indices) {
            val step = steps[i]
            val isLast = i == steps.lastIndex
            val s = if (isLast) {
                if (!canAcceptFinalTarget(state, activeColor, step)) -1 else 1
            } else {
                scoreElbow(state, activeColor, step)
            }
            if (s < 0) return -1
            total += s
        }
        return total
    }

    private fun canAcceptFinalTarget(state: BoardState, activeColor: Int, pos: GridPos): Boolean {
        if (!state.level.inBounds(pos)) return false
        val epColor = state.level.endpointColorAt(pos)
        return epColor == null || epColor == activeColor
    }

    private fun scoreElbow(state: BoardState, activeColor: Int, elbow: GridPos): Int {
        if (!state.level.inBounds(elbow)) return -1
        val epColor = state.level.endpointColorAt(elbow)
        if (epColor != null) {
            // Cannot pass through another color's endpoint, and cannot pass through active color's
            // target endpoint because reaching it completes the pair.
            if (epColor != activeColor) return -1
            val currentPath = state.paths[activeColor]
            if (currentPath != null && elbow != currentPath.firstOrNull()) return -1
        }

        val activePath = state.paths[activeColor]
        if (activePath != null && elbow in activePath) {
            return 2
        }

        val occupiedByOther = state.paths.any { (colorId, path) ->
            colorId != activeColor && elbow in path
        }
        return if (!occupiedByOther) 3 else 1
    }

    private fun applyStepSequence(
        state: BoardState,
        activeColor: Int,
        steps: List<GridPos>,
        allowPartial: Boolean = false,
    ): BoardState {
        var cur = state
        val accumulatedCuts = mutableSetOf<GridPos>()
        var bestEvent = DragFeedbackEvent.NONE
        var connectedColor: Int? = null

        for (step in steps) {
            val prevTail = cur.paths[activeColor]?.lastOrNull()
            val next = stepSingleCell(cur, step)
            val newTail = next.paths[activeColor]?.lastOrNull()
            if (newTail == prevTail) {
                return if (allowPartial) {
                    finalizeMultiStep(cur, accumulatedCuts, bestEvent, connectedColor)
                } else {
                    state
                }
            }
            cur = next
            accumulatedCuts.addAll(next.lastCutCells)
            if (next.lastConnectedColorId != null) {
                connectedColor = next.lastConnectedColorId
            }
            bestEvent = higherPriorityEvent(bestEvent, next.lastEvent)
        }

        return finalizeMultiStep(cur, accumulatedCuts, bestEvent, connectedColor)
    }

    private fun finalizeMultiStep(
        state: BoardState,
        accumulatedCuts: Set<GridPos>,
        bestEvent: DragFeedbackEvent,
        connectedColor: Int?,
    ): BoardState {
        if (bestEvent == DragFeedbackEvent.NONE) return state
        return state.copy(
            lastCutCells = accumulatedCuts,
            lastConnectedColorId = connectedColor,
            lastEvent = bestEvent,
        )
    }

    private fun stepSingleCell(state: BoardState, pos: GridPos): BoardState {
        val activeColor = state.activeColorId ?: return state
        val currentPath = state.paths[activeColor] ?: return state
        val tail = currentPath.lastOrNull() ?: return state
        if (!tail.isAdjacentTo(pos) || !state.level.inBounds(pos)) return state

        // If already connected, only allow backtracking onto the second-to-last cell
        if (state.isPairConnected(activeColor)) {
            if (currentPath.size >= 2 && pos == currentPath[currentPath.size - 2]) {
                val truncated = currentPath.subList(0, currentPath.size - 1)
                val newPaths = state.paths.toMutableMap().apply { put(activeColor, truncated) }
                val newMoveCount = if (state.lastMovedColorId != activeColor) state.moveCount + 1 else state.moveCount
                return state.copy(
                    paths = newPaths,
                    moveCount = newMoveCount,
                    lastMovedColorId = activeColor,
                    lastCutCells = emptySet(),
                    lastConnectedColorId = null,
                    lastEvent = DragFeedbackEvent.BACKTRACK,
                )
            }
            return state
        }

        // Never step onto an endpoint belonging to a different color
        val endpointColor = state.level.endpointColorAt(pos)
        if (endpointColor != null && endpointColor != activeColor) {
            return state
        }

        // Backtrack onto an earlier cell of the active path
        val existingIdx = currentPath.indexOf(pos)
        if (existingIdx >= 0) {
            val truncated = currentPath.subList(0, existingIdx + 1)
            val newPaths = state.paths.toMutableMap().apply { put(activeColor, truncated) }
            val newMoveCount = if (state.lastMovedColorId != activeColor) state.moveCount + 1 else state.moveCount
            return state.copy(
                paths = newPaths,
                moveCount = newMoveCount,
                lastMovedColorId = activeColor,
                lastCutCells = emptySet(),
                lastConnectedColorId = null,
                lastEvent = DragFeedbackEvent.BACKTRACK,
            )
        }

        // Extend active path, cutting through any other color's path occupying `pos`
        val newPaths = state.paths.toMutableMap()
        var cutCells: Set<GridPos> = emptySet()
        val occupant = state.paths.entries.firstOrNull { (colorId, path) ->
            colorId != activeColor && pos in path
        }
        if (occupant != null) {
            val (otherColor, otherPath) = occupant
            val cutIdx = otherPath.indexOf(pos)
            val kept = otherPath.subList(0, cutIdx)
            if (kept.size < 2) {
                cutCells = otherPath.toSet()
                newPaths.remove(otherColor)
            } else {
                cutCells = otherPath.subList(cutIdx, otherPath.size).toSet()
                newPaths[otherColor] = kept
            }
        }

        val extended = currentPath + pos
        newPaths[activeColor] = extended
        val newMoveCount = if (state.lastMovedColorId != activeColor) state.moveCount + 1 else state.moveCount

        val nextState = state.copy(
            paths = newPaths,
            moveCount = newMoveCount,
            lastMovedColorId = activeColor,
            lastCutCells = cutCells,
        )
        val nowConnected = nextState.isPairConnected(activeColor)
        val event = when {
            nextState.isPerfect -> DragFeedbackEvent.PERFECT_SOLVED
            nextState.isSolved -> DragFeedbackEvent.SOLVED
            nowConnected -> DragFeedbackEvent.CONNECT
            cutCells.isNotEmpty() -> DragFeedbackEvent.CUT
            else -> DragFeedbackEvent.STEP
        }
        return nextState.copy(
            lastConnectedColorId = if (nowConnected) activeColor else null,
            lastEvent = event,
        )
    }

    private fun higherPriorityEvent(a: DragFeedbackEvent, b: DragFeedbackEvent): DragFeedbackEvent {
        return if (eventPriority(b) >= eventPriority(a)) b else a
    }

    private fun eventPriority(event: DragFeedbackEvent): Int = when (event) {
        DragFeedbackEvent.NONE -> 0
        DragFeedbackEvent.STEP -> 1
        DragFeedbackEvent.BACKTRACK -> 2
        DragFeedbackEvent.CLEAR -> 3
        DragFeedbackEvent.CUT -> 4
        DragFeedbackEvent.CONNECT -> 5
        DragFeedbackEvent.HINT -> 6
        DragFeedbackEvent.UNDO -> 7
        DragFeedbackEvent.RESET -> 8
        DragFeedbackEvent.SOLVED -> 9
        DragFeedbackEvent.PERFECT_SOLVED -> 10
    }

    private fun BoardState.toSnapshot(): MoveSnapshot = MoveSnapshot(
        paths = paths,
        moveCount = moveCount,
        lastMovedColorId = lastMovedColorId,
        hintsUsed = hintsUsed,
    )
}
