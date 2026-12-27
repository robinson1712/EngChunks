package com.example.studyheros.domain

import java.time.LocalDate
import kotlin.random.Random

/** Từ vựng trên màn hình khoá (thông báo và widget): chọn từ, nội dung hiển thị và các chu kỳ đổi từ cho người dùng chọn. */
object LockScreenVocab {
    /** Chu kỳ đổi từ (phút); WorkManager không chạy định kỳ dưới 15 phút. */
    val INTERVALS = listOf(15, 30, 60, 180)
    const val DEFAULT_INTERVAL = 30

    fun label(minutes: Int): String = if (minutes < 60) "$minutes phút" else "${minutes / 60} giờ"

    /** Chu kỳ hợp lệ gần nhất với [minutes] (giá trị cũ/lạ trong cài đặt vẫn dùng được). */
    fun normalize(minutes: Int): Int = INTERVALS.minBy { kotlin.math.abs(it - minutes) }

    /** Dòng tiêu đề: từ, phiên âm và từ loại nếu có, ví dụ "abandon /əˈbændən/ (v)". */
    fun title(e: VocabEntry): String = buildString {
        append(e.word)
        if (e.ipa.isNotBlank()) append(" /").append(e.ipa.trim('/', ' ')).append('/')
        if (e.pos.isNotBlank()) append(" (").append(e.pos).append(')')
    }

    /** Đủ từng này từ đang học thì chỉ xoay vòng từ đã học; ít hơn thì xen từ mới. */
    private const val MIN_LEARNING = 5

    /**
     * Từ tiếp theo do app gợi ý, tránh lặp lại [lastId]: từ đến hạn ôn (một trong 10 từ dễ quên nhất), rồi từ đang học
     * (càng dễ quên càng hay gặp), chưa học đủ [MIN_LEARNING] từ thì lấy từ mới; đã thuộc hết thì ngẫu nhiên trong cả bộ từ.
     * Trả null khi bộ từ rỗng.
     */
    fun next(
        all: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate,
        lastId: Int? = null, rnd: Random = Random.Default,
    ): VocabEntry? {
        val learning = all.filter { it.id != lastId && progress[it.id]?.mastered == false }
        val due = learning.filter { SpacedRepetition.isDue(progress.getValue(it.id), today) }
        if (due.isNotEmpty()) return due.sortedBy { ForgettingCurve.retention(progress.getValue(it.id), today) }.take(10).random(rnd)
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
