package com.example.studyheros.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Kết quả một lần trả lời, dùng để xếp lịch ôn. */
enum class Recall {
    /** Đúng và không dùng gợi ý. */
    REMEMBERED,
    /** Đúng nhờ gợi ý, hoặc ghép câu bị tính lỗi: chưa chắc đã thuộc nhưng không tính là một lần sai. */
    SHAKY,
    /** Sai, xem đáp án hoặc tự chấm "Chưa nhớ". */
    FORGOT;

    companion object {
        fun of(remembered: Boolean): Recall = if (remembered) REMEMBERED else FORGOT

        /** Kết quả của một lần trả lời trong trò chơi (AC-20). */
        fun of(correct: Boolean, hintUsed: Boolean): Recall = if (!correct) FORGOT else if (hintUsed) SHAKY else REMEMBERED

        /** Kết quả xấu hơn trong hai lần trả lời cùng một từ (AC-22). */
        fun worst(a: Recall?, b: Recall): Recall = if (a != null && a > b) a else b // khai báo theo thứ tự xấu dần
    }
}

/**
 * Bộ luật ôn dùng chung cho cả app: bài học, Flash card, Ôn tập, màn hình khoá. AC ở docs/ac/88-moi-tu-mot-lich-on.md.
 *
 * Ngày ôn giãn dần 1 → 3 → 7 → 14 rồi "Đã thuộc", 60 ngày sau nhắc lại. Ngày ôn luôn là ngày trả lời + khoảng ôn của mức, riêng từ sai
 * thì đến hạn ngay; nhờ vậy ngày trả lời gần nhất suy ngược được từ lịch ([Schedule.lastAnswered]) mà không phải lưu và đồng bộ thêm.
 */
object SpacedRepetition {
    val INTERVALS = listOf(1, 3, 7, 14)

    /** Từ "Đã thuộc" được nhắc lại sau từng này ngày kể từ lần nhớ cuối. */
    const val MASTERED_DAYS = 60

    /** Số lần sai tối đa được nhớ: nối sai liên tục trong một vòng cũng chỉ cần chừng này lần ôn đúng là gỡ hết. */
    const val MAX_LAPSES = 5

    /** [lapses] = số lần sai chưa gỡ (0..[MAX_LAPSES]); [lapsedAt] = lần sai gần nhất theo giờ Việt Nam, null khi không còn lần sai nào. */
    data class Schedule(
        val level: Int, val nextReview: LocalDate, val mastered: Boolean = false,
        val lapses: Int = 0, val lapsedAt: LocalDateTime? = null,
        /** Ngày bắt đầu ở mức này, chỉ có sau khi ôn sớm đẩy ngày ôn đi (AC-11); null = bắt đầu từ [lastAnswered]. */
        val since: LocalDate? = null,
    ) {
        /** Ngày đến hạn: [nextReview], riêng từ đã thuộc là [MASTERED_DAYS] ngày sau lần nhớ cuối (AC-18). */
        val dueOn: LocalDate get() = if (mastered) lastAnswered.plusDays(MASTERED_DAYS.toLong()) else nextReview

        /** Ngày trả lời gần nhất, suy từ ngày ôn và khoảng ôn; còn lần sai thì không sớm hơn ngày sai. */
        val lastAnswered: LocalDate
            get() {
                // từ đã thuộc lưu nextReview = ngày nhớ cuối
                val answered = if (mastered) nextReview else nextReview.minusDays(interval(level))
                // từ vừa sai có ngày ôn là hôm nay nên phép trừ trên ra ngày hôm trước
                val lapsed = lapsedAt?.toLocalDate()
                return if (lapses > 0 && lapsed != null && lapsed.isAfter(answered)) lapsed else answered
            }

        /** Lần sai gần nhất (chưa gỡ hết) có phải trong ngày [day] không. */
        fun lapsedOn(day: LocalDate): Boolean = lapsedAt?.toLocalDate() == day
    }

    fun initial(today: LocalDate) = Schedule(0, today.plusDays(INTERVALS[0].toLong()))

    /**
     * Lịch sau một lần trả lời ở phiên Ôn tập hoặc màn hình khoá (AC-8 tới AC-16, AC-18). [s] = null là từ mới.
     * [time] = giờ trả lời trong ngày [today], chỉ dùng khi sai.
     */
    fun practice(s: Schedule?, recall: Recall, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule {
        val at = LocalDateTime.of(today, time)
        if (s == null) return if (recall == Recall.FORGOT) Schedule(0, today, lapses = 1, lapsedAt = at) else initial(today)
        return when (recall) {
            Recall.FORGOT ->
                if (s.lapses == 0) Schedule(lower(s), today, lapses = 1, lapsedAt = at)
                else Schedule(0, today, lapses = minOf(s.lapses + 1, MAX_LAPSES), lapsedAt = at)
            // hôm nay đã trả lời rồi thì không lùi nữa
            Recall.SHAKY -> if (s.lastAnswered == today) s else scheduled(lower(s), today).copy(lapses = s.lapses, lapsedAt = s.lapsedAt)
            Recall.REMEMBERED -> remembered(s, today)
        }
    }

    /**
     * Như [practice] nhưng cho Flash card, bài học và lượt "Gặp lại lần nữa" (AC-17): từ đã sai hôm nay mà giờ làm đúng thì
     * giữ nguyên lịch, vì vừa thấy đáp án xong; từ vẫn nằm trong Ôn tập.
     */
    fun drill(s: Schedule?, recall: Recall, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule =
        if (s != null && recall != Recall.FORGOT && s.lapsedOn(today)) s else practice(s, recall, today, time)

    /** Lịch sau khi học xong bài chủ đề (AC-23); [recall] = null khi từ không được trả lời ở trò nào. */
    fun learn(s: Schedule?, recall: Recall?, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule = when {
        recall != null -> drill(s, recall, today, time)
        s == null -> initial(today)
        else -> s
    }

    /** Lần nhớ vào ngày [today] có tính như đến hạn không: đến hạn thật, hoặc đã đủ khoảng ôn kể từ lúc lên mức (AC-11). */
    fun isReady(s: Schedule, today: LocalDate): Boolean =
        isDue(s, today) || !s.mastered && ChronoUnit.DAYS.between(s.since ?: s.lastAnswered, today) >= interval(s.level)

    /** Chấm từ này vào ngày [today] có được XP không (AC-33). [before] = lịch trước khi chấm, null = từ chưa từng có lịch. */
    fun earnsXp(before: Schedule?, today: LocalDate): Boolean = before == null || !before.lapsedOn(today) && isReady(before, today)

    fun isDue(s: Schedule, today: LocalDate) = !today.isBefore(s.dueOn)

    private fun interval(level: Int): Long = INTERVALS[level.coerceIn(INTERVALS.indices)].toLong()

    private fun scheduled(level: Int, today: LocalDate) = Schedule(level, today.plusDays(interval(level)))

    private fun lower(s: Schedule) = if (s.mastered) INTERVALS.lastIndex else maxOf(s.level - 1, 0)

    private fun remembered(s: Schedule, today: LocalDate): Schedule {
        // từ đã thuộc: ôn sớm hay đúng hạn đều chỉ đếm lại từ hôm nay
        val restarted = if (s.mastered) s.copy(nextReview = today, since = null) else scheduled(s.level, today)
        if (!isReady(s, today)) {
            if (s.mastered) return if (s.nextReview == today) s else restarted
            // ôn sớm chỉ đẩy ngày ôn, phải nhớ ngày lên mức để ôn hằng ngày vẫn lên được mức (AC-11)
            return if (!restarted.nextReview.isAfter(s.nextReview)) s
            else s.copy(nextReview = restarted.nextReview, since = s.since ?: s.lastAnswered)
        }
        return when {
            s.lapses > 0 -> restarted.copy(lapses = s.lapses - 1, lapsedAt = s.lapsedAt.takeIf { s.lapses > 1 })
            s.mastered -> restarted
            s.level >= INTERVALS.lastIndex -> Schedule(s.level, today, mastered = true)
            else -> scheduled(s.level + 1, today)
        }
    }
}
