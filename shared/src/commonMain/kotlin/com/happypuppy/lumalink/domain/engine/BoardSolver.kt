package com.happypuppy.lumalink.domain.engine

import com.happypuppy.lumalink.domain.model.EndpointPair
import com.happypuppy.lumalink.domain.model.FlowColor
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.domain.model.PuzzleLevel

data class SolveResult(
    val solutionCount: Int,
    val witness: Map<Int, List<GridPos>>? = null,
    val statesExplored: Int = 0,
)

/**
 * Exact Numberlink uniqueness solver using Broken-Profile (Plug) Dynamic Programming.
 *
 * Scans cells row-major while tracking frontier edge labels in a compact 64-bit Long
 * (5 bits per frontier slot, supporting grid sizes up to 11x11 and up to 12 colors).
 * Uncolored open path pairs are canonicalized left-to-right to keep the state space minimal.
 */
object BoardSolver {

    private const val MASK5 = 31L
    private const val FRESH_UNCOLORED = 31L
    private const val MAX_SUPPORTED_SIZE = 11

    fun solve(
        level: PuzzleLevel,
        maxSolutions: Int = 2,
        reconstructWitness: Boolean = true,
    ): SolveResult = solve(level.size, level.pairs, maxSolutions, reconstructWitness)

    fun countSolutions(level: PuzzleLevel, maxSolutions: Int = 2): Int =
        solve(level, maxSolutions = maxSolutions, reconstructWitness = false).solutionCount

    fun solve(
        size: Int,
        pairs: List<EndpointPair>,
        maxSolutions: Int = 2,
        reconstructWitness: Boolean = true,
    ): SolveResult {
        require(size in 2..MAX_SUPPORTED_SIZE) {
            "BoardSolver supports grid sizes 2..$MAX_SUPPORTED_SIZE, got $size"
        }
        require(maxSolutions >= 1) { "maxSolutions must be >= 1" }
        val k = pairs.size
        if (k == 0 || k > FlowColor.entries.size) {
            return SolveResult(solutionCount = 0)
        }

        val totalCells = size * size
        val epGrid = IntArray(totalCells)
        val orderedPairs = pairs.sortedBy { it.colorId }
        for ((idx, pair) in orderedPairs.withIndex()) {
            val s = pair.start
            val e = pair.end
            if (s.row !in 0 until size || s.col !in 0 until size ||
                e.row !in 0 until size || e.col !in 0 until size ||
                s == e
            ) {
                return SolveResult(solutionCount = 0)
            }
            val sFlat = s.toFlatIndex(size)
            val eFlat = e.toFlatIndex(size)
            if (epGrid[sFlat] != 0 || epGrid[eFlat] != 0) {
                return SolveResult(solutionCount = 0)
            }
            val label = idx + 1
            epGrid[sFlat] = label
            epGrid[eFlat] = label
        }

        val remEndpoints = IntArray(totalCells)
        var rem = k * 2
        for (i in 0 until totalCells) {
            if (epGrid[i] != 0) rem--
            remEndpoints[i] = rem
        }

        val nSlots = size + 1
        val mapBuf = IntArray(32)
        val genBuf = IntArray(32)
        var gen = 0

        fun canonicalize(state: Long): Long {
            gen++
            var nextId = k + 1
            var out = 0L
            for (i in 0 until nSlots) {
                val shift = i * 5
                var v = ((state ushr shift) and MASK5).toInt()
                if (v > k) {
                    if (genBuf[v] != gen) {
                        genBuf[v] = gen
                        mapBuf[v] = nextId++
                    }
                    v = mapBuf[v]
                }
                out = out or (v.toLong() shl shift)
            }
            return out
        }

        fun replaceAndCanonicalize(state: Long, oldV: Int, newV: Int): Long {
            gen++
            var nextId = k + 1
            var out = 0L
            for (i in 0 until nSlots) {
                val shift = i * 5
                var v = ((state ushr shift) and MASK5).toInt()
                if (v == oldV) v = newV
                if (v > k) {
                    if (genBuf[v] != gen) {
                        genBuf[v] = gen
                        mapBuf[v] = nextId++
                    }
                    v = mapBuf[v]
                }
                out = out or (v.toLong() shl shift)
            }
            return out
        }

        fun hasAnyColoredPlug(state: Long): Boolean {
            for (i in 0 until nSlots) {
                val v = ((state ushr (i * 5)) and MASK5).toInt()
                if (v in 1..k) return true
            }
            return false
        }

        var dp = HashMap<Long, Int>(64)
        dp[0L] = 1
        var statesExplored = 1

        val prevStateTables = if (reconstructWitness) Array(totalCells) { HashMap<Long, Long>() } else null
        val edgeMaskTables = if (reconstructWitness) Array(totalCells) { HashMap<Long, Byte>() } else null

        for (r in 0 until size) {
            val canDown = r < size - 1
            for (c in 0 until size) {
                val cellIdx = r * size + c
                val canRight = c < size - 1
                val isRowEnd = c == size - 1
                val epCol = epGrid[cellIdx]
                val remAfter = remEndpoints[cellIdx]
                val shiftC = c * 5
                val shiftC1 = (c + 1) * 5
                val clearMask = ((MASK5 shl shiftC) or (MASK5 shl shiftC1)).inv()

                val nextDp = HashMap<Long, Int>(dp.size * 2 + 16)
                val prevTable = prevStateTables?.get(cellIdx)
                val maskTable = edgeMaskTables?.get(cellIdx)

                fun emit(prevSt: Long, rawNext: Long, count: Int, edgeMask: Byte) {
                    if (remAfter == 0 && rawNext != 0L && !hasAnyColoredPlug(rawNext)) return
                    val finalNext = if (isRowEnd) rawNext shl 5 else rawNext
                    val existing = nextDp[finalNext]
                    if (existing == null) {
                        nextDp[finalNext] = if (count > maxSolutions) maxSolutions else count
                        if (prevTable != null && maskTable != null) {
                            prevTable[finalNext] = prevSt
                            maskTable[finalNext] = edgeMask
                        }
                    } else if (existing < maxSolutions) {
                        val sum = existing + count
                        nextDp[finalNext] = if (sum > maxSolutions) maxSolutions else sum
                    }
                }

                if (epCol != 0) {
                    // Endpoint cell: degree MUST be 1
                    val epLong = epCol.toLong()
                    for ((st, cnt) in dp) {
                        val left = ((st ushr shiftC) and MASK5).toInt()
                        val up = ((st ushr shiftC1) and MASK5).toInt()
                        if (left != 0 && up != 0) continue
                        val base = st and clearMask
                        if (left == 0 && up == 0) {
                            if (canDown) {
                                emit(st, base or (epLong shl shiftC), cnt, 1)
                            }
                            if (canRight) {
                                emit(st, base or (epLong shl shiftC1), cnt, 2)
                            }
                        } else {
                            val p = if (left != 0) left else up
                            if (p == epCol) {
                                emit(st, base, cnt, 0)
                            } else if (p > k) {
                                val nxt = replaceAndCanonicalize(base, p, epCol)
                                emit(st, nxt, cnt, 0)
                            }
                        }
                    }
                } else {
                    // Non-endpoint cell: degree MUST be 2
                    for ((st, cnt) in dp) {
                        val left = ((st ushr shiftC) and MASK5).toInt()
                        val up = ((st ushr shiftC1) and MASK5).toInt()
                        val base = st and clearMask
                        if (left == 0 && up == 0) {
                            if (canDown && canRight) {
                                val raw = base or (FRESH_UNCOLORED shl shiftC) or (FRESH_UNCOLORED shl shiftC1)
                                val nxt = canonicalize(raw)
                                emit(st, nxt, cnt, 3)
                            }
                        } else if (left == 0 || up == 0) {
                            val p = (if (left != 0) left else up).toLong()
                            if (canDown) {
                                emit(st, base or (p shl shiftC), cnt, 1)
                            }
                            if (canRight) {
                                emit(st, base or (p shl shiftC1), cnt, 2)
                            }
                        } else {
                            if (left == up) {
                                if (left <= k) {
                                    emit(st, base, cnt, 0)
                                }
                                // left == up > k would form an isolated cycle -> forbidden
                            } else if (left <= k && up <= k) {
                                // Two different colors meeting -> forbidden
                            } else if (left <= k) {
                                val nxt = replaceAndCanonicalize(base, up, left)
                                emit(st, nxt, cnt, 0)
                            } else if (up <= k) {
                                val nxt = replaceAndCanonicalize(base, left, up)
                                emit(st, nxt, cnt, 0)
                            } else {
                                val nxt = replaceAndCanonicalize(base, up, left)
                                emit(st, nxt, cnt, 0)
                            }
                        }
                    }
                }

                dp = nextDp
                statesExplored += dp.size
                if (dp.isEmpty()) {
                    return SolveResult(solutionCount = 0, witness = null, statesExplored = statesExplored)
                }
            }
        }

        val solCount = dp[0L] ?: 0
        val witness = if (reconstructWitness && solCount == 1 && prevStateTables != null && edgeMaskTables != null) {
            val edgeMasks = ByteArray(totalCells)
            var st = 0L
            for (cellIdx in totalCells - 1 downTo 0) {
                edgeMasks[cellIdx] = edgeMaskTables[cellIdx][st] ?: 0
                st = prevStateTables[cellIdx][st] ?: 0L
            }
            reconstructPaths(size, orderedPairs, edgeMasks)
        } else {
            null
        }

        return SolveResult(
            solutionCount = solCount,
            witness = witness,
            statesExplored = statesExplored,
        )
    }

    fun hasTwoByTwoSameColorBlock(size: Int, solution: Map<Int, List<GridPos>>): Boolean {
        if (size < 2) return false
        val grid = IntArray(size * size) { -1 }
        for ((colorId, path) in solution) {
            for (pos in path) {
                if (pos.row in 0 until size && pos.col in 0 until size) {
                    grid[pos.toFlatIndex(size)] = colorId
                }
            }
        }
        for (r in 0 until size - 1) {
            val row0 = r * size
            val row1 = row0 + size
            for (c in 0 until size - 1) {
                val color = grid[row0 + c]
                if (color >= 0 &&
                    grid[row0 + c + 1] == color &&
                    grid[row1 + c] == color &&
                    grid[row1 + c + 1] == color
                ) {
                    return true
                }
            }
        }
        return false
    }

    fun hasAdjacentSameColorEndpoints(level: PuzzleLevel): Boolean {
        return level.pairs.any { pair -> pair.start.manhattanDistanceTo(pair.end) < 2 }
    }

    fun verifyLevelIntegrity(level: PuzzleLevel): List<String> {
        val errors = mutableListOf<String>()

        if (level.size !in 2..MAX_SUPPORTED_SIZE) {
            errors.add("${level.id}: unsupported grid size ${level.size}")
            return errors
        }
        if (level.pairs.isEmpty()) {
            errors.add("${level.id}: no endpoint pairs")
            return errors
        }
        if (level.pairs.size > FlowColor.entries.size) {
            errors.add("${level.id}: pair count ${level.pairs.size} exceeds ${FlowColor.entries.size} colors")
        }

        val seenEndpoints = HashSet<GridPos>(level.pairs.size * 2)
        val seenColors = HashSet<Int>(level.pairs.size)
        for (pair in level.pairs) {
            if (!seenColors.add(pair.colorId)) {
                errors.add("${level.id}: duplicate colorId ${pair.colorId}")
            }
            if (!level.inBounds(pair.start) || !level.inBounds(pair.end)) {
                errors.add("${level.id}: out-of-bounds endpoint for color ${pair.colorId}")
            }
            if (!seenEndpoints.add(pair.start)) {
                errors.add("${level.id}: overlapping endpoint at ${pair.start}")
            }
            if (!seenEndpoints.add(pair.end)) {
                errors.add("${level.id}: overlapping endpoint at ${pair.end}")
            }
        }

        if (hasAdjacentSameColorEndpoints(level)) {
            errors.add("${level.id}: contains adjacent same-color endpoints")
        }

        // Validate embedded solution
        val visited = HashSet<GridPos>(level.totalCells)
        for (pair in level.pairs) {
            val path = level.solution[pair.colorId]
            if (path == null) {
                errors.add("${level.id}: missing solution path for color ${pair.colorId}")
                continue
            }
            if (path.size < 3) {
                errors.add("${level.id}: solution path for color ${pair.colorId} has length ${path.size} (< 3)")
            }
            val matchesEndpoints = (path.first() == pair.start && path.last() == pair.end) ||
                (path.first() == pair.end && path.last() == pair.start)
            if (!matchesEndpoints) {
                errors.add("${level.id}: solution path for color ${pair.colorId} does not connect its endpoints")
            }
            for (i in path.indices) {
                val cell = path[i]
                if (!level.inBounds(cell)) {
                    errors.add("${level.id}: solution cell $cell out of bounds")
                }
                if (!visited.add(cell)) {
                    errors.add("${level.id}: duplicate/overlapping solution cell $cell")
                }
                if (i > 0 && !path[i - 1].isAdjacentTo(cell)) {
                    errors.add("${level.id}: non-adjacent step ${path[i - 1]} -> $cell in color ${pair.colorId}")
                }
            }
        }

        if (visited.size != level.totalCells) {
            errors.add("${level.id}: solution covers ${visited.size}/${level.totalCells} cells")
        }

        if (hasTwoByTwoSameColorBlock(level.size, level.solution)) {
            errors.add("${level.id}: solution contains a 2x2 same-color block")
        }

        if (errors.isEmpty()) {
            val solCount = countSolutions(level, maxSolutions = 2)
            if (solCount != 1) {
                errors.add("${level.id}: expected 1 unique solution, found $solCount")
            }
        }

        return errors
    }

    private fun reconstructPaths(
        size: Int,
        pairs: List<EndpointPair>,
        edgeMasks: ByteArray,
    ): Map<Int, List<GridPos>> {
        val totalCells = size * size
        val adj = Array(totalCells) { IntArray(2) { -1 } }
        val deg = IntArray(totalCells)

        fun addEdge(a: Int, b: Int) {
            adj[a][deg[a]++] = b
            adj[b][deg[b]++] = a
        }

        for (r in 0 until size) {
            for (c in 0 until size) {
                val idx = r * size + c
                val m = edgeMasks[idx].toInt()
                if ((m and 1) != 0) addEdge(idx, (r + 1) * size + c)
                if ((m and 2) != 0) addEdge(idx, r * size + (c + 1))
            }
        }

        val result = LinkedHashMap<Int, List<GridPos>>(pairs.size)
        for (pair in pairs) {
            val startIdx = pair.start.toFlatIndex(size)
            val endIdx = pair.end.toFlatIndex(size)
            val path = ArrayList<GridPos>()
            var prev = -1
            var cur = startIdx
            while (true) {
                path.add(GridPos.fromFlatIndex(cur, size))
                if (cur == endIdx) break
                var next = -1
                for (i in 0 until deg[cur]) {
                    val nb = adj[cur][i]
                    if (nb != prev) {
                        next = nb
                        break
                    }
                }
                if (next < 0) break
                prev = cur
                cur = next
            }
            result[pair.colorId] = path
        }
        return result
    }
}
