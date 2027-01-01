package com.example.studyheros.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** Hai nhánh của phần Ôn tập. */
enum class ReviewMode {
    /** App gợi ý: thẻ và từ đã học sắp quên theo đường cong lãng quên. */
    SMART,
    /** Từ người học tự chọn. */
    PICKED;

    companion object {
        fun of(name: String): ReviewMode = entries.firstOrNull { it.name == name } ?: SMART
    }
}

/** Một từ trong phiên ôn. [schedule] = lịch ôn dùng để ước lượng mức nhớ; null = từ mới chưa học. */
data class ReviewItem(val word: VocabEntry, val schedule: SpacedRepetition.Schedule?) {
    val text get() = word.word
    val meaning get() = word.meaning
    val isNew get() = schedule == null
}

/** Chọn và xếp thứ tự các mục cần ôn cho từng nhánh. */
object ReviewPlan {
    /** Số mục tối đa của một phiên app gợi ý; còn thì ôn tiếp phiên sau. */
    const val SESSION_SIZE = 20

    /** Số từ tự chọn tối đa. */
    const val MAX_PICKS = 50

    /**
     * Thứ tự cần ôn, gấp nhất trước: từ còn lần sai đứng trước mọi từ chỉ đến hạn theo lịch; trong mỗi nhóm thì độ nhớ thấp trước,
     * bằng nhau thì sai gần đây hơn đứng trước.
     */
    fun urgency(today: LocalDate): Comparator<SpacedRepetition.Schedule> =
        compareBy<SpacedRepetition.Schedule> { if (it.lapses > 0) 0 else 1 }
            .thenBy { ForgettingCurve.retention(it, today) }
            .thenByDescending { it.lapsedAt }

    /** Lý do hiện dưới tên từ ở màn Ôn tập, ví dụ "Sai 2 lần", "Trễ 3 ngày". */
    fun reason(s: SpacedRepetition.Schedule, today: LocalDate): String {
        if (s.lapses >= SpacedRepetition.MAX_LAPSES) return "Sai từ ${SpacedRepetition.MAX_LAPSES} lần"
        if (s.lapses > 0) return "Sai ${s.lapses} lần"
        if (s.mastered) return if (SpacedRepetition.isDue(s, today)) "Đã thuộc, kiểm tra lại" else "Đã thuộc"
        return dueText(s, today)
    }

    /** Còn bao lâu tới ngày ôn, kể cả từ đã thuộc hoặc còn lần sai: "Trễ 3 ngày", "Đến hạn hôm nay", "Ôn sau 7 ngày". */
    fun dueText(s: SpacedRepetition.Schedule, today: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, s.dueOn)
        return when {
            days == 0L -> "Đến hạn hôm nay"
            days < 0 -> "Trễ ${-days} ngày"
            else -> "Ôn sau $days ngày"
        }
    }

    /** Nhánh app gợi ý: các từ đến hạn trong [words], xếp theo [urgency]. */
    fun smart(words: List<VocabEntry>, schedules: Map<Int, SpacedRepetition.Schedule>, today: LocalDate): List<ReviewItem> =
        words.mapNotNull { w -> schedules[w.id]?.takeIf { SpacedRepetition.isDue(it, today) }?.let { ReviewItem(w, it) } }
            .sortedWith(compareBy(urgency(today)) { it.schedule!! })

    /** Nhánh tự chọn: từ đến hạn trước (theo [urgency]), rồi từ mới, rồi các từ còn nhớ theo thứ tự ngẫu nhiên. */
    fun picked(picks: List<VocabEntry>, schedules: Map<Int, SpacedRepetition.Schedule>, today: LocalDate, rnd: Random = Random.Default): List<ReviewItem> {
        val items = picks.map { ReviewItem(it, schedules[it.id]) }
        val (due, rest) = items.partition { it.schedule != null && SpacedRepetition.isDue(it.schedule, today) }
        val (new, known) = rest.partition { it.isNew }
        return due.sortedWith(compareBy(urgency(today)) { it.schedule!! }) + new + known.shuffled(rnd)
    }

    /** Từ đã học, dễ quên nhất trước. */
    fun byRetention(words: List<VocabEntry>, schedules: Map<Int, SpacedRepetition.Schedule>, today: LocalDate): List<ReviewItem> =
        words.mapNotNull { w -> schedules[w.id]?.let { ReviewItem(w, it) } }
            .sortedWith(compareBy({ ForgettingCurve.retention(it.schedule!!, today) }, { it.word.id }))

    /**
     * Từ đã học chia theo mức cho biểu đồ "Mức ghi nhớ": mỗi khoảng ôn trong [SpacedRepetition.INTERVALS] một nhóm, nhóm cuối là từ
     * đã thuộc. Nhóm không có từ vẫn có mặt (rỗng). Trong nhóm thì từ đến hạn sớm đứng trước, cùng ngày thì theo bảng chữ cái.
     */
    fun byLevel(words: List<VocabEntry>, schedules: Map<Int, SpacedRepetition.Schedule>): List<List<ReviewItem>> {
        val mastered = SpacedRepetition.INTERVALS.size
        val levels = words.distinctBy { it.id }.mapNotNull { w -> schedules[w.id]?.let { ReviewItem(w, it) } }
            .sortedWith(compareBy({ it.schedule!!.dueOn }, { it.text.lowercase() }))
            .groupBy { item -> item.schedule!!.let { if (it.mastered) mastered else it.level.coerceIn(SpacedRepetition.INTERVALS.indices) } }
        return (0..mastered).map { levels[it].orEmpty() }
    }

    /** Từ mới app gợi ý: [n] từ chưa học, cố định theo [seed] để danh sách không nhảy khi đang chọn. */
    fun suggestNew(all: List<VocabEntry>, learned: Set<Int>, seed: Long, n: Int = 30): List<VocabEntry> =
        all.shuffled(Random(seed)).asSequence().filter { it.id !in learned }.take(n).toList()
}
