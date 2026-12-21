package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import java.time.LocalDate

/** Thẻ trong sổ tay: lấy từ cụm đã học hoặc người học tự thêm ([topicId] = "" nếu tự thêm). */
data class Flashcard(
    val id: String,
    val text: String,
    val meaning: String,
    val topicId: String,
    val schedule: SpacedRepetition.Schedule,
)

enum class CardStatus(val label: String) { LEARNING("Đang học"), MASTERED("Đã thuộc") }

object Notebook {
    fun fromChunk(c: Chunk, today: LocalDate) = Flashcard("chunk-${c.id}", c.text, c.meaning, c.topicId, SpacedRepetition.initial(today))

    /** Cụm gốc của thẻ học từ bài (để lấy câu ví dụ); thẻ tự thêm trả null. */
    fun source(c: Flashcard, chunks: List<Chunk>): Chunk? = chunks.find { "chunk-${it.id}" == c.id && it.text == c.text }

    fun status(c: Flashcard) = if (c.schedule.mastered) CardStatus.MASTERED else CardStatus.LEARNING

    fun due(cards: List<Flashcard>, today: LocalDate) = cards.filter { SpacedRepetition.isDue(it.schedule, today) }

    /** Mã lọc gộp mọi chủ đề giao tiếp. */
    const val TALK = "talk"

    /** Tìm theo cụm/nghĩa (không phân biệt hoa thường) và lọc chủ đề/trạng thái; null = không lọc. */
    fun filter(cards: List<Flashcard>, query: String, topicId: String?, status: CardStatus?): List<Flashcard> {
        val q = query.trim().lowercase()
        return cards.filter {
            (q.isEmpty() || q in it.text.lowercase() || q in it.meaning.lowercase()) &&
                (topicId == null || it.topicId == topicId || topicId == TALK && it.topicId.startsWith("$TALK-")) && (status == null || status(it) == status)
        }
    }
}
