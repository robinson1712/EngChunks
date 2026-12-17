package com.example.englishstudyapp.domain

import java.time.Duration
import java.time.LocalDateTime

object ReminderSchedule {
    /** Thời gian chờ đến lần nhắc kế tiếp lúc [minutes] (phút trong ngày); nếu giờ đó đã qua hôm nay thì tính sang ngày mai. */
    fun delayUntil(minutes: Int, now: LocalDateTime): Duration {
        var next = now.toLocalDate().atStartOfDay().plusMinutes(minutes.toLong())
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }
}
