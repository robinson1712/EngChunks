package com.example.englishstudyapp.domain

import java.time.LocalDate

/** Ngày ôn giãn dần 1 → 3 → 7 → 14; sai hoặc dùng gợi ý thì về 1 ngày; đúng ở mức 14 ngày thì "Đã thuộc". */
object SpacedRepetition {
    val INTERVALS = listOf(1, 3, 7, 14)

    data class Schedule(val level: Int, val nextReview: LocalDate, val mastered: Boolean = false)

    fun initial(today: LocalDate) = Schedule(0, today.plusDays(INTERVALS[0].toLong()))

    fun review(s: Schedule, correctWithoutHint: Boolean, today: LocalDate): Schedule = when {
        !correctWithoutHint -> initial(today)
        s.level >= INTERVALS.lastIndex -> s.copy(nextReview = today, mastered = true)
        else -> {
            val next = s.level + 1
            Schedule(next, today.plusDays(INTERVALS[next].toLong()))
        }
    }

    fun isDue(s: Schedule, today: LocalDate) = !s.mastered && !today.isBefore(s.nextReview)
}
