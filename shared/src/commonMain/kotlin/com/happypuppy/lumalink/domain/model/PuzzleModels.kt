package com.happypuppy.lumalink.domain.model

data class EndpointPair(
    val colorId: Int,
    val start: GridPos,
    val end: GridPos,
) {
    fun contains(pos: GridPos): Boolean = pos == start || pos == end

    fun otherEndpoint(pos: GridPos): GridPos? = when (pos) {
        start -> end
        end -> start
        else -> null
    }
}

data class PuzzleLevel(
    val id: String,
    val packId: String,
    val index: Int,
    val size: Int,
    val pairs: List<EndpointPair>,
    val solution: Map<Int, List<GridPos>>,
    val difficultyScore: Int,
) {
    private val endpointByPos: Map<GridPos, Int> = buildMap(pairs.size * 2) {
        for (pair in pairs) {
            put(pair.start, pair.colorId)
            put(pair.end, pair.colorId)
        }
    }

    private val pairByColor: Map<Int, EndpointPair> = pairs.associateBy { it.colorId }

    val pairCount: Int get() = pairs.size

    val totalCells: Int get() = size * size

    fun inBounds(pos: GridPos): Boolean = pos.row in 0 until size && pos.col in 0 until size

    fun endpointColorAt(pos: GridPos): Int? = endpointByPos[pos]

    fun pairForColor(colorId: Int): EndpointPair? = pairByColor[colorId]
}

data class PackInfo(
    val id: String,
    val nameKey: String,
    val gridSize: Int,
    val levelCount: Int,
)

data class PackCatalog(
    val packs: List<PackInfo>,
    val levelsByPack: Map<String, List<PuzzleLevel>>,
)

data class MoveSnapshot(
    val paths: Map<Int, List<GridPos>>,
    val moveCount: Int,
    val lastMovedColorId: Int?,
    val hintsUsed: Int,
)

enum class DragFeedbackEvent {
    NONE,
    STEP,
    BACKTRACK,
    CONNECT,
    CUT,
    CLEAR,
    HINT,
    UNDO,
    RESET,
    SOLVED,
    PERFECT_SOLVED,
}

data class BoardState(
    val level: PuzzleLevel,
    val paths: Map<Int, List<GridPos>> = emptyMap(),
    val activeColorId: Int? = null,
    val moveCount: Int = 0,
    val lastMovedColorId: Int? = null,
    val hintsUsed: Int = 0,
    val undoStack: List<MoveSnapshot> = emptyList(),
    val lastCutCells: Set<GridPos> = emptySet(),
    val lastConnectedColorId: Int? = null,
    val lastEvent: DragFeedbackEvent = DragFeedbackEvent.NONE,
) {
    fun isPairConnected(colorId: Int): Boolean {
        val pair = level.pairForColor(colorId) ?: return false
        val path = paths[colorId] ?: return false
        if (path.size < 2) return false
        val first = path.first()
        val last = path.last()
        return (first == pair.start && last == pair.end) ||
            (first == pair.end && last == pair.start)
    }

    val connectedCount: Int
        get() = level.pairs.count { isPairConnected(it.colorId) }

    val filledCellCount: Int
        get() {
            val occupied = HashSet<GridPos>(level.totalCells)
            for (path in paths.values) {
                if (path.size >= 2) {
                    occupied.addAll(path)
                }
            }
            return occupied.size
        }

    val fillPercentage: Int
        get() {
            val total = level.totalCells
            if (total <= 0) return 0
            val filled = filledCellCount
            return if (filled >= total) 100 else ((filled * 100) / total).coerceAtMost(99)
        }

    val isSolved: Boolean
        get() = connectedCount == level.pairCount && filledCellCount == level.totalCells

    val isPerfect: Boolean
        get() = isSolved && moveCount == level.pairCount && hintsUsed == 0

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    fun colorAtCell(pos: GridPos): Int? {
        for ((colorId, path) in paths) {
            if (pos in path) return colorId
        }
        return null
    }
}
