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

    /** Từ "Đã thuộc" quên rất chậm: sau từng này ngày mới còn [TARGET]. */
    private const val MASTERED_DAYS = 60

    /** Khả năng còn nhớ (0–1) vào ngày [today], suy ra từ lịch ôn (AC-7 tới AC-10). */
    fun retention(s: SpacedRepetition.Schedule, today: LocalDate): Double {
        val interval = if (s.mastered) MASTERED_DAYS else SpacedRepetition.INTERVALS[s.level.coerceIn(SpacedRepetition.INTERVALS.indices)]
        // "Đã thuộc" lưu nextReview = ngày ôn cuối; còn lại nextReview = ngày ôn cuối + khoảng ôn
        var last = if (s.mastered) s.nextReview else s.nextReview.minusDays(interval.toLong())
        // từ vừa sai có ngày ôn là hôm nay nên phép trừ trên ra ngày hôm trước, phải lấy ngày sai
        val lapsed = s.lapsedAt?.toLocalDate()
        if (s.lapses > 0 && lapsed != null && lapsed.isAfter(last)) last = lapsed
        val days = ChronoUnit.DAYS.between(last, today).coerceAtLeast(0)
        return LAPSE_FACTOR.pow(s.lapses) * TARGET.pow(days / interval.toDouble())
    }

    fun percent(s: SpacedRepetition.Schedule, today: LocalDate): Int = (retention(s, today) * 100).roundToInt()
}
