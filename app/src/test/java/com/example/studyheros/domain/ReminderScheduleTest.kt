package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderScheduleTest {
    private val now = LocalDateTime.of(2026, 12, 17, 19, 0)

    @Test fun laterTodayWaitsUntilThen() = assertEquals(Duration.ofHours(1), ReminderSchedule.delayUntil(20 * 60, now))

    @Test fun passedTimeRollsToTomorrow() = assertEquals(Duration.ofHours(23), ReminderSchedule.delayUntil(18 * 60, now))

    @Test fun exactlyNowRollsToTomorrow() = assertEquals(Duration.ofHours(24), ReminderSchedule.delayUntil(19 * 60, now))

    // AC-2
    @Test fun oneMinuteAheadWaitsOneMinute() =
        assertEquals(Duration.ofMinutes(1), ReminderSchedule.delayUntil(19 * 60 + 7, now.withMinute(6)))

    // AC-2
    @Test fun sameOddMinuteRollsToTomorrow() =
        assertEquals(Duration.ofHours(24), ReminderSchedule.delayUntil(19 * 60 + 7, now.withMinute(7)))

    // AC-2
    @Test fun oneMinutePassedRollsToTomorrow() =
        assertEquals(Duration.ofMinutes(1439), ReminderSchedule.delayUntil(19 * 60 + 7, now.withMinute(8)))

    // AC-2: đang ở giữa đúng phút đã chọn vẫn là "phút hiện tại" nên sang ngày mai
    @Test fun secondsIntoChosenMinuteRollsToTomorrow() = assertEquals(
        Duration.ofHours(24).minusSeconds(30),
        ReminderSchedule.delayUntil(19 * 60 + 7, now.withMinute(7).withSecond(30)),
    )

    // AC-2
    @Test fun secondsBeforeChosenMinuteStillFiresToday() = assertEquals(
        Duration.ofSeconds(30),
        ReminderSchedule.delayUntil(19 * 60 + 7, now.withMinute(6).withSecond(30)),
    )

    // AC-2
    @Test fun midnightAfterLastMinuteIsOneMinuteAway() =
        assertEquals(Duration.ofMinutes(1), ReminderSchedule.delayUntil(0, now.withHour(23).withMinute(59)))
}
