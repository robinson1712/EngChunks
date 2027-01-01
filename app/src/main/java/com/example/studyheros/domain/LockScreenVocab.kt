package com.example.studyheros.domain

import java.time.LocalDate
import kotlin.random.Random

/** Từ vựng trên màn hình khoá (thông báo và widget): chọn từ, nội dung hiển thị và các chu kỳ đổi từ cho người dùng chọn. */
object LockScreenVocab {
    /** Các chu kỳ đổi từ có sẵn (phút); người dùng còn tự nhập được số bất kỳ từ [MIN_INTERVAL] đến [MAX_INTERVAL]. */
    val INTERVALS = listOf(15, 30, 60, 180)
    const val DEFAULT_INTERVAL = 30

    const val MIN_INTERVAL = 1
    /** Mỗi ngày đổi từ ít nhất một lần. */
    const val MAX_INTERVAL = 24 * 60

    /** Chu kỳ viết bằng chữ: "45 phút", "2 giờ", "1 giờ 30 phút". */
    fun label(minutes: Int): String = when {
        minutes < 60 -> "$minutes phút"
        minutes % 60 == 0 -> "${minutes / 60} giờ"
        else -> "${minutes / 60} giờ ${minutes % 60} phút"
    }

    /** Chu kỳ hợp lệ gần nhất với [minutes]: trong khoảng thì giữ nguyên, ngoài khoảng (giá trị lạ trong cài đặt) thì lấy đầu mút. */
    fun normalize(minutes: Int): Int = minutes.coerceIn(MIN_INTERVAL, MAX_INTERVAL)

    /** Số phút người dùng nhập ở [text]; null khi trống, có ký tự khác chữ số 0–9 hoặc ngoài khoảng cho phép. */
    fun parseInterval(text: String): Int? {
        // toIntOrNull nhận cả "+20" và chữ số của hệ chữ khác nên phải tự lọc trước
        if (text.any { it !in '0'..'9' }) return null
        return text.toIntOrNull()?.takeIf { it in MIN_INTERVAL..MAX_INTERVAL }
    }

    /** Đủ từng này từ đang học thì chỉ xoay vòng từ đã học; ít hơn thì xen từ mới. */
    private const val MIN_LEARNING = 5

    /**
     * Từ tiếp theo do app gợi ý, tránh lặp lại [lastId]: từ đến hạn ôn, kể cả từ đã thuộc tới hạn kiểm tra lại (một trong 10 từ cần
     * ôn gấp nhất theo [ReviewPlan.urgency]), rồi từ đang học (càng dễ quên càng hay gặp); chưa học đủ [MIN_LEARNING] từ thì lấy từ
     * mới; đã thuộc hết thì ngẫu nhiên trong cả bộ từ. Trả null khi bộ từ rỗng.
     */
    fun next(
        all: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate,
        lastId: Int? = null, rnd: Random = Random.Default,
    ): VocabEntry? {
        val learning = all.filter { it.id != lastId && progress[it.id]?.mastered == false }
        val due = all.filter { w -> w.id != lastId && progress[w.id]?.let { SpacedRepetition.isDue(it, today) } == true }
        if (due.isNotEmpty()) return due.sortedWith(compareBy(ReviewPlan.urgency(today)) { progress.getValue(it.id) }).take(10).random(rnd)
        if (learning.size >= MIN_LEARNING) return weighted(learning, progress, today, rnd)
        return all.filter { it.id != lastId && it.id !in progress }.randomOrNull(rnd)
            ?: all.filter { it.id != lastId }.randomOrNull(rnd)
            ?: all.firstOrNull()
    }

    /** Từ tiếp theo trong các từ tự chọn [picks]: từ mới và từ dễ quên gặp nhiều hơn. Trả null khi chưa chọn từ nào. */
    fun nextPicked(
        picks: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate,
        lastId: Int? = null, rnd: Random = Random.Default,
    ): VocabEntry? {
        val others = picks.filter { it.id != lastId }
        return if (others.isEmpty()) picks.firstOrNull() else weighted(others, progress, today, rnd)
    }

    /** Chọn ngẫu nhiên với trọng số là khả năng đã quên (từ mới = 1). */
    private fun weighted(words: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate, rnd: Random): VocabEntry {
        val weights = words.map { w -> progress[w.id]?.let { 1 - ForgettingCurve.retention(it, today) + 0.05 } ?: 1.0 }
        var r = rnd.nextDouble() * weights.sum()
        words.forEachIndexed { i, w -> r -= weights[i]; if (r < 0) return w }
        return words.last()
    }
}
