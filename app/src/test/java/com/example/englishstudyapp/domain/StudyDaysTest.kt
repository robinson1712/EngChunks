package com.example.englishstudyapp.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyDaysTest {
    @Test fun countsDistinctDaysInTotalAndThisWeek() {
        val monday = LocalDate.of(2026, 12, 21)
        val log = listOf(monday to 5, monday to 7, monday.minusDays(1) to 2, monday.minusDays(9) to 2)
        val stats = StudyStats.of(log, monday)
        assertEquals(3, stats.days)
        assertEquals(1, stats.daysThisWeek)
    }
}
