package com.example.studyheros.domain

import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Bộ thẻ người học tự tạo. Thẻ trong bộ là [Flashcard] bình thường có topicId = [id], nên lịch ôn, "Ôn hôm nay",
 * nhắc ôn và đồng bộ thẻ dùng lại nguyên phần sổ tay.
 */
data class Deck(val id: String, val name: String)

/** Ba chế độ học dùng chung cho bộ từ có sẵn và bộ thẻ tự tạo. */
enum class StudyMode {
    FLASHCARD, MATCH, TYPING;

    companion object {
        fun of(name: String): StudyMode = entries.firstOrNull { it.name == name } ?: FLASHCARD
    }
}

/**
 * Số liệu một bộ (AC-5, AC-31). [memory] = mức nhớ trung bình 0–100 của các thẻ đã học, null nếu chưa học thẻ nào.
 * [nextReview] = ngày ôn gần nhất trong các thẻ đã học và chưa thuộc, null nếu không có.
 */
data class DeckStats(val total: Int, val fresh: Int, val due: Int, val mastered: Int, val memory: Int?, val nextReview: LocalDate?)

/** Luật của bộ thẻ tự tạo: kiểm tra form, số liệu, thứ tự thẻ và cách chọn thẻ cho một phiên học. */
object Decks {
    const val ID_PREFIX = "deck-"
    const val MAX_NAME = 60
    const val MAX_CARDS = 500

    // khớp giới hạn trong firestore.rules (validCard); dài hơn thì thẻ không đồng bộ được
    const val MAX_TEXT = 200
    const val MAX_MEANING = 500
    const val MAX_EXAMPLE = 500

    /** Khoá so trùng: bỏ khoảng trắng thừa, không phân biệt hoa thường. */
    fun key(s: String): String = Notebook.norm(s)

    /** Lỗi của tên bộ, null = hợp lệ (AC-2). [editingId] = id bộ đang sửa, "" khi tạo mới. */
    fun validateName(name: String, editingId: String, decks: List<Deck>): String? = when {
        name.isBlank() -> "Nhập tên bộ"
        name.trim().length > MAX_NAME -> "Tối đa $MAX_NAME ký tự"
        decks.any { it.id != editingId && key(it.name) == key(name) } -> "Đã có bộ tên này"
        else -> null
    }

    /** Lỗi từng ô của form thẻ (AC-6, AC-7). [cards] = thẻ trong cùng bộ, [editingId] = "" khi thêm mới. */
    fun validateCard(text: String, meaning: String, example: String, editingId: String, cards: List<Flashcard>): Notebook.FormErrors {
        val t = key(text)
        return Notebook.FormErrors(
            text = when {
                t.isEmpty() -> "Nhập mặt trước"
                text.trim().length > MAX_TEXT -> "Tối đa $MAX_TEXT ký tự"
                cards.any { it.id != editingId && key(it.text) == t } -> "Mặt trước này đã có trong bộ"
                else -> null
            },
            meaning = when {
                meaning.isBlank() -> "Nhập mặt sau"
                meaning.trim().length > MAX_MEANING -> "Tối đa $MAX_MEANING ký tự"
                else -> null
            },
            example = if (example.trim().length > MAX_EXAMPLE) "Tối đa $MAX_EXAMPLE ký tự" else null,
        )
    }

    fun stats(cards: List<Flashcard>, today: LocalDate): DeckStats {
        val learned = cards.map { it.schedule }.filterNot { it.isNew }
        return DeckStats(
            total = cards.size,
            fresh = cards.size - learned.size,
            due = Notebook.due(cards, today).size,
            mastered = learned.count { it.mastered },
            memory = if (learned.isEmpty()) null else (learned.map { ForgettingCurve.retention(it, today) }.average() * 100).roundToInt(),
            nextReview = learned.filterNot { it.mastered }.minOfOrNull { it.nextReview },
        )
    }

    /** Thẻ của bộ để hiện danh sách: đến hạn (dễ quên nhất trước) → mới → còn nhớ (mức nhớ thấp trước) (AC-32). */
    fun items(cards: List<Flashcard>, today: LocalDate): List<ReviewItem> = ReviewPlan.order(cards.map(::item), today) { known ->
        known.sortedBy { ForgettingCurve.retention(it.schedule!!, today) }
    }

    /** Thẻ cho một phiên học, tối đa [ReviewPlan.SESSION_SIZE]: đến hạn → mới → còn nhớ xáo trộn (AC-19). */
    fun session(cards: List<Flashcard>, today: LocalDate, rnd: Random = Random.Default): List<ReviewItem> =
        ReviewPlan.order(cards.map(::item), today) { it.shuffled(rnd) }.take(ReviewPlan.SESSION_SIZE)

    /** Bộ có đủ thẻ để học bằng [mode] không (AC-20). */
    fun canStudy(cards: List<Flashcard>, mode: StudyMode): Boolean =
        if (mode == StudyMode.MATCH) cards.distinctBy { key(it.meaning) }.size >= 2 else cards.isNotEmpty()

    private fun item(c: Flashcard) = ReviewItem(c, null, c.schedule.takeUnless { it.isNew })
}
