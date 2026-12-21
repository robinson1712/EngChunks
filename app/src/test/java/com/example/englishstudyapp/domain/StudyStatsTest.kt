package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StudyStatsTest {
    private val today = LocalDate.of(2026, 12, 16) // thứ Tư

    @Test fun emptyLog() {
        val s = StudyStats.of(emptyList(), today)
        assertEquals(0, s.streak)
        assertEquals(0, s.totalXp)
        assertNull(s.lastStudy)
    }

    @Test fun streakCountsConsecutiveDaysAndWeekOnlyThisWeek() {
        val log = listOf(
            today.minusDays(7) to 40, today.minusDays(2) to 10,
            today.minusDays(1) to 5, today to 2, today to 3,
        )
        val s = StudyStats.of(log, today)
        assertEquals(3, s.streak)
        assertEquals(today, s.lastStudy)
        assertEquals(20, s.weeklyXp)
        assertEquals(60, s.totalXp)
    }
}
