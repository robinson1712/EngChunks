package com.example.studyheros.domain

import java.time.LocalDate

/** Ngày ôn giãn dần 1 → 3 → 7 → 14; sai hoặc dùng gợi ý thì về 1 ngày; đúng ở mức 14 ngày thì "Đã thuộc". */
object SpacedRepetition {
    val INTERVALS = listOf(1, 3, 7, 14)

    data class Schedule(val level: Int, val nextReview: LocalDate, val mastered: Boolean = false) {
        /** Thẻ của bộ thẻ tự tạo (tính năng đã bỏ) chưa được chấm lần nào (xem [NEW]). */
        val isNew get() = nextReview == NEVER
    }

    private val NEVER: LocalDate = LocalDate.of(9999, 12, 31)

    /**
     * Lịch của thẻ mới chưa học. App không tạo thẻ kiểu này nữa nhưng thẻ của bộ thẻ cũ vẫn còn trong sổ tay. Ngày ôn đặt ở xa thay vì thêm cột riêng: truy vấn thẻ đến hạn tự bỏ qua, còn bảng cards,
     * Security Rules và bản app cũ vẫn đọc được. Lần chấm đầu tiên mới đưa thẻ vào lịch 1 → 3 → 7 → 14.
     */
    val NEW = Schedule(0, NEVER)

    fun initial(today: LocalDate) = Schedule(0, today.plusDays(INTERVALS[0].toLong()))

    fun review(s: Schedule, correctWithoutHint: Boolean, today: LocalDate): Schedule = when {
        !correctWithoutHint -> initial(today)
        s.level >= INTERVALS.lastIndex -> s.copy(nextReview = today, mastered = true)
        else -> {
            val next = s.level + 1
            Schedule(next, today.plusDays(INTERVALS[next].toLong()))
        }
    }

    /**
     * Ôn thêm (từ tự chọn, màn hình khoá): trả lời đúng khi chưa đến hạn thì giữ nguyên lịch, vì ôn dồn trong một ngày
     * không có nghĩa là đã nhớ lâu; đến hạn hoặc trả lời sai thì tính như [review].
     * Thẻ Mới ([NEW]) chưa bao giờ đến hạn nhưng lần chấm đầu vẫn phải tính, nếu không sẽ kẹt ở trạng thái Mới mãi.
     */
    fun practice(s: Schedule, correct: Boolean, today: LocalDate): Schedule =
        if (correct && !s.isNew && !isDue(s, today)) s else review(s, correct, today)

    fun isDue(s: Schedule, today: LocalDate) = !s.mastered && !today.isBefore(s.nextReview)
}
