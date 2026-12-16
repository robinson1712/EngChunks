package com.example.englishstudyapp.domain

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XpStreakTest {
    private val today = LocalDate.of(2026, 12, 16)

    @Test fun xpRules() {
        assertEquals(10, XpStreak.questionXp(true))
        assertEquals(5, XpStreak.questionXp(false))
        assertEquals(10 + 5 + 10, XpStreak.sessionXp(listOf(true, false), chunksUsedInSpeech = 2))
        assertEquals(6, XpStreak.reviewXp(3))
        assertEquals(100, XpStreak.weeklyDelta(250))
    }

    @Test fun streakGrowsResetsAndStaysSameDay() {
        assertEquals(1, XpStreak.onStudied(0, null, today))
        assertEquals(4, XpStreak.onStudied(3, today.minusDays(1), today))
        assertEquals(3, XpStreak.onStudied(3, today, today))
        assertEquals(1, XpStreak.onStudied(9, today.minusDays(2), today))
    }

    @Test fun displayStreakDropsAfterMissedDay() {
        assertEquals(5, XpStreak.displayStreak(5, today.minusDays(1), today))
        assertEquals(0, XpStreak.displayStreak(5, today.minusDays(2), today))
        assertTrue(XpStreak.atRisk(today.minusDays(1), today))
        assertFalse(XpStreak.atRisk(today, today))
    }

    @Test fun vietnamDayChangesAtMidnightVn() {
        assertEquals(LocalDate.of(2026, 12, 16), XpStreak.vnDate(Instant.parse("2026-12-16T16:59:59Z")))
        assertEquals(LocalDate.of(2026, 12, 17), XpStreak.vnDate(Instant.parse("2026-12-16T17:00:00Z")))
    }

    @Test fun isoWeekId() {
        assertEquals("2026-W51", XpStreak.weekId(today))
        assertEquals("2026-W53", XpStreak.weekId(LocalDate.of(2026, 12, 31)))
    }
}
