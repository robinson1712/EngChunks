package com.example.studyheros.domain

import java.time.LocalDate
import kotlin.random.Random

/** Từ vựng trên màn hình khoá: chọn từ, nội dung thông báo và các chu kỳ đổi từ cho người dùng chọn. */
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

    /**
     * Từ tiếp theo: ưu tiên từ đến hạn ôn, rồi từ chưa học (như [Vocab.pick]), tránh lặp lại [lastId];
     * nếu đã thuộc hết thì lấy ngẫu nhiên trong cả bộ từ. Trả null khi bộ từ rỗng.
     */
    fun next(
        all: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate,
        lastId: Int? = null, rnd: Random = Random.Default,
    ): VocabEntry? {
        val candidates = Vocab.pick(all, progress, today, 2, java.util.Random(rnd.nextLong()))
        return candidates.firstOrNull { it.id != lastId }
            ?: all.filter { it.id != lastId }.randomOrNull(rnd)
            ?: all.firstOrNull()
    }
}
