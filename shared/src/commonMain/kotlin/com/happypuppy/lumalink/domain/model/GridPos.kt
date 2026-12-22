package com.happypuppy.lumalink.domain.model

import kotlin.math.abs

data class GridPos(val row: Int, val col: Int) {
    fun isAdjacentTo(other: GridPos): Boolean = manhattanDistanceTo(other) == 1

    fun manhattanDistanceTo(other: GridPos): Int = abs(row - other.row) + abs(col - other.col)

    fun toFlatIndex(size: Int): Int = row * size + col

    companion object {
        fun fromFlatIndex(index: Int, size: Int): GridPos = GridPos(index / size, index % size)
    }
}
