package com.example.studyheros.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToInt

// ĐƯỜNG CONG LÃNG QUÊN, ĐỌC TỪ ĐÂY
// File này ƯỚC LƯỢNG lúc này còn nhớ một từ bao nhiêu phần trăm.
// Nó chỉ ĐỌC lịch do SpacedRepetition tạo ra, không sửa mức hay ngày hẹn, không lưu gì.
// Dùng để: xếp thứ tự các từ đến hạn, hiện "nhớ ..%", tô đỏ, chọn từ cho màn hình khoá.
// Nó KHÔNG quyết định từ nào cần ôn (việc đó là SpacedRepetition.isDue).
// 0,8 và 0,6 là hệ số app tự chọn, không đo từ người học thật.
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

    // % nhớ = 0,6 ^ (số lần sai) x 0,8 ^ (số ngày đã qua / khoảng ôn của mức)
    // Ví dụ khi số ngày đã qua đúng bằng khoảng ôn:
    //   không nợ lần nào : 0,8               = 80%
    //   nợ 1 lần         : 0,6 x 0,8         = 48%
    //   nợ 2 lần         : 0,6 x 0,6 x 0,8   = 29%
    /** Khả năng còn nhớ (0–1) vào ngày [today], suy ra từ lịch ôn (AC-19 việc 88). Từ "Đã thuộc" quên rất chậm. */
    fun retention(s: SpacedRepetition.Schedule, today: LocalDate): Double {
        // Khoảng ôn của từ: theo mức (1, 3, 7, 14 ngày), từ đã thuộc thì 60 ngày nên quên rất chậm.
        val interval =
            if (s.mastered) SpacedRepetition.MASTERED_DAYS else SpacedRepetition.INTERVALS[s.level.coerceIn(SpacedRepetition.INTERVALS.indices)]
        // Số ngày từ lần trả lời gần nhất, không cho âm.
        val days = ChronoUnit.DAYS.between(s.lastAnswered, today).coerceAtLeast(0)
        return LAPSE_FACTOR.pow(s.lapses) * TARGET.pow(days / interval.toDouble())
    }

    // Đổi 0..1 thành số phần trăm để hiện lên màn.
    fun percent(s: SpacedRepetition.Schedule, today: LocalDate): Int = (retention(s, today) * 100).roundToInt()
}
