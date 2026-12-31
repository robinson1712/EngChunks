package com.example.studyheros.domain

import com.example.studyheros.domain.SpacedRepetition.practice
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionTest {
    private val d0 = LocalDate.of(2026, 12, 1)
    private val time = LocalTime.of(9, 30)
    private fun lapsed(level: Int, n: Int, at: LocalDate = d0) =
        SpacedRepetition.Schedule(level, at, false, n, at.atTime(time))

    // AC-9
    @Test fun correctAnswersWalkThrough1_3_7_14ThenMastered() {
        var s = SpacedRepetition.initial(d0)
        assertEquals(d0.plusDays(1), s.nextReview)
        val days = mutableListOf<Long>()
        var today = d0
        repeat(3) {
            today = s.nextReview
            s = practice(s, Recall.REMEMBERED, today, time)
            days += java.time.temporal.ChronoUnit.DAYS.between(today, s.nextReview)
        }
        assertEquals(listOf(3L, 7L, 14L), days)
        s = practice(s, Recall.REMEMBERED, s.nextReview, time)
        assertTrue(s.mastered)
    }

    // AC-16
    @Test fun hintedAnswerDropsOneLevel() {
        val s = SpacedRepetition.Schedule(2, d0)
        val r = practice(s, Recall.SHAKY, d0, time)
        assertEquals(1, r.level)
        assertEquals(d0.plusDays(3), r.nextReview)
        assertFalse(r.mastered)
        assertEquals(0, r.lapses)
    }

    // AC-13
    @Test fun wrongAnswerDropsOneLevelAndIsDueAgainTheSameDay() {
        val s = SpacedRepetition.Schedule(2, d0)
        val r = practice(s, Recall.FORGOT, d0, time)
        assertEquals(lapsed(1, 1), r)
    }

    // AC-13
    @Test fun wrongAnswerAtLevelZeroStaysAtZero() {
        assertEquals(lapsed(0, 1), practice(SpacedRepetition.Schedule(0, d0), Recall.FORGOT, d0, time))
    }

    // AC-13
    @Test fun wrongAnswerOnMasteredWordGoesToLevelThree() {
        val mastered = practice(SpacedRepetition.Schedule(3, d0), Recall.REMEMBERED, d0, time)
        val day = d0.plusDays(60)
        assertEquals(lapsed(3, 1, day), practice(mastered, Recall.FORGOT, day, time))
    }

    // AC-14
    @Test fun wrongAgainWhileStillLapsedGoesBackToLevelZero() {
        assertEquals(lapsed(0, 2), practice(lapsed(2, 1), Recall.FORGOT, d0, time))
        val next = d0.plusDays(1)
        assertEquals(lapsed(0, 2, next), practice(lapsed(2, 1), Recall.FORGOT, next, time))
    }

    // AC-14
    @Test fun lapsesStopAtFive() {
        assertEquals(5, practice(lapsed(0, 4), Recall.FORGOT, d0, time).lapses)
        assertEquals(5, practice(lapsed(0, 5), Recall.FORGOT, d0, time).lapses)
    }

    // AC-15
    @Test fun rememberingADueWordRemovesOneLapseAndKeepsTheLevel() {
        val r = practice(lapsed(2, 3), Recall.REMEMBERED, d0, time)
        assertEquals(2, r.level)
        assertEquals(d0.plusDays(7), r.nextReview)
        assertEquals(2, r.lapses)
        assertEquals(d0.atTime(time), r.lapsedAt)
    }

    // AC-15
    @Test fun removingTheLastLapseClearsTheLapseTime() {
        val r = practice(lapsed(1, 1), Recall.REMEMBERED, d0, time)
        assertEquals(1, r.level)
        assertEquals(d0.plusDays(3), r.nextReview)
        assertEquals(0, r.lapses)
        assertNull(r.lapsedAt)
    }

    // AC-18
    @Test fun dueFromNextReviewDayAndMasteredAfterSixtyDays() {
        val s = SpacedRepetition.initial(d0)
        assertFalse(SpacedRepetition.isDue(s, d0))
        assertTrue(SpacedRepetition.isDue(s, d0.plusDays(1)))
        val mastered = practice(SpacedRepetition.Schedule(3, d0), Recall.REMEMBERED, d0, time)
        assertFalse(SpacedRepetition.isDue(mastered, d0.plusDays(30)))
        assertFalse(SpacedRepetition.isDue(mastered, d0.plusDays(59)))
        assertTrue(SpacedRepetition.isDue(mastered, d0.plusDays(60)))
    }

    // AC-23; việc 90, AC-5
    @Test fun finishingALessonSchedulesEveryWord() {
        val due = SpacedRepetition.Schedule(1, d0)
        assertEquals(SpacedRepetition.initial(d0), SpacedRepetition.learn(null, null, d0, time)) // từ mới, không trả lời ở trò nào
        assertEquals(SpacedRepetition.initial(d0), SpacedRepetition.learn(null, Recall.REMEMBERED, d0, time))
        assertEquals(SpacedRepetition.Schedule(0, d0, false, 1, d0.atTime(time)), SpacedRepetition.learn(null, Recall.FORGOT, d0, time))
        assertEquals(due, SpacedRepetition.learn(due, null, d0, time))
        assertEquals(SpacedRepetition.Schedule(2, d0.plusDays(7)), SpacedRepetition.learn(due, Recall.REMEMBERED, d0, time))
        val wrongToday = SpacedRepetition.Schedule(0, d0, false, 1, d0.atTime(time))
        assertEquals(wrongToday, SpacedRepetition.learn(wrongToday, Recall.REMEMBERED, d0, time)) // AC-17
    }
}
