package com.example.studyheros.domain

import java.time.LocalDate
import kotlin.random.Random

/** Từ vựng trên màn hình khoá (thông báo và widget): chọn từ, nội dung hiển thị và chu kỳ đổi từ. */
object LockScreenVocab {
    /** Chu kỳ đổi từ (phút) khi người dùng chưa nhập; nhập được số bất kỳ từ [MIN_INTERVAL] đến [MAX_INTERVAL]. */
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
     *
     * [taken] = các từ đang hiện ở chỗ khác, cũng tránh như [lastId]. Không còn từ nào khác thì giữ [lastId]; đến [lastId] cũng nằm
     * trong [taken] (ít từ hơn số chỗ) thì mới lấy trùng, ưu tiên từ khác [lastId].
     */
    fun next(
        all: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate,
        lastId: Int? = null, taken: Set<Int> = emptySet(), rnd: Random = Random.Default,
    ): VocabEntry? {
        val pool = candidates(all, lastId, taken)
        val learning = pool.filter { progress[it.id]?.mastered == false }
        val due = pool.filter { w -> progress[w.id]?.let { SpacedRepetition.isDue(it, today) } == true }
        if (due.isNotEmpty()) return due.sortedWith(compareBy(ReviewPlan.urgency(today)) { progress.getValue(it.id) }).take(10).random(rnd)
        if (learning.size >= MIN_LEARNING) return weighted(learning, progress, today, rnd)
        return pool.filter { it.id !in progress }.randomOrNull(rnd) ?: pool.randomOrNull(rnd)
    }

    /**
     * Từ tiếp theo trong các từ tự chọn [picks]: từ mới và từ dễ quên gặp nhiều hơn. Trả null khi chưa chọn từ nào.
     * [lastId], [taken] tránh như ở [next].
     */
    fun nextPicked(
        picks: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate,
        lastId: Int? = null, taken: Set<Int> = emptySet(), rnd: Random = Random.Default,
    ): VocabEntry? {
        val pool = candidates(picks, lastId, taken)
        return if (pool.isEmpty()) null else weighted(pool, progress, today, rnd)
    }

    /** Các từ được xét khi chọn từ mới, theo thứ tự nhường dần: từ còn trống, [lastId] nếu chưa ai giữ, rồi mới đến lấy trùng. */
    private fun candidates(words: List<VocabEntry>, lastId: Int?, taken: Set<Int>): List<VocabEntry> =
        words.filter { it.id != lastId && it.id !in taken }
            .ifEmpty { words.filter { it.id == lastId && it.id !in taken } }
            .ifEmpty { words.filter { it.id != lastId } }
            .ifEmpty { words }

    /**
     * Đổi từ ở mọi chỗ trong [spots] cùng một lượt (hết chu kỳ, đổi cài đặt). [shown] = id từ đang hiện của từng chỗ, chưa có thì thiếu
     * khoá. [pick] chọn một từ, tránh từ vừa hiện và các từ đã giao cho chỗ khác trong lượt này; trả null khi không có từ nào.
     * Trả về id từ mới của từng chỗ; chỗ không chọn được từ thì không có trong kết quả. Vừa đủ từ cho các chỗ thì hoán vị để
     * không chỗ nào đứng yên.
     */
    fun rotate(spots: List<LockSpot>, shown: Map<LockSpot, Int>, pick: (last: Int?, taken: Set<Int>) -> Int?): Map<LockSpot, Int> {
        val result = LinkedHashMap<LockSpot, Int>()
        for (spot in spots) {
            val last = shown[spot]
            val given = result.values.toSet()
            // trước hết tránh cả từ cũ của chỗ khác; không được thì chỉ tránh từ đã giao trong lượt này
            val avoid = given + spots.filter { it != spot }.mapNotNull { shown[it] }
            result[spot] = pick(last, avoid)?.takeIf { it != last && it !in avoid } ?: pick(last, given) ?: continue
        }
        // chỗ giao sau cùng có thể chỉ còn đúng từ cũ của nó: tráo với một chỗ đã giao
        for (spot in spots) {
            val word = result[spot] ?: continue
            if (word != shown[spot]) continue
            val other = result.keys.firstOrNull { it != spot && result[it] != word && shown[it] != word } ?: continue
            result[spot] = result.getValue(other)
            result[other] = word
        }
        return result
    }

    /** Chọn ngẫu nhiên với trọng số là khả năng đã quên (từ mới = 1). */
    private fun weighted(words: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate, rnd: Random): VocabEntry {
        val weights = words.map { w -> progress[w.id]?.let { 1 - ForgettingCurve.retention(it, today) + 0.05 } ?: 1.0 }
        var r = rnd.nextDouble() * weights.sum()
        words.forEachIndexed { i, w -> r -= weights[i]; if (r < 0) return w }
        return words.last()
    }
}
