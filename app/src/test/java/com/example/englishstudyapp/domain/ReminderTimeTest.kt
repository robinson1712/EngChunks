package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimeTest {
    @Test fun stepsByThirtyMinutesAndWrapsAroundMidnight() {
        assertEquals(20 * 60 + 30, ReminderTime.step(ReminderTime.DEFAULT, +1))
        assertEquals(0, ReminderTime.step(23 * 60 + 30, +1))
        assertEquals(23 * 60 + 30, ReminderTime.step(0, -1))
    }

    @Test fun formatsWithLeadingZeros() {
        assertEquals("07:05", ReminderTime.format(7 * 60 + 5))
        assertEquals("20:00", ReminderTime.format(ReminderTime.DEFAULT))
    }
}
