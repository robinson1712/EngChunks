package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DailyReminderTest {
    private val today = LocalDate.of(2026, 12, 25)
    private val studiedToday = Progress(streak = 4, lastStudy = today)
    private val studiedYesterday = Progress(streak = 4, lastStudy = today.minusDays(1))
    private val lostStreak = Progress(streak = 4, lastStudy = today.minusDays(3))

    @Test fun noNoteWhenStudiedAndNothingDue() {
        assertNull(DailyReminder.note(0, studiedToday, today, remindNotStudied = true))
    }

    @Test fun dueCardsOpenReview() {
        val n = DailyReminder.note(3, studiedToday, today, remindNotStudied = true)!!
        assertEquals("Bạn có 3 thẻ cần ôn hôm nay", n.text)
        assertTrue(n.openReview)
    }

    @Test fun dueCardsWithStreakAtRiskMentionStreak() {
        val n = DailyReminder.note(2, studiedYesterday, today, remindNotStudied = true)!!
        assertEquals("Giữ chuỗi 4 ngày nhé!", n.title)
        assertTrue(n.openReview)
    }

    @Test fun notStudiedWithStreakWarnsStreakLost() {
        val n = DailyReminder.note(0, studiedYesterday, today, remindNotStudied = true)!!
        assertEquals("🔥 Chuỗi 4 ngày sắp mất!", n.title)
        assertFalse(n.openReview)
    }

    @Test fun notStudiedWithoutStreakInvitesToStart() {
        assertEquals("Hôm nay bạn chưa học", DailyReminder.note(0, lostStreak, today, remindNotStudied = true)!!.title)
        assertEquals("Hôm nay bạn chưa học", DailyReminder.note(0, Progress(), today, remindNotStudied = true)!!.title)
    }

    @Test fun notStudiedReminderCanBeTurnedOff() {
        assertNull(DailyReminder.note(0, studiedYesterday, today, remindNotStudied = false))
        assertEquals("Đến giờ ôn rồi!", DailyReminder.note(1, studiedYesterday, today, remindNotStudied = false)!!.title)
    }

    @Test fun guestOnlyGetsDueReminder() {
        assertNull(DailyReminder.note(0, Progress(), today, remindNotStudied = true, canTrack = false))
        assertEquals("Đến giờ ôn rồi!", DailyReminder.note(1, Progress(), today, remindNotStudied = true, canTrack = false)!!.title)
    }
}
