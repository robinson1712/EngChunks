package com.example.studyheros.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.IsoFields

/** XP: đúng không gợi ý +10, có gợi ý +5, mỗi cụm dùng trong bài nói +5, mỗi thẻ ôn +2. Streak tính theo giờ Việt Nam. */
object XpStreak {
    val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    const val MAX_WEEKLY_WRITE = 100

    fun questionXp(correctWithoutHint: Boolean) = if (correctWithoutHint) 10 else 5

    fun sessionXp(gameResults: List<Boolean>, chunksUsedInSpeech: Int) =
        gameResults.sumOf { questionXp(it) } + 5 * chunksUsedInSpeech

    fun reviewXp(cardsReviewed: Int) = 2 * cardsReviewed

    /** Mỗi lần ghi điểm tuần lên Firestore chỉ được tăng tối đa 100 (khớp Security Rules). */
    fun weeklyDelta(xp: Int) = xp.coerceIn(0, MAX_WEEKLY_WRITE)

    fun vnDate(instant: Instant): LocalDate = instant.atZone(VN).toLocalDate()

    fun weekId(date: LocalDate) = "%d-W%02d".format(date.get(IsoFields.WEEK_BASED_YEAR), date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR))

    /** Streak sau khi hôm nay có học hoặc ôn. */
    fun onStudied(current: Int, lastStudy: LocalDate?, today: LocalDate): Int = when {
        lastStudy == null -> 1
        lastStudy == today -> maxOf(current, 1)
        lastStudy == today.minusDays(1) -> current + 1
        else -> 1
    }

    /** Streak để hiển thị: mất nếu đã bỏ lỡ cả ngày hôm qua. */
    fun displayStreak(current: Int, lastStudy: LocalDate?, today: LocalDate) =
        if (lastStudy != null && !lastStudy.isBefore(today.minusDays(1))) current else 0

    // hôm qua có học mà hôm nay chưa: Trang chủ nhắc học để không mất chuỗi
    fun atRisk(lastStudy: LocalDate?, today: LocalDate) = lastStudy != null && lastStudy == today.minusDays(1)

    const val CHAIN_COLS = 3
    const val CHAIN_ROWS = 7
    const val CHAIN_SIZE = CHAIN_COLS * CHAIN_ROWS

    /** Số ô xanh trong chuỗi 21 ô: streak lặp lại theo vòng, đủ vòng thì hiện đầy (không về 0). Hiện không màn nào dùng. */
    fun chainFilled(streak: Int) = when {
        streak <= 0 -> 0
        streak % CHAIN_SIZE == 0 -> CHAIN_SIZE
        else -> streak % CHAIN_SIZE
    }

    /** Ô thứ [step] (0 = ngày đầu vòng) trên đường rắn: cột chẵn đi từ dưới lên, cột lẻ từ trên xuống. Trả về (cột, hàng tính từ trên). */
    fun chainCell(step: Int): Pair<Int, Int> {
        val col = step / CHAIN_ROWS
        val i = step % CHAIN_ROWS
        return col to (if (col % 2 == 0) CHAIN_ROWS - 1 - i else i)
    }
}
