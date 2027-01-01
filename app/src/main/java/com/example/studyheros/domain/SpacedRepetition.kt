package com.example.studyheros.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

// THUẬT TOÁN LẶP LẠI NGẮT QUÃNG, ĐỌC TỪ ĐÂY
// Ý chính: nhớ thì lâu hơn mới hỏi lại, quên thì hỏi lại ngay.
//
// File này quyết định KHI NÀO một từ được ôn lại. Nó không đọc, không ghi database:
// nhận lịch cũ và kết quả trả lời, trả về lịch mới. ScheduleStore là nơi lưu lịch đó vào bảng vocab_progress.
//
// Một vòng: trả lời -> tính lịch mới -> tới ngày hẹn (isDue) thì từ hiện ở Ôn tập -> trả lời tiếp.
// Thứ tự hỏi giữa các từ đã đến hạn là việc của ReviewPlan.urgency (có dùng ForgettingCurve), không phải của file này.
//
// Ví dụ một từ:
//   1/1   học mới       -> LV1, hẹn 2/1
//   2/1   nhớ           -> LV2, hẹn 5/1   (cách 3 ngày)
//   5/1   nhớ           -> LV3, hẹn 12/1  (cách 7 ngày)
//   12/1  quên          -> LV2, nợ 1 lần sai, ôn ngay 12/1
//   13/1  nhớ           -> vẫn LV2, hết nợ, hẹn 16/1
// Trong code level đếm từ 0, nên level 0 chính là LV1.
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
    // Số ngày chờ của 4 mức: LV1 = 1 ngày, LV2 = 3, LV3 = 7, LV4 = 14. Đây là phần "ngắt quãng".
    // Đang LV4 mà nhớ đúng hạn thì thành "Đã thuộc".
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

    // Từ mới vào sổ: LV1, hẹn ngày mai.
    fun initial(today: LocalDate) = Schedule(0, today.plusDays(INTERVALS[0].toLong()))

    // HÀM CHÍNH: nhìn kết quả trả lời rồi chọn lịch mới.
    // s = lịch đang có trong sổ (null = từ chưa có trong sổ), recall = kết quả vừa trả lời.
    /**
     * Lịch sau một lần trả lời ở phiên Ôn tập hoặc màn hình khoá (AC-8 tới AC-16, AC-18). [s] = null là từ mới.
     * [time] = giờ trả lời trong ngày [today], chỉ dùng khi sai.
     */
    fun practice(s: Schedule?, recall: Recall, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule {
        val at = LocalDateTime.of(today, time)
        // Từ mới: quên thì đến hạn ngay hôm nay và ghi 1 lần sai; còn lại hẹn ngày mai.
        if (s == null) return if (recall == Recall.FORGOT) Schedule(0, today, lapses = 1, lapsedAt = at) else initial(today)
        return when (recall) {
            // QUÊN: ngày hẹn = hôm nay, tức là phải ôn ngay.
            //  - chưa nợ lần nào: xuống 1 mức, nợ 1
            //  - đang nợ sẵn: về LV1, nợ thêm 1 (tối đa MAX_LAPSES)
            Recall.FORGOT ->
                if (s.lapses == 0) Schedule(lower(s), today, lapses = 1, lapsedAt = at)
                else Schedule(0, today, lapses = minOf(s.lapses + 1, MAX_LAPSES), lapsedAt = at)
            // hôm nay đã trả lời rồi thì không lùi nữa
            Recall.SHAKY -> if (s.lastAnswered == today) s else scheduled(lower(s), today).copy(lapses = s.lapses, lapsedAt = s.lapsedAt)
            // NHỚ: xử lý trong hàm remembered ở cuối file.
            // (Nhánh CHƯA CHẮC ở trên: xuống 1 mức và giữ nguyên số nợ; hôm nay đã trả lời rồi thì không xuống nữa.)
            Recall.REMEMBERED -> remembered(s, today)
        }
    }

    // Cửa vào khi LUYỆN: sáng vừa quên, giờ làm đúng thì không tính (vì vừa xem đáp án). Còn lại y như practice.
    /**
     * Như [practice] nhưng cho Flash card, bài học và lượt "Gặp lại lần nữa" (AC-17): từ đã sai hôm nay mà giờ làm đúng thì
     * giữ nguyên lịch, vì vừa thấy đáp án xong; từ vẫn nằm trong Ôn tập.
     */
    fun drill(s: Schedule?, recall: Recall, today: LocalDate, time: LocalTime = LocalTime.now(XpStreak.VN)): Schedule =
        if (s != null && recall != Recall.FORGOT && s.lapsedOn(today)) s else practice(s, recall, today, time)

    // Cửa vào khi HỌC XONG BÀI CHỦ ĐỀ:
    //  - từ có trả lời: tính như drill
    //  - từ mới mà không được hỏi (bỏ qua): vẫn cho vào sổ
    //  - từ cũ mà không được hỏi: giữ nguyên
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

    // Đến hạn khi hôm nay >= ngày hẹn. Đây là điều kiện DUY NHẤT để một từ vào danh sách cần ôn.
    fun isDue(s: Schedule, today: LocalDate) = !today.isBefore(s.dueOn)

    private fun interval(level: Int): Long = INTERVALS[level.coerceIn(INTERVALS.indices)].toLong()

    // Đặt lịch: ngày hẹn = hôm nay + số ngày của mức.
    private fun scheduled(level: Int, today: LocalDate) = Schedule(level, today.plusDays(interval(level)))

    // Xuống 1 mức, thấp nhất là LV1. Từ "Đã thuộc" thì rớt về LV4.
    private fun lower(s: Schedule) = if (s.mastered) INTERVALS.lastIndex else maxOf(s.level - 1, 0)

    // Khi trả lời NHỚ. Đi theo 2 bước: ôn sớm hay đã đủ ngày, rồi mới tính lên mức.
    private fun remembered(s: Schedule, today: LocalDate): Schedule {
        // từ đã thuộc: ôn sớm hay đúng hạn đều chỉ đếm lại từ hôm nay
        // restarted = lịch nếu đếm lại từ hôm nay ở đúng mức hiện tại.
        val restarted = if (s.mastered) s.copy(nextReview = today, since = null) else scheduled(s.level, today)
        // BƯỚC 1, ÔN SỚM (chưa đủ ngày): không lên mức, chỉ có thể dời ngày hẹn ra xa hơn.
        // Nhờ vậy bấm "nhớ" liên tục trong một ngày không leo mức được.
        if (!isReady(s, today)) {
            if (s.mastered) return if (s.nextReview == today) s else restarted
            // ôn sớm chỉ đẩy ngày ôn, phải nhớ ngày lên mức để ôn hằng ngày vẫn lên được mức (AC-11)
            return if (!restarted.nextReview.isAfter(s.nextReview)) s
            else s.copy(nextReview = restarted.nextReview, since = s.since ?: s.lastAnswered)
        }
        return when {
            // BƯỚC 2, ĐÃ ĐỦ NGÀY, xét lần lượt từ trên xuống:
            //  - còn nợ lần sai: trả 1 nợ, chưa lên mức
            s.lapses > 0 -> restarted.copy(lapses = s.lapses - 1, lapsedAt = s.lapsedAt.takeIf { s.lapses > 1 })
            //  - đã thuộc: đếm lại từ hôm nay
            s.mastered -> restarted
            //  - đang LV4: thành "Đã thuộc"
            s.level >= INTERVALS.lastIndex -> Schedule(s.level, today, mastered = true)
            //  - bình thường: lên 1 mức, hẹn xa hơn
            else -> scheduled(s.level + 1, today)
        }
    }
}
