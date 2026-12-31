package com.example.studyheros.domain

import com.example.studyheros.domain.SpacedRepetition.review
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionTest {
    private val d0 = LocalDate.of(2026, 12, 1)
    private val time = LocalTime.of(9, 30)

    // AC-3
    @Test fun correctAnswersWalkThrough1_3_7_14ThenMastered() {
        var s = SpacedRepetition.initial(d0)
        assertEquals(d0.plusDays(1), s.nextReview)
        val days = mutableListOf<Long>()
        var today = d0
        repeat(3) {
            today = s.nextReview
            s = review(s, Recall.REMEMBERED, today, time)
            days += java.time.temporal.ChronoUnit.DAYS.between(today, s.nextReview)
        }
        assertEquals(listOf(3L, 7L, 14L), days)
        s = review(s, Recall.REMEMBERED, s.nextReview, time)
        assertTrue(s.mastered)
    }

    // AC-4
    @Test fun hintedAnswerResetsToOneDay() {
        val s = SpacedRepetition.Schedule(2, d0)
        val r = review(s, Recall.SHAKY, d0, time)
        assertEquals(0, r.level)
        assertEquals(d0.plusDays(1), r.nextReview)
        assertFalse(r.mastered)
        assertEquals(0, r.lapses)
    }

    // AC-1
    @Test fun wrongAnswerIsDueAgainTheSameDay() {
        val s = SpacedRepetition.Schedule(2, d0)
        val r = review(s, Recall.FORGOT, d0, time)
        assertEquals(0, r.level)
        assertEquals(d0, r.nextReview)
        assertFalse(r.mastered)
        assertEquals(1, r.lapses)
        assertEquals(d0.atTime(time), r.lapsedAt)
    }

    @Test fun dueOnlyFromNextReviewDayAndNotWhenMastered() {
        val s = SpacedRepetition.initial(d0)
        assertFalse(SpacedRepetition.isDue(s, d0))
        assertTrue(SpacedRepetition.isDue(s, d0.plusDays(1)))
        assertFalse(SpacedRepetition.isDue(s.copy(mastered = true), d0.plusDays(30)))
    }
}
