package com.example.studyheros.domain

import java.time.LocalDate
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

/**
 * Một mục trong phiên ôn: thẻ sổ tay ([card]), từ vựng ([vocab]) hoặc cả hai khi từ vựng cũng được lưu trong sổ tay.
 * [schedule] = lịch ôn dùng để ước lượng mức nhớ; null = từ mới chưa học.
 */
data class ReviewItem(val card: Flashcard?, val vocab: VocabEntry?, val schedule: SpacedRepetition.Schedule?) {
    val text get() = vocab?.word ?: card?.text.orEmpty()
    val meaning get() = vocab?.meaning ?: card?.meaning.orEmpty()
    val isNew get() = schedule == null

    /** Id từ vựng dạng chuỗi; mục chỉ có thẻ thì là id thẻ. */
    val id: String get() = vocab?.id?.toString() ?: card?.id.orEmpty()
}

/** Chọn và xếp thứ tự các mục cần ôn cho từng nhánh. */
object ReviewPlan {
    /** Số mục tối đa của một phiên app gợi ý; còn thì ôn tiếp phiên sau. */
    const val SESSION_SIZE = 20

    /** Số từ tự chọn tối đa. */
    const val MAX_PICKS = 50

    /** Nhánh app gợi ý: thẻ đến hạn + từ đã học đến hạn (từ có trong cả hai thì gộp một), dễ quên nhất trước. */
    fun smart(dueCards: List<Flashcard>, words: Map<Int, VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate): List<ReviewItem> {
        val cards = dueCards.associateBy { it.id }
        val vocab = progress.filterValues { SpacedRepetition.isDue(it, today) }.mapNotNull { (id, s) ->
            words[id]?.let { w -> ReviewItem(cards[Notebook.vocabId(w)], w, s) }
        }
        val merged = vocab.mapNotNull { it.card?.id }.toSet()
        return (vocab + dueCards.filter { it.id !in merged }.map { ReviewItem(it, null, it.schedule) })
            .sortedBy { ForgettingCurve.retention(it.schedule!!, today) }
    }

    /** Số mục của [smart]; tiến độ của từ không còn trong [words] thì không tính. */
    fun smartCount(dueCardIds: Set<String>, words: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate): Int {
        val vocab = words.filter { w -> progress[w.id]?.let { SpacedRepetition.isDue(it, today) } == true }.map(Notebook::vocabId)
        return (dueCardIds + vocab).size
    }

    /** Nhánh tự chọn: từ đến hạn trước (dễ quên nhất đầu tiên), rồi từ mới, rồi các từ còn nhớ theo thứ tự ngẫu nhiên. */
    fun picked(picks: List<VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate, rnd: Random = Random.Default): List<ReviewItem> =
        order(picks.map { ReviewItem(null, it, progress[it.id]) }, today) { it.shuffled(rnd) }

    /** Đến hạn (dễ quên nhất trước) → mới → còn nhớ (xếp theo [arrangeKnown]); dùng chung cho từ tự chọn và bộ thẻ. */
    internal fun order(items: List<ReviewItem>, today: LocalDate, arrangeKnown: (List<ReviewItem>) -> List<ReviewItem>): List<ReviewItem> {
        val (due, rest) = items.partition { it.schedule != null && SpacedRepetition.isDue(it.schedule, today) }
        val (new, known) = rest.partition { it.isNew }
        return due.sortedBy { ForgettingCurve.retention(it.schedule!!, today) } + new + arrangeKnown(known)
    }

    /** Từ đã học, dễ quên nhất trước. */
    fun byRetention(words: Map<Int, VocabEntry>, progress: Map<Int, SpacedRepetition.Schedule>, today: LocalDate): List<ReviewItem> =
        progress.mapNotNull { (id, s) -> words[id]?.let { ReviewItem(null, it, s) } }
            .sortedWith(compareBy({ ForgettingCurve.retention(it.schedule!!, today) }, { it.vocab!!.id }))

    /** Từ mới app gợi ý: [n] từ chưa học, cố định theo [seed] để danh sách không nhảy khi đang chọn. */
    fun suggestNew(all: List<VocabEntry>, learned: Set<Int>, seed: Long, n: Int = 30): List<VocabEntry> =
        all.shuffled(Random(seed)).asSequence().filter { it.id !in learned }.take(n).toList()
}
