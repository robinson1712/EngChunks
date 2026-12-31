package com.example.studyheros.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Kết quả một lần trả lời, dùng để xếp lịch ôn. */
enum class Recall {
    /** Đúng và không dùng gợi ý. */
    REMEMBERED,
    /** Đúng nhờ gợi ý, hoặc cả lượt điểm thấp mà không biết sai ở từ nào: phải ôn lại sớm nhưng không tính là một lần sai. */
    SHAKY,
    /** Sai, xem đáp án hoặc tự chấm "Chưa nhớ". */
    FORGOT;

    companion object {
        fun of(remembered: Boolean): Recall = if (remembered) REMEMBERED else FORGOT
    }
}

/**
 * Ngày ôn giãn dần 1 → 3 → 7 → 14, đúng ở mức 14 ngày thì "Đã thuộc". Sai thì phải ôn lại ngay trong ngày và cộng một lần sai;
 * mỗi lần ôn đúng gỡ một lần sai, gỡ hết mới lên mức tiếp. AC ở docs/ac/86-tu-sai-vao-on-tap.md.
 */
object SpacedRepetition {
    val INTERVALS = listOf(1, 3, 7, 14)

    /** Số lần sai tối đa được nhớ: nối sai liên tục trong một vòng cũng chỉ cần chừng này lần ôn đúng là gỡ hết. */
    const val MAX_LAPSES = 5

    /** [lapses] = số lần sai chưa gỡ (0..[MAX_LAPSES]); [lapsedAt] = lần sai gần nhất theo giờ Việt Nam, null khi không còn lần sai nào. */
    data class Schedule(
        val level: Int, val nextReview: LocalDate, val mastered: Boolean = false,
        val lapses: Int = 0, val lapsedAt: LocalDateTime? = null,
    ) {
        /** Thẻ của bộ thẻ tự tạo (tính năng đã bỏ) chưa được chấm lần nào (xem [NEW]). */
        val isNew get() = nextReview == NEVER

        /** Lần sai gần nhất (chưa gỡ hết) có phải trong ngày [day] không. */
        fun lapsedOn(day: LocalDate): Boolean = lapsedAt?.toLocalDate() == day
    }

    private val NEVER: LocalDate = LocalDate.of(9999, 12, 31)

    /**
     * Lịch của thẻ mới chưa học. App không tạo thẻ kiểu này nữa nhưng thẻ của bộ thẻ cũ vẫn còn trong sổ tay. Ngày ôn đặt ở xa thay vì thêm cột riêng: truy vấn thẻ đến hạn tự bỏ qua, còn bảng cards,
     * Security Rules và bản app cũ vẫn đọc được. Lần chấm đầu tiên mới đưa thẻ vào lịch 1 → 3 → 7 → 14.
     */
    val NEW = Schedule(0, NEVER)

    fun initial(today: LocalDate) = Schedule(0, today.plusDays(INTERVALS[0].toLong()))

    /** Lịch sau một lần trả lời, không xét đã đến hạn hay chưa (AC-1 tới AC-4). [time] = giờ trả lời trong ngày [today], chỉ dùng khi sai. */
    fun review(s: Schedule, recall: Recall, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule = when (recall) {
        Recall.FORGOT -> Schedule(0, today, lapses = minOf(s.lapses + 1, MAX_LAPSES), lapsedAt = LocalDateTime.of(today, time))
        Recall.SHAKY -> initial(today).copy(lapses = s.lapses, lapsedAt = s.lapsedAt)
        Recall.REMEMBERED -> when {
            s.lapses > 0 -> {
                val left = s.lapses - 1
                initial(today).copy(lapses = left, lapsedAt = s.lapsedAt.takeIf { left > 0 })
            }
            s.level >= INTERVALS.lastIndex -> s.copy(nextReview = today, mastered = true)
            else -> {
                val next = s.level + 1
                Schedule(next, today.plusDays(INTERVALS[next].toLong()))
            }
        }
    }

    /**
     * Ôn thêm (phiên ôn, từ tự chọn, màn hình khoá): nhớ khi chưa đến hạn thì giữ nguyên lịch, vì ôn dồn trong một ngày
     * không có nghĩa là đã nhớ lâu; các trường hợp khác tính như [review].
     * Thẻ Mới ([NEW]) chưa bao giờ đến hạn nhưng lần chấm đầu vẫn phải tính, nếu không sẽ kẹt ở trạng thái Mới mãi.
     */
    fun practice(s: Schedule, recall: Recall, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule =
        if (recall == Recall.REMEMBERED && !s.isNew && !isDue(s, today)) s else review(s, recall, today, time)

    /**
     * Luyện trong Flash card, hoặc gặp lại từ vừa sai trong cùng một phiên ôn: từ đã sai hôm nay mà giờ làm đúng thì giữ nguyên lịch,
     * vì vừa thấy đáp án xong; từ vẫn nằm trong Ôn tập. Các trường hợp khác như [practice].
     */
    fun drill(s: Schedule, recall: Recall, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule =
        if (recall != Recall.FORGOT && s.lapsedOn(today)) s else practice(s, recall, today, time)

    fun isDue(s: Schedule, today: LocalDate) = !s.mastered && !today.isBefore(s.nextReview)
}
