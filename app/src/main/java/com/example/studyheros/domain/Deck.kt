package com.example.studyheros.domain

import java.time.LocalDate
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
    fun key(s: String): String = TODO()

    /** Lỗi của tên bộ, null = hợp lệ (AC-2). [editingId] = id bộ đang sửa, "" khi tạo mới. */
    fun validateName(name: String, editingId: String, decks: List<Deck>): String? = TODO()

    /** Lỗi từng ô của form thẻ (AC-6, AC-7). [cards] = thẻ trong cùng bộ, [editingId] = "" khi thêm mới. */
    fun validateCard(text: String, meaning: String, example: String, editingId: String, cards: List<Flashcard>): Notebook.FormErrors = TODO()

    fun stats(cards: List<Flashcard>, today: LocalDate): DeckStats = TODO()

    /** Thẻ của bộ để hiện danh sách: đến hạn (dễ quên nhất trước) → mới → còn nhớ (mức nhớ thấp trước) (AC-32). */
    fun items(cards: List<Flashcard>, today: LocalDate): List<ReviewItem> = TODO()

    /** Thẻ cho một phiên học, tối đa [ReviewPlan.SESSION_SIZE]: đến hạn → mới → còn nhớ xáo trộn (AC-19). */
    fun session(cards: List<Flashcard>, today: LocalDate, rnd: Random = Random.Default): List<ReviewItem> = TODO()

    /** Bộ có đủ thẻ để học bằng [mode] không (AC-20). */
    fun canStudy(cards: List<Flashcard>, mode: StudyMode): Boolean = TODO()
}
