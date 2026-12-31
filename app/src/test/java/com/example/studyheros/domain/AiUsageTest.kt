package com.example.studyheros.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Mã AC trong file này là của việc 93. */
class AiUsageTest {
    private val today = LocalDate.of(2026, 5, 10)
    private val yesterday = today.minusDays(1)
    private val tomorrow = today.plusDays(1)

    // AC-17
    @Test fun dailyLimitIsThirty() = assertEquals(30, AiUsage.DAILY)

    // AC-17
    @Test fun firstTurnOfTheDayCountsOne() =
        assertEquals(AiUsage(today, 1), AiUsage(today, 0).take(today))

    // AC-17
    @Test fun thirtiethTurnIsAllowed() =
        assertEquals(AiUsage(today, 30), AiUsage(today, 29).take(today))

    // AC-18
    @Test fun thirtyFirstTurnIsRefused() = assertNull(AiUsage(today, 30).take(today))

    // AC-18
    @Test fun countAlreadyOverTheLimitIsRefused() = assertNull(AiUsage(today, 31).take(today))

    // AC-17, AC-18
    @Test fun exactlyThirtyTurnsCanBeTakenInOneDay() {
        var usage = AiUsage(today, 0)
        for (turn in 1..30) {
            usage = requireNotNull(usage.take(today)) { "lượt $turn bị từ chối" }
            assertEquals(turn, usage.used)
        }
        assertNull(usage.take(today))
    }

    // AC-19
    @Test fun nextDayStartsCountingAgainAfterTheLimit() =
        assertEquals(AiUsage(tomorrow, 1), AiUsage(today, 30).take(tomorrow))

    // AC-19
    @Test fun nextDayStartsCountingAgainWithTurnsLeft() =
        assertEquals(AiUsage(today, 1), AiUsage(yesterday, 5).take(today))

    // AC-19
    @Test fun newYearIsALaterDay() = assertEquals(
        AiUsage(LocalDate.of(2027, 1, 1), 1),
        AiUsage(LocalDate.of(2026, 12, 31), 30).take(LocalDate.of(2027, 1, 1)),
    )

    // AC-19
    @Test fun clockSetBackKeepsCounting() =
        assertEquals(6, AiUsage(today, 5).take(yesterday)?.used)

    // AC-19
    @Test fun clockSetBackDoesNotRestoreTurns() = assertNull(AiUsage(today, 30).take(yesterday))

    // AC-19: lùi đồng hồ rồi chỉnh lại đúng ngày thì vẫn là số lượt của ngày đó, không đếm lại
    @Test fun settingTheClockBackAndForthDoesNotResetTheCount() {
        val back = requireNotNull(AiUsage(today, 5).take(yesterday))
        assertEquals(AiUsage(today, 7), back.take(today))
    }
}
