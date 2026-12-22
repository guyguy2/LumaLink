package com.happypuppy.lumalink

import com.happypuppy.lumalink.domain.engine.PuzzleEngine
import com.happypuppy.lumalink.domain.model.DragFeedbackEvent
import com.happypuppy.lumalink.domain.model.EndpointPair
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.domain.model.PuzzleLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PuzzleEngineTest {

    /**
     * 4x4 unique board with 3 colors:
     *   0 0 0 0
     *   1 1 1 0
     *   1 2 1 0
     *   2 2 1 2  -> wait, construct exact non-adjacent 4x4:
     *
     *   0(S) 0    0    0(E)
     *   1(S) 1    2(S) 2
     *   2    1    1    2
     *   2(E) 1(E) 2... let's use clean 4x4:
     *
     *   A a a A
     *   B b b b
     *   c c c B
     *   C c c C  -> avoid 2x2:
     *
     *   A a a A   color 0: (0,0)->(0,1)->(0,2)->(0,3)
     *   B b c C   color 1: (1,0)->(1,1)->(2,1)->(2,0)->(3,0)->(3,1)
     *   b b c c   color 2: (1,3)->(1,2)->(2,2)->(2,3)->(3,3)->(3,2)
     *   b B C c
     */
    private fun sampleLevel(): PuzzleLevel {
        val sol0 = listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(0, 3))
        val sol1 = listOf(
            GridPos(1, 0),
            GridPos(1, 1),
            GridPos(2, 1),
            GridPos(2, 0),
            GridPos(3, 0),
            GridPos(3, 1),
        )
        val sol2 = listOf(
            GridPos(1, 3),
            GridPos(1, 2),
            GridPos(2, 2),
            GridPos(2, 3),
            GridPos(3, 3),
            GridPos(3, 2),
        )
        return PuzzleLevel(
            id = "test_4x4",
            packId = "test",
            index = 0,
            size = 4,
            pairs = listOf(
                EndpointPair(0, sol0.first(), sol0.last()),
                EndpointPair(1, sol1.first(), sol1.last()),
                EndpointPair(2, sol2.first(), sol2.last()),
            ),
            solution = mapOf(0 to sol0, 1 to sol1, 2 to sol2),
            difficultyScore = 10,
        )
    }

    private fun dragPath(
        startState: com.happypuppy.lumalink.domain.model.BoardState,
        path: List<GridPos>,
    ): com.happypuppy.lumalink.domain.model.BoardState {
        var s = PuzzleEngine.startDrag(startState, path.first())
        for (i in 1 until path.size) {
            s = PuzzleEngine.dragTo(s, path[i])
        }
        return PuzzleEngine.endDrag(s)
    }

    @Test
    fun dragToConnectAndPerfectSolve() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)
        assertEquals(0, state.moveCount)
        assertEquals(0, state.fillPercentage)
        assertFalse(state.isSolved)

        state = dragPath(state, level.solution[0]!!)
        assertTrue(state.isPairConnected(0))
        assertEquals(1, state.connectedCount)
        assertEquals(1, state.moveCount)
        assertEquals(DragFeedbackEvent.CONNECT, state.lastEvent)

        state = dragPath(state, level.solution[1]!!)
        assertTrue(state.isPairConnected(1))
        assertEquals(2, state.connectedCount)
        assertEquals(2, state.moveCount)

        // Before final cell, fill percentage is < 100
        var s2 = PuzzleEngine.startDrag(state, level.solution[2]!!.first())
        for (i in 1 until level.solution[2]!!.lastIndex) {
            s2 = PuzzleEngine.dragTo(s2, level.solution[2]!![i])
        }
        assertEquals(15, s2.filledCellCount)
        assertTrue(s2.fillPercentage in 90..99)
        assertFalse(s2.isSolved)

        // Step onto final endpoint
        s2 = PuzzleEngine.dragTo(s2, level.solution[2]!!.last())
        assertTrue(s2.isSolved)
        assertTrue(s2.isPerfect)
        assertEquals(100, s2.fillPercentage)
        assertEquals(3, s2.moveCount)
        assertEquals(DragFeedbackEvent.PERFECT_SOLVED, s2.lastEvent)

        s2 = PuzzleEngine.endDrag(s2)
        assertTrue(s2.isPerfect)
        assertEquals(DragFeedbackEvent.PERFECT_SOLVED, s2.lastEvent)
    }

    @Test
    fun nonPerfectSolveWhenSwitchingColorsExtraTime() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)

        // Draw color 0 partway (move 1)
        state = dragPath(state, listOf(GridPos(0, 0), GridPos(0, 1)))
        assertEquals(1, state.moveCount)

        // Draw color 1 completely (move 2)
        state = dragPath(state, level.solution[1]!!)
        assertEquals(2, state.moveCount)

        // Resume color 0 from tail and finish (move 3)
        state = dragPath(state, listOf(GridPos(0, 1), GridPos(0, 2), GridPos(0, 3)))
        assertEquals(3, state.moveCount)

        // Draw color 2 completely (move 4)
        state = dragPath(state, level.solution[2]!!)
        assertEquals(4, state.moveCount)
        assertTrue(state.isSolved)
        assertFalse(state.isPerfect)
        assertEquals(DragFeedbackEvent.SOLVED, state.lastEvent)
    }

    @Test
    fun backtrackIncludingFromCompletedEndpoint() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)

        state = PuzzleEngine.startDrag(state, GridPos(0, 0))
        state = PuzzleEngine.dragTo(state, GridPos(0, 1))
        state = PuzzleEngine.dragTo(state, GridPos(0, 2))
        state = PuzzleEngine.dragTo(state, GridPos(0, 3))
        assertTrue(state.isPairConnected(0))
        assertEquals(DragFeedbackEvent.CONNECT, state.lastEvent)

        // Trying to extend past completed endpoint to (1,3) (another endpoint) or any non-backtrack cell is ignored
        val unchanged = PuzzleEngine.dragTo(state, GridPos(1, 3))
        assertEquals(state.paths, unchanged.paths)

        // Backtrack onto (0,2) while still dragging
        state = PuzzleEngine.dragTo(state, GridPos(0, 2))
        assertFalse(state.isPairConnected(0))
        assertEquals(DragFeedbackEvent.BACKTRACK, state.lastEvent)
        assertEquals(listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2)), state.paths[0])

        // Backtrack further to (0,1)
        state = PuzzleEngine.dragTo(state, GridPos(0, 1))
        assertEquals(listOf(GridPos(0, 0), GridPos(0, 1)), state.paths[0])
    }

    @Test
    fun cutThroughAndUndoRestoresCutPipe() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)

        // Draw color 0 across row 0: (0,0)-(0,1)-(0,2)-(0,3)
        state = dragPath(state, level.solution[0]!!)
        assertTrue(state.isPairConnected(0))

        // Drag color 1 up through (0,1) to cut color 0!
        state = PuzzleEngine.startDrag(state, GridPos(1, 0))
        state = PuzzleEngine.dragTo(state, GridPos(1, 1))
        state = PuzzleEngine.dragTo(state, GridPos(0, 1))
        assertEquals(DragFeedbackEvent.CUT, state.lastEvent)
        assertTrue(GridPos(0, 1) in state.lastCutCells)
        // Cutting at index 1 leaves only [GridPos(0,0)] (size < 2), so color 0 is removed
        assertNull(state.paths[0])
        assertEquals(1, state.colorAtCell(GridPos(0, 1)))

        state = PuzzleEngine.endDrag(state)
        assertTrue(state.canUndo)

        // Undo restores color 0's complete pipe AND removes color 1's path!
        state = PuzzleEngine.undo(state)
        assertEquals(DragFeedbackEvent.UNDO, state.lastEvent)
        assertTrue(state.isPairConnected(0))
        assertEquals(level.solution[0], state.paths[0])
        assertNull(state.paths[1])
    }

    @Test
    fun cutThroughMidPathTruncatesKeepingPrefix() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)

        // Draw color 0: (0,0)->(0,1)->(0,2)->(0,3)
        state = dragPath(state, level.solution[0]!!)

        // Drag color 2 from (1,3) -> (1,2) -> (0,2), cutting color 0 at index 2 (keeps [(0,0), (0,1)])
        state = PuzzleEngine.startDrag(state, GridPos(1, 3))
        state = PuzzleEngine.dragTo(state, GridPos(1, 2))
        state = PuzzleEngine.dragTo(state, GridPos(0, 2))
        assertEquals(DragFeedbackEvent.CUT, state.lastEvent)
        assertEquals(listOf(GridPos(0, 0), GridPos(0, 1)), state.paths[0])
        assertEquals(setOf(GridPos(0, 2), GridPos(0, 3)), state.lastCutCells)

        state = PuzzleEngine.endDrag(state)
        state = PuzzleEngine.undo(state)
        assertEquals(level.solution[0], state.paths[0])
        assertNull(state.paths[2])
    }

    @Test
    fun diagonalElbowInterpolationPrefersEmptyOverOccupiedAndAvoidsEndpoints() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)

        // Start color 0 at (0,0) and jump diagonally to (1,1).
        // Elbow (1,0) is color 1's endpoint (blocked!), elbow (0,1) is empty -> MUST route via (0,1).
        state = PuzzleEngine.startDrag(state, GridPos(0, 0))
        state = PuzzleEngine.dragTo(state, GridPos(1, 1))
        assertEquals(listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 1)), state.paths[0])
        state = PuzzleEngine.endDrag(state)

        // Now reset and place color 0 on (0,0)->(0,1)->(0,2), then drag color 2 from (1,2) to (0,1)?
        // Better: place color 0 on (0,0)->(0,1)->(0,2)->(0,3), then drag color 1 from (1,0) -> (1,1) -> jump diagonally to (2,2).
        // Elbows for (1,1)->(2,2) are (1,2) and (2,1).
        // Draw color 2 from (1,3)->(1,2) so (1,2) is occupied, while (2,1) is empty -> MUST pick (2,1) without cutting color 2!
        state = PuzzleEngine.createInitialState(level)
        state = dragPath(state, listOf(GridPos(1, 3), GridPos(1, 2)))
        state = PuzzleEngine.startDrag(state, GridPos(1, 0))
        state = PuzzleEngine.dragTo(state, GridPos(1, 1))
        state = PuzzleEngine.dragTo(state, GridPos(2, 2))
        assertEquals(
            listOf(GridPos(1, 0), GridPos(1, 1), GridPos(2, 1), GridPos(2, 2)),
            state.paths[1],
        )
        assertEquals(listOf(GridPos(1, 3), GridPos(1, 2)), state.paths[2])
        assertTrue(state.lastCutCells.isEmpty())
    }

    @Test
    fun tapCellClearsPathAndUndoRestoresIt() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)
        state = dragPath(state, level.solution[0]!!)
        assertTrue(state.isPairConnected(0))

        state = PuzzleEngine.tapCell(state, GridPos(0, 0))
        assertEquals(DragFeedbackEvent.CLEAR, state.lastEvent)
        assertNull(state.paths[0])

        state = PuzzleEngine.undo(state)
        assertEquals(level.solution[0], state.paths[0])
    }

    @Test
    fun resetClearsStatsForPerfectRetryAndCanBeUndone() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)
        state = dragPath(state, level.solution[0]!!)
        state = PuzzleEngine.applyHint(state)
        assertEquals(2, state.moveCount)
        assertEquals(1, state.hintsUsed)

        state = PuzzleEngine.reset(state)
        assertEquals(DragFeedbackEvent.RESET, state.lastEvent)
        assertTrue(state.paths.isEmpty())
        assertEquals(0, state.moveCount)
        assertEquals(0, state.hintsUsed)
        assertTrue(state.canUndo)

        // Undo restores pre-reset state completely
        val restored = PuzzleEngine.undo(state)
        assertEquals(2, restored.paths.size)
        assertEquals(2, restored.moveCount)
        assertEquals(1, restored.hintsUsed)

        // Playing from reset earns a Perfect Star
        var retry = dragPath(state, level.solution[0]!!)
        retry = dragPath(retry, level.solution[1]!!)
        retry = dragPath(retry, level.solution[2]!!)
        assertTrue(retry.isPerfect)
    }

    @Test
    fun smartHintResolvesCollisionsSkipsReversedCorrectPathAndIsUndoable() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)

        // Draw color 0 in REVERSE order (still matches solution[0]!)
        state = dragPath(state, level.solution[0]!!.reversed())
        assertTrue(state.isPairConnected(0))

        // Draw color 2 across cells that belong to color 1's solution
        state = dragPath(state, listOf(GridPos(1, 3), GridPos(1, 2), GridPos(2, 2), GridPos(2, 1)))

        // Hint should skip color 0 (already matches reversed!) and solve color 1, cutting color 2 at (2,1)
        state = PuzzleEngine.applyHint(state)
        assertEquals(DragFeedbackEvent.HINT, state.lastEvent)
        assertEquals(1, state.hintsUsed)
        assertEquals(level.solution[1], state.paths[1])
        assertEquals(listOf(GridPos(1, 3), GridPos(1, 2), GridPos(2, 2)), state.paths[2])

        // Next hint solves color 2 -> board is solved (NOT perfect because hintsUsed == 2)
        state = PuzzleEngine.applyHint(state)
        assertTrue(state.isSolved)
        assertFalse(state.isPerfect)
        assertEquals(DragFeedbackEvent.SOLVED, state.lastEvent)
        assertEquals(2, state.hintsUsed)

        // Undo reverses last hint
        state = PuzzleEngine.undo(state)
        assertFalse(state.isSolved)
        assertEquals(1, state.hintsUsed)
    }

    @Test
    fun fillPercentageNeverFalselyReports100BeforeFull() {
        val level = sampleLevel()
        var state = PuzzleEngine.createInitialState(level)
        state = dragPath(state, level.solution[0]!!)
        state = dragPath(state, level.solution[1]!!)
        // 10 of 16 cells filled -> 62%
        assertEquals(10, state.filledCellCount)
        assertEquals(62, state.fillPercentage)

        // Fill 15 of 16 cells -> 93% (strictly < 100)
        state = dragPath(state, level.solution[2]!!.dropLast(1))
        assertEquals(15, state.filledCellCount)
        assertTrue(state.fillPercentage < 100)
    }
}
