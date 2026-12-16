package com.example.englishstudyapp.domain

import com.example.englishstudyapp.domain.SpacedRepetition.review
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionTest {
    private val d0 = LocalDate.of(2026, 12, 1)

    @Test fun correctAnswersWalkThrough1_3_7_14ThenMastered() {
        var s = SpacedRepetition.initial(d0)
        assertEquals(d0.plusDays(1), s.nextReview)
        val days = mutableListOf<Long>()
        var today = d0
        repeat(3) {
            today = s.nextReview
            s = review(s, true, today)
            days += java.time.temporal.ChronoUnit.DAYS.between(today, s.nextReview)
        }
        assertEquals(listOf(3L, 7L, 14L), days)
        s = review(s, true, s.nextReview)
        assertTrue(s.mastered)
    }

    @Test fun wrongOrHintedAnswerResetsToOneDay() {
        val s = SpacedRepetition.Schedule(2, d0)
        val r = review(s, correctWithoutHint = false, today = d0)
        assertEquals(0, r.level)
        assertEquals(d0.plusDays(1), r.nextReview)
        assertFalse(r.mastered)
    }

    @Test fun dueOnlyFromNextReviewDayAndNotWhenMastered() {
        val s = SpacedRepetition.initial(d0)
        assertFalse(SpacedRepetition.isDue(s, d0))
        assertTrue(SpacedRepetition.isDue(s, d0.plusDays(1)))
        assertFalse(SpacedRepetition.isDue(s.copy(mastered = true), d0.plusDays(30)))
    }
}
