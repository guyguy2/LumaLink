package com.happypuppy.lumalink

import com.happypuppy.lumalink.domain.engine.BoardSolver
import com.happypuppy.lumalink.domain.model.EndpointPair
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.domain.model.PuzzleLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardSolverTest {

    @Test
    fun detectsZeroSolutionCrossingBoard() {
        // 4x4 with diagonally crossing endpoints (topologically impossible in planar grid)
        val pairs = listOf(
            EndpointPair(0, GridPos(0, 0), GridPos(3, 3)),
            EndpointPair(1, GridPos(0, 3), GridPos(3, 0)),
        )
        val res = BoardSolver.solve(size = 4, pairs = pairs, maxSolutions = 2)
        assertEquals(0, res.solutionCount)
        assertNull(res.witness)
    }

    @Test
    fun detectsUniqueSolutionAndReconstructsWitness() {
        // Unique 4x4 puzzle:
        //   0 0 0 0
        //   1 1 2 2
        //   1 1 2 2  -> wait, use verified unique 4x4:
        //   A a a A   (0,0)->(0,1)->(0,2)->(0,3)
        //   B c c C   (1,0)->(2,0)->(3,0)->(3,1)->(2,1)  no, let's check a concrete unique 4x4:
        //   A a a A
        //   B b c C
        //   C b c B -> let's use exact 5x5 from verified unique puzzle!
        //   0 1 2 2 3
        //   0 1 2 3 3
        //   0 1 2 3 4
        //   0 1 2 3 4
        //   1 1 2 3 4
        val sol0 = listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(3, 0))
        val sol1 = listOf(GridPos(0, 1), GridPos(1, 1), GridPos(2, 1), GridPos(3, 1), GridPos(4, 1), GridPos(4, 0))
        val sol2 = listOf(GridPos(0, 3), GridPos(0, 2), GridPos(1, 2), GridPos(2, 2), GridPos(3, 2), GridPos(4, 2))
        val sol3 = listOf(GridPos(0, 4), GridPos(1, 4), GridPos(1, 3), GridPos(2, 3), GridPos(3, 3), GridPos(4, 3))
        val sol4 = listOf(GridPos(2, 4), GridPos(3, 4), GridPos(4, 4))

        val level = PuzzleLevel(
            id = "unique_5x5",
            packId = "test",
            index = 0,
            size = 5,
            pairs = listOf(
                EndpointPair(0, sol0.first(), sol0.last()),
                EndpointPair(1, sol1.first(), sol1.last()),
                EndpointPair(2, sol2.first(), sol2.last()),
                EndpointPair(3, sol3.first(), sol3.last()),
                EndpointPair(4, sol4.first(), sol4.last()),
            ),
            solution = mapOf(0 to sol0, 1 to sol1, 2 to sol2, 3 to sol3, 4 to sol4),
            difficultyScore = 20,
        )

        val result = BoardSolver.solve(level, maxSolutions = 2, reconstructWitness = true)
        assertEquals(1, result.solutionCount)
        assertNotNull(result.witness)
        for (pair in level.pairs) {
            val expected = level.solution[pair.colorId]!!
            val actual = result.witness!![pair.colorId]!!
            assertTrue(actual == expected || actual == expected.reversed())
        }
        assertTrue(BoardSolver.verifyLevelIntegrity(level).isEmpty())
    }

    @Test
    fun detectsMultipleSolutionsBoard() {
        // 4x4 with 2 horizontal corner pairs: (0,0)-(0,3) and (3,0)-(3,3) has multiple full-board solutions
        val pairs = listOf(
            EndpointPair(0, GridPos(0, 0), GridPos(0, 3)),
            EndpointPair(1, GridPos(3, 0), GridPos(3, 3)),
        )
        val res = BoardSolver.solve(size = 4, pairs = pairs, maxSolutions = 2)
        assertEquals(2, res.solutionCount)
        assertNull(res.witness)
    }

    @Test
    fun detectsTwoByTwoSameColorBlock() {
        val withBlock = mapOf(
            0 to listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 1), GridPos(1, 0)),
        )
        assertTrue(BoardSolver.hasTwoByTwoSameColorBlock(3, withBlock))

        val withoutBlock = mapOf(
            0 to listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2)),
            1 to listOf(GridPos(1, 0), GridPos(1, 1), GridPos(1, 2)),
            2 to listOf(GridPos(2, 0), GridPos(2, 1), GridPos(2, 2)),
        )
        assertFalse(BoardSolver.hasTwoByTwoSameColorBlock(3, withoutBlock))
    }

    @Test
    fun detectsAdjacentSameColorEndpoints() {
        val adjacentLevel = PuzzleLevel(
            id = "adj",
            packId = "test",
            index = 0,
            size = 3,
            pairs = listOf(
                EndpointPair(0, GridPos(0, 0), GridPos(0, 1)),
            ),
            solution = emptyMap(),
            difficultyScore = 1,
        )
        assertTrue(BoardSolver.hasAdjacentSameColorEndpoints(adjacentLevel))

        val spacedLevel = adjacentLevel.copy(
            pairs = listOf(EndpointPair(0, GridPos(0, 0), GridPos(0, 2))),
        )
        assertFalse(BoardSolver.hasAdjacentSameColorEndpoints(spacedLevel))
    }
}
