package com.example.studyheros.domain

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StudyCalendarTest {
    @Test fun weeksStartOnMondayAndCoverWholeMonth() {
        // 1/12/2026 là thứ Ba, 31/12 là thứ Năm
        val w = StudyCalendar.weeks(YearMonth.of(2026, 12))
        assertEquals(5, w.size)
        assertNull(w[0][0])
        assertEquals(LocalDate.of(2026, 12, 1), w[0][1])
        assertEquals(LocalDate.of(2026, 12, 31), w[4][3])
        assertNull(w[4][4])
        assertEquals(31, w.flatten().count { it != null })
    }

    @Test fun februaryStartingOnMondayFitsFourWeeks() {
        assertEquals(4, StudyCalendar.weeks(YearMonth.of(2027, 2)).size)
    }

    @Test fun levelGrowsWithXp() {
        assertEquals(0, StudyCalendar.level(null))
        assertEquals(1, StudyCalendar.level(0))
        assertEquals(2, StudyCalendar.level(20))
        assertEquals(3, StudyCalendar.level(60))
        assertEquals(4, StudyCalendar.level(300))
    }

    @Test fun recordStoresXpPerDayAndOldStreakIsBackfilled() {
        val d = LocalDate.of(2026, 12, 24)
        val p = Progress().record(10, d).record(15, d).record(5, d.plusDays(1))
        assertEquals(mapOf(d to 25, d.plusDays(1) to 5), p.dayXp)
        assertEquals(p.dayXp, Progress.decodeDays(Progress.encodeDays(p.dayXp)))

        val old = Progress(streak = 3, lastStudy = d)
        assertEquals(setOf(d, d.minusDays(1), d.minusDays(2)), StudyCalendar.studyDays(old).keys)
        assertEquals(2, StudyCalendar.daysIn(YearMonth.of(2026, 12), mapOf(d to 1, d.minusDays(1) to 0, LocalDate.of(2026, 11, 30) to 9)))
    }

    @Test fun decodeIgnoresBrokenEntries() {
        assertEquals(mapOf(LocalDate.of(2026, 12, 1) to 4), Progress.decodeDays("2026-12-01:4,xx,2026-13-01:3,"))
        assertEquals(emptyMap<LocalDate, Int>(), Progress.decodeDays(null))
    }
}
