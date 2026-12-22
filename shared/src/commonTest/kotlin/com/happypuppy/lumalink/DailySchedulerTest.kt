package com.happypuppy.lumalink

import com.happypuppy.lumalink.domain.engine.DailyScheduler
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DailySchedulerTest {

    @Test
    fun dailyPuzzleIndexIsDeterministicAndWrapsCleanly() {
        val anchor = LocalDate(2026, 1, 1)
        assertEquals(0, DailyScheduler.dailyPuzzleIndex(anchor, 365))
        assertEquals(0, DailyScheduler.dailyPuzzleIndex(anchor, 365))
        assertEquals(1, DailyScheduler.dailyPuzzleIndex(LocalDate(2026, 1, 2), 365))
        assertEquals(364, DailyScheduler.dailyPuzzleIndex(LocalDate(2026, 12, 31), 365))

        // Wraps around after 365 days
        assertEquals(0, DailyScheduler.dailyPuzzleIndex(LocalDate(2027, 1, 1), 365))

        // Handles dates before anchor without negative modulo
        val beforeAnchor = DailyScheduler.dailyPuzzleIndex(LocalDate(2025, 12, 31), 365)
        assertEquals(364, beforeAnchor)
        assertTrue(beforeAnchor in 0 until 365)

        // Handles non-positive poolSize safely
        assertEquals(0, DailyScheduler.dailyPuzzleIndex(anchor, 0))
    }

    @Test
    fun currentStreakCountsTodayAndKeepsAliveWhenYesterdayDone() {
        val today = LocalDate(2026, 5, 10)

        // Completed today + 2 prior days = 3
        val withToday = setOf("2026-05-08", "2026-05-09", "2026-05-10")
        assertEquals(3, DailyScheduler.currentStreak(withToday, today))

        // Not yet completed today, but completed yesterday + day before = 2 (streak still alive)
        val yesterdayOnly = setOf("2026-05-08", "2026-05-09")
        assertEquals(2, DailyScheduler.currentStreak(yesterdayOnly, today))

        // Gap yesterday -> broken streak = 0
        val broken = setOf("2026-05-07", "2026-05-08")
        assertEquals(0, DailyScheduler.currentStreak(broken, today))

        // Empty set = 0
        assertEquals(0, DailyScheduler.currentStreak(emptySet(), today))
    }

    @Test
    fun longestStreakFindsBestHistoricalRunIgnoringInvalidDates() {
        val dates = setOf(
            "2026-01-01",
            "2026-01-02",
            "2026-01-03",
            "2026-01-04",
            "2026-02-10",
            "2026-02-11",
            "not-a-date",
        )
        assertEquals(4, DailyScheduler.longestStreak(dates))
        assertEquals(0, DailyScheduler.longestStreak(emptySet()))
        assertEquals(1, DailyScheduler.longestStreak(setOf("2026-06-15")))
    }
}
