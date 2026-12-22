package com.happypuppy.lumalink.domain.engine

import kotlinx.datetime.LocalDate

object DailyScheduler {

    private val ANCHOR_EPOCH_DAY: Long = LocalDate(2026, 1, 1).toEpochDays()

    fun dailyPuzzleIndex(date: LocalDate, poolSize: Int): Int {
        if (poolSize <= 0) return 0
        val delta = date.toEpochDays() - ANCHOR_EPOCH_DAY
        val mod = delta % poolSize.toLong()
        return (if (mod < 0L) mod + poolSize.toLong() else mod).toInt()
    }

    fun currentStreak(completedDatesIso: Set<String>, today: LocalDate): Int {
        if (completedDatesIso.isEmpty()) return 0
        val completedDays = parseEpochDays(completedDatesIso)
        val todayDay = today.toEpochDays()

        var cursor = when {
            todayDay in completedDays -> todayDay
            (todayDay - 1L) in completedDays -> todayDay - 1L
            else -> return 0
        }

        var streak = 0
        while (cursor in completedDays) {
            streak++
            cursor--
        }
        return streak
    }

    fun longestStreak(completedDatesIso: Set<String>): Int {
        if (completedDatesIso.isEmpty()) return 0
        val sortedDays = parseEpochDays(completedDatesIso).sorted()
        if (sortedDays.isEmpty()) return 0

        var best = 1
        var current = 1
        for (i in 1 until sortedDays.size) {
            if (sortedDays[i] == sortedDays[i - 1] + 1L) {
                current++
                if (current > best) best = current
            } else {
                current = 1
            }
        }
        return best
    }

    private fun parseEpochDays(datesIso: Set<String>): Set<Long> {
        val result = HashSet<Long>(datesIso.size)
        for (iso in datesIso) {
            val parsed = runCatching { LocalDate.parse(iso).toEpochDays() }.getOrNull()
            if (parsed != null) {
                result.add(parsed)
            }
        }
        return result
    }
}
