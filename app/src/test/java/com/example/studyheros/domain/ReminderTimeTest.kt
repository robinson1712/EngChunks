package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimeTest {
    // AC-5
    @Test fun midnightIsZeroMinutes() {
        assertEquals(0, ReminderTime.of(0, 0))
        assertEquals("00:00", ReminderTime.format(0))
    }

    // AC-5
    @Test fun lastMinuteOfDayIs1439() {
        assertEquals(1439, ReminderTime.of(23, 59))
        assertEquals("23:59", ReminderTime.format(1439))
    }

    // AC-5
    @Test fun sevenOhFiveIs425AndKeepsLeadingZeros() {
        assertEquals(425, ReminderTime.of(7, 5))
        assertEquals("07:05", ReminderTime.format(425))
    }

    // AC-5: giờ và phút không bị đổi chỗ, không bị làm tròn về nấc 30 phút
    @Test fun keepsExactMinuteOnEitherSideOfAnHour() {
        assertEquals(1, ReminderTime.of(0, 1))
        assertEquals(59, ReminderTime.of(0, 59))
        assertEquals(60, ReminderTime.of(1, 0))
        assertEquals(1147, ReminderTime.of(19, 7))
    }

    // AC-5
    @Test fun everyMinuteOfDaySurvivesOfThenFormat() {
        for (h in 0..23) for (m in 0..59) {
            val expected = h.toString().padStart(2, '0') + ":" + m.toString().padStart(2, '0')
            assertEquals(expected, ReminderTime.format(ReminderTime.of(h, m)))
        }
    }

    // AC-5: giá trị lưu từ bản cũ (nấc 30 phút) vẫn hiện đúng
    @Test fun valuesSavedByOldVersionStillFormatCorrectly() {
        assertEquals("20:00", ReminderTime.format(ReminderTime.DEFAULT))
        assertEquals("20:30", ReminderTime.format(1230))
        assertEquals("23:30", ReminderTime.format(1410))
    }
}
