package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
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
    fun fromChunk(c: Chunk, today: LocalDate) = Flashcard(chunkCardId(c.id), c.text, c.meaning, c.topicId, SpacedRepetition.initial(today), c.example)

    /** Chủ đề của thẻ lưu từ bài học tự tạo trong phần Flash card (và từ bộ từ vựng cũ). */
    const val VOCAB_TOPIC = "vocab"

    /** Id thẻ của một từ. Cụm của chủ đề dùng chung một thẻ với phần bài học ([fromChunk]) để không bị trùng; từ đang học từ Sổ tay là chính thẻ đó. */
    fun vocabId(e: VocabEntry) = e.cardId ?: if (e.chunkId != null) chunkCardId(e.chunkId) else "vocab-${e.id}"

    fun fromVocab(e: VocabEntry, today: LocalDate) =
        Flashcard(vocabId(e), e.word, e.meaning, e.topicId.ifEmpty { VOCAB_TOPIC }, SpacedRepetition.initial(today), e.example)

    /**
     * Id các cụm đã học trong [chunks]: có thẻ trong sổ tay ([cardIds], học xong bài thì app tự thêm) hoặc đã luyện ở phần
     * Flash card ([practiced], khoá theo [VocabIds.ofChunk]).
     */
    fun learnedChunks(chunks: List<Chunk>, cardIds: Set<String>, practiced: Set<Int>): Set<String> =
        chunks.filter {
            // từ tự thêm đi qua chuỗi trò chơi: thẻ và lịch ôn khoá theo chính id từ, không theo CRC của cụm
            val own = VocabIds.ownOf(it.id)
            if (own != null) "vocab-$own" in cardIds || own in practiced
            else chunkCardId(it.id) in cardIds || VocabIds.ofChunk(it.id) in practiced
        }.map { it.id }.toSet()

    private fun chunkCardId(chunkId: String) = "chunk-$chunkId"

    fun status(c: Flashcard) = if (c.schedule.mastered) CardStatus.MASTERED else CardStatus.LEARNING

    fun due(cards: List<Flashcard>, today: LocalDate) = cards.filter { SpacedRepetition.isDue(it.schedule, today) }

    /**
     * Tìm theo cụm/nghĩa/ví dụ (không phân biệt hoa thường) và lọc chủ đề/trạng thái; null = không lọc.
     * [dueOn] khác null: chỉ giữ thẻ đến hạn ôn vào ngày đó.
     */
    fun filter(cards: List<Flashcard>, query: String, topicId: String?, status: CardStatus?, dueOn: LocalDate? = null): List<Flashcard> {
        val q = query.trim().lowercase()
        return cards.filter {
            (q.isEmpty() || q in it.text.lowercase() || q in it.meaning.lowercase() || q in it.example.lowercase()) &&
                (topicId == null || it.topicId == topicId) && (status == null || status(it) == status) &&
                (dueOn == null || SpacedRepetition.isDue(it.schedule, dueOn))
        }
    }

    const val MAX_TEXT = 80
    const val MAX_MEANING = 120
    const val MAX_EXAMPLE = 200

    /** Lỗi từng ô của form thêm/sửa thẻ; null = hợp lệ. */
    data class FormErrors(val text: String? = null, val meaning: String? = null, val example: String? = null) {
        val ok get() = text == null && meaning == null && example == null
    }

    /**
     * Kiểm tra form thẻ: cụm và nghĩa bắt buộc, giới hạn độ dài, không trùng cụm với thẻ khác
     * (so không phân biệt hoa thường, bỏ khoảng trắng thừa); ví dụ tuỳ chọn nhưng nếu có thì nên chứa cụm.
     */
    fun validate(text: String, meaning: String, example: String, editingId: String, cards: List<Flashcard>): FormErrors {
        val t = norm(text)
        val dup = t.isNotEmpty() && cards.any { it.id != editingId && norm(it.text) == t }
        return FormErrors(
            text = when {
                t.isEmpty() -> "Nhập cụm từ"
                text.trim().length > MAX_TEXT -> "Tối đa $MAX_TEXT ký tự"
                dup -> "Cụm này đã có trong sổ tay"
                else -> null
            },
            meaning = when {
                meaning.isBlank() -> "Nhập nghĩa"
                meaning.trim().length > MAX_MEANING -> "Tối đa $MAX_MEANING ký tự"
                else -> null
            },
            example = when {
                example.trim().length > MAX_EXAMPLE -> "Tối đa $MAX_EXAMPLE ký tự"
                example.isNotBlank() && t.isNotEmpty() && t !in norm(example) -> "Câu ví dụ nên chứa cụm “${text.trim()}”"
                else -> null
            },
        )
    }

    private fun norm(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")
}
