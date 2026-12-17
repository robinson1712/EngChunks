package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderScheduleTest {
    private val now = LocalDateTime.of(2026, 12, 17, 19, 0)

    @Test fun laterTodayWaitsUntilThen() = assertEquals(Duration.ofHours(1), ReminderSchedule.delayUntil(20 * 60, now))

    @Test fun passedTimeRollsToTomorrow() = assertEquals(Duration.ofHours(23), ReminderSchedule.delayUntil(18 * 60, now))

    @Test fun exactlyNowRollsToTomorrow() = assertEquals(Duration.ofHours(24), ReminderSchedule.delayUntil(19 * 60, now))
}
