package com.example.studyheros.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Độ nhớ của một từ: R = 0,6^(số lần sai chưa gỡ) × 0,8^(số ngày từ lần trả lời gần nhất / khoảng ôn).
 * - Thời gian: đường cong lãng quên (Ebbinghaus). Khoảng ôn dài dần theo [SpacedRepetition.INTERVALS] nên từ càng ôn nhiều càng quên
 *   chậm; không sai lần nào thì đúng ngày đến hạn còn [TARGET].
 * - Lần sai: mỗi lần chỉ còn giữ [LAPSE_FACTOR], nên vừa sai 1, 2, 3 lần thì còn 60%, 36%, 22%.
 */
object ForgettingCurve {
    /** Mức nhớ tại ngày đến hạn của từ không sai lần nào: xuống tới đây là lúc nên ôn lại. */
    const val TARGET = 0.8

    /** Phần độ nhớ còn lại sau mỗi lần sai. */
    const val LAPSE_FACTOR = 0.6

    /** Khả năng còn nhớ (0–1) vào ngày [today], suy ra từ lịch ôn (AC-19 việc 88). Từ "Đã thuộc" quên rất chậm. */
    fun retention(s: SpacedRepetition.Schedule, today: LocalDate): Double {
        val interval =
            if (s.mastered) SpacedRepetition.MASTERED_DAYS else SpacedRepetition.INTERVALS[s.level.coerceIn(SpacedRepetition.INTERVALS.indices)]
        val days = ChronoUnit.DAYS.between(s.lastAnswered, today).coerceAtLeast(0)
        return LAPSE_FACTOR.pow(s.lapses) * TARGET.pow(days / interval.toDouble())
    }

    fun percent(s: SpacedRepetition.Schedule, today: LocalDate): Int = (retention(s, today) * 100).roundToInt()
}
