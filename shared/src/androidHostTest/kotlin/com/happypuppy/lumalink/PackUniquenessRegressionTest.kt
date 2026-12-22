package com.happypuppy.lumalink

import com.happypuppy.lumalink.domain.engine.BoardSolver
import com.happypuppy.lumalink.domain.engine.PuzzleCodec
import com.happypuppy.lumalink.domain.model.PuzzleLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PackUniquenessRegressionTest {

    private fun locateResourceFile(fileName: String): File {
        val candidates = listOf(
            File("src/commonMain/composeResources/files/$fileName"),
            File("shared/src/commonMain/composeResources/files/$fileName"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Could not locate $fileName from cwd=${File(".").absolutePath}")
    }

    private fun canonicalSignature(level: PuzzleLevel): String {
        val pairs = level.pairs
            .map { pair ->
                val a = pair.start.toFlatIndex(level.size)
                val b = pair.end.toFlatIndex(level.size)
                if (a <= b) "$a-$b" else "$b-$a"
            }
            .sorted()
            .joinToString(",")
        return "${level.size}:$pairs"
    }

    @Test
    fun all665PackAndDailyLevelsAreStrictlyUniqueAndValid() {
        val packsJson = locateResourceFile("packs.json").readText(Charsets.UTF_8)
        val dailyJson = locateResourceFile("daily_pool.json").readText(Charsets.UTF_8)

        val catalog = PuzzleCodec.decodePacks(packsJson)
        val dailyLevels = PuzzleCodec.decodeDailyPool(dailyJson)

        assertEquals("Expected 6 packs (5x5..10x10)", 6, catalog.packs.size)
        assertEquals("Expected 365 daily levels", 365, dailyLevels.size)

        val expectedSizes = listOf(5, 6, 7, 8, 9, 10)
        assertEquals(expectedSizes, catalog.packs.map { it.gridSize })

        val allLevels = mutableListOf<PuzzleLevel>()
        for (pack in catalog.packs) {
            val levels = catalog.levelsByPack[pack.id]
            assertNotNull("Missing levels for ${pack.id}", levels)
            assertEquals("Expected 50 levels in ${pack.id}", 50, levels!!.size)
            assertEquals(50, pack.levelCount)

            // Verify levels are sorted by non-decreasing difficulty within each pack
            for (i in 1 until levels.size) {
                assertTrue(
                    "Pack ${pack.id} not sorted at index $i: ${levels[i - 1].difficultyScore} > ${levels[i].difficultyScore}",
                    levels[i - 1].difficultyScore <= levels[i].difficultyScore,
                )
            }
            allLevels.addAll(levels)
        }

        // Verify daily pool size distribution: 6x6 (75), 7x7 (110), 8x8 (110), 9x9 (70)
        val dailyBySize = dailyLevels.groupingBy { it.size }.eachCount()
        assertEquals(75, dailyBySize[6])
        assertEquals(110, dailyBySize[7])
        assertEquals(110, dailyBySize[8])
        assertEquals(70, dailyBySize[9])
        allLevels.addAll(dailyLevels)

        assertEquals(665, allLevels.size)

        val seenIds = HashSet<String>(allLevels.size)
        val seenSignatures = HashSet<String>(allLevels.size)
        val allErrors = mutableListOf<String>()

        for (level in allLevels) {
            if (!seenIds.add(level.id)) {
                allErrors.add("Duplicate level id: ${level.id}")
            }
            val sig = canonicalSignature(level)
            if (!seenSignatures.add(sig)) {
                allErrors.add("Duplicate puzzle layout for ${level.id}: $sig")
            }
            allErrors.addAll(BoardSolver.verifyLevelIntegrity(level))
        }

        assertTrue(
            "Found ${allErrors.size} integrity error(s):\n${allErrors.take(20).joinToString("\n")}",
            allErrors.isEmpty(),
        )

        // Spot-check witness reconstruction across every grid size (5x5..10x10)
        for (pack in catalog.packs) {
            val firstLevel = catalog.levelsByPack[pack.id]!!.first()
            val solved = BoardSolver.solve(firstLevel, maxSolutions = 2, reconstructWitness = true)
            assertEquals(1, solved.solutionCount)
            assertNotNull("Expected reconstructed witness for ${firstLevel.id}", solved.witness)
            for (pair in firstLevel.pairs) {
                val expected = firstLevel.solution[pair.colorId]!!
                val actual = solved.witness!![pair.colorId]!!
                assertTrue(
                    "Witness mismatch for ${firstLevel.id} color ${pair.colorId}",
                    actual == expected || actual == expected.reversed(),
                )
            }
        }
    }
}
