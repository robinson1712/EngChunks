package com.example.englishstudyapp.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.IsoFields

/** XP: đúng không gợi ý +10, có gợi ý +5, mỗi cụm dùng trong bài nói +5, mỗi thẻ ôn +2. Streak tính theo giờ Việt Nam. */
object XpStreak {
    val VN: ZoneId = ZoneId.of("Asia/Ho_Chi_Minh")
    const val MAX_WEEKLY_WRITE = 100
    /** Nói ngay không qua trò chơi nên được điểm nền cho lượt nói. */
    const val SPEAK_NOW_XP = 10

    fun questionXp(correctWithoutHint: Boolean) = if (correctWithoutHint) 10 else 5

    fun sessionXp(gameResults: List<Boolean>, chunksUsedInSpeech: Int) =
        (if (gameResults.isEmpty()) SPEAK_NOW_XP else gameResults.sumOf { questionXp(it) }) + 5 * chunksUsedInSpeech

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

    fun atRisk(lastStudy: LocalDate?, today: LocalDate) = lastStudy != null && lastStudy == today.minusDays(1)
}
