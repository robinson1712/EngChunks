package com.example.studyheros.domain

import com.example.studyheros.data.Chunk
import java.time.LocalDate

/** Thẻ trong sổ tay: lấy từ cụm đã học, từ vựng được lưu ([topicId] = [Notebook.VOCAB_TOPIC]) hoặc người học tự thêm ([topicId] = ""). */
data class Flashcard(
    val id: String,
    val text: String,
    val meaning: String,
    val topicId: String,
    val schedule: SpacedRepetition.Schedule,
    /** Câu ví dụ (tuỳ chọn). */
    val example: String = "",
)

enum class CardStatus(val label: String) { LEARNING("Đang học"), MASTERED("Đã thuộc") }

object Notebook {
    fun fromChunk(c: Chunk, today: LocalDate) = Flashcard("chunk-${c.id}", c.text, c.meaning, c.topicId, SpacedRepetition.initial(today), c.example)

    /** Chủ đề của thẻ lưu từ phần Từ vựng. */
    const val VOCAB_TOPIC = "vocab"

    fun vocabId(e: VocabEntry) = "vocab-${e.id}"

    fun fromVocab(e: VocabEntry, today: LocalDate) = Flashcard(vocabId(e), e.word, e.meaning, VOCAB_TOPIC, SpacedRepetition.initial(today))

    fun status(c: Flashcard) = if (c.schedule.mastered) CardStatus.MASTERED else CardStatus.LEARNING

    fun due(cards: List<Flashcard>, today: LocalDate) = cards.filter { SpacedRepetition.isDue(it.schedule, today) }

    /** Tìm theo cụm/nghĩa (không phân biệt hoa thường) và lọc chủ đề/trạng thái; null = không lọc. */
    fun filter(cards: List<Flashcard>, query: String, topicId: String?, status: CardStatus?): List<Flashcard> {
        val q = query.trim().lowercase()
        return cards.filter {
            (q.isEmpty() || q in it.text.lowercase() || q in it.meaning.lowercase()) &&
                (topicId == null || it.topicId == topicId) && (status == null || status(it) == status)
        }
    }
}
