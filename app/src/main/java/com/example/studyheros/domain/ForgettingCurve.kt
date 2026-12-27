package com.example.studyheros.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Đường cong lãng quên (Ebbinghaus): khả năng còn nhớ giảm theo hàm mũ kể từ lần ôn gần nhất, R = 0,8^(số ngày / khoảng ôn).
 * Khoảng ôn dài dần theo [SpacedRepetition.INTERVALS] nên từ càng ôn nhiều càng quên chậm; đúng ngày đến hạn thì còn [TARGET].
 */
object ForgettingCurve {
    /** Mức nhớ tại ngày đến hạn: xuống tới đây là lúc nên ôn lại. */
    const val TARGET = 0.8

    /** Từ "Đã thuộc" quên rất chậm: sau từng này ngày mới còn [TARGET]. */
    private const val MASTERED_DAYS = 60

    /** Khả năng còn nhớ (0–1) vào ngày [today], suy ra từ lịch ôn. */
    fun retention(s: SpacedRepetition.Schedule, today: LocalDate): Double {
        val interval = if (s.mastered) MASTERED_DAYS else SpacedRepetition.INTERVALS[s.level.coerceIn(SpacedRepetition.INTERVALS.indices)]
        // "Đã thuộc" lưu nextReview = ngày ôn cuối; còn lại nextReview = ngày ôn cuối + khoảng ôn
        val last = if (s.mastered) s.nextReview else s.nextReview.minusDays(interval.toLong())
        val days = ChronoUnit.DAYS.between(last, today).coerceAtLeast(0)
        return TARGET.pow(days / interval.toDouble())
    }

    fun percent(s: SpacedRepetition.Schedule, today: LocalDate): Int = (retention(s, today) * 100).roundToInt()
}
