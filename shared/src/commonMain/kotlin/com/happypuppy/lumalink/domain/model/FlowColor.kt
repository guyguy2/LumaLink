package com.happypuppy.lumalink.domain.model

enum class FlowColor(val id: Int, val symbol: String) {
    CORAL(0, "A"),
    CYAN(1, "B"),
    AMBER(2, "C"),
    EMERALD(3, "D"),
    VIOLET(4, "E"),
    MAGENTA(5, "F"),
    COBALT(6, "G"),
    LIME(7, "H"),
    TANGERINE(8, "I"),
    TEAL(9, "J"),
    ROSE(10, "K"),
    GOLD(11, "L");

    companion object {
        fun fromId(id: Int): FlowColor = entries[id.coerceIn(0, entries.lastIndex)]
    }
}
