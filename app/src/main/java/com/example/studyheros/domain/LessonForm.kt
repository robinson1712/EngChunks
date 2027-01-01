package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question

/** Một cụm trong form soạn bài; [variants] gõ cách nhau bởi dấu phẩy (vd "stayed, staying"). */
data class ChunkDraft(
    val id: String,
    val text: String = "",
    val meaning: String = "",
    val example: String = "",
    val exampleVi: String = "",
    val variants: String = "",
    val updatedAt: Long = 0,
) {
    /** Chưa gõ ô nào. */
    val blank get() = text.isBlank() && meaning.isBlank() && example.isBlank() && exampleVi.isBlank() && variants.isBlank()
}

/** Bản nháp bài học đang soạn trong màn Thêm/sửa bài học. [hint], [sampleAnswer]: xem [Question], form không hiện nhưng giữ lại khi lưu. */
data class QuestionDraft(
    val id: String,
    val topicId: String,
    val text: String = "",
    val hint: String = "",
    val sampleAnswer: String = "",
    val status: LessonStatus = LessonStatus.DRAFT,
    val order: Int = 0,
    val chunks: List<ChunkDraft> = emptyList(),
    /** true = câu mới, chưa lưu lần nào. */
    val isNew: Boolean = true,
)

data class ChunkErrors(val text: String? = null, val meaning: String? = null, val example: String? = null, val exampleVi: String? = null) {
    val ok get() = text == null && meaning == null && example == null && exampleVi == null
}

data class LessonErrors(
    val topic: String? = null,
    val text: String? = null,
    val hint: String? = null,
    val sampleAnswer: String? = null,
    val chunkCount: String? = null,
    /** Lỗi theo vị trí cụm trong form. */
    val chunks: Map<Int, ChunkErrors> = emptyMap(),
) {
    val ok get() = topic == null && text == null && hint == null && sampleAnswer == null && chunkCount == null && chunks.isEmpty()
    val count get() = listOfNotNull(topic, text, hint, sampleAnswer, chunkCount).size +
        chunks.values.sumOf { listOfNotNull(it.text, it.meaning, it.example, it.exampleVi).size }
}

/**
 * Kiểm tra form soạn bài theo từng ô. Giới hạn khớp với firebase/firestore.rules (validQuestion, validChunk)
 * để bài đã qua form thì máy chủ cũng nhận.
 */
object LessonForm {
    const val MIN_CHUNKS = 5
    const val MAX_CHUNKS = 10
    const val MIN_TEXT = 5
    const val MAX_TEXT = 200
    const val MAX_HINT = 300
    const val MAX_SAMPLE = 1000
    const val MAX_CHUNK = 80
    const val MAX_MEANING = 120
    const val MAX_EXAMPLE = 200

    // Nhận bản nháp, trả lỗi từng ô (ok = lưu được). Cụm trùng so không kể hoa thường và khoảng trắng, chỉ báo ở cụm đứng sau.
    fun validate(d: QuestionDraft, topicExists: Boolean): LessonErrors {
        val texts = d.chunks.map { norm(it.text) }
        val chunkErrors = d.chunks.mapIndexedNotNull { i, c ->
            val dup = norm(c.text).isNotEmpty() && texts.indexOf(norm(c.text)) != i
            chunk(c, dup).takeUnless { it.ok }?.let { i to it }
        }.toMap()
        return LessonErrors(
            topic = if (!topicExists) "Chọn chủ đề" else null,
            text = when {
                d.text.isBlank() -> "Nhập tên bài học"
                d.text.trim().length < MIN_TEXT -> "Tên bài quá ngắn (ít nhất $MIN_TEXT ký tự)"
                d.text.trim().length > MAX_TEXT -> "Tối đa $MAX_TEXT ký tự"
                else -> null
            },
            hint = if (d.hint.trim().length > MAX_HINT) "Tối đa $MAX_HINT ký tự" else null,
            sampleAnswer = if (d.sampleAnswer.trim().length > MAX_SAMPLE) "Tối đa $MAX_SAMPLE ký tự" else null,
            chunkCount = when {
                d.chunks.size < MIN_CHUNKS -> "Cần ít nhất $MIN_CHUNKS cụm (hiện có ${d.chunks.size})"
                d.chunks.size > MAX_CHUNKS -> "Tối đa $MAX_CHUNKS cụm (hiện có ${d.chunks.size})"
                else -> null
            },
            chunks = chunkErrors,
        )
    }

    // Lỗi của một cụm. Câu ví dụ phải khoét được cụm hoặc biến thể, không chỉ cần có nghĩa.
    fun chunk(c: ChunkDraft, duplicate: Boolean = false): ChunkErrors {
        val model = toChunk(c, "", 0)
        return ChunkErrors(
            text = when {
                c.text.isBlank() -> "Nhập cụm từ"
                c.text.trim().length > MAX_CHUNK -> "Tối đa $MAX_CHUNK ký tự"
                duplicate -> "Cụm bị trùng trong bài này"
                else -> null
            },
            meaning = when {
                c.meaning.isBlank() -> "Nhập nghĩa"
                c.meaning.trim().length > MAX_MEANING -> "Tối đa $MAX_MEANING ký tự"
                else -> null
            },
            example = when {
                c.example.isBlank() -> "Nhập câu ví dụ"
                c.example.trim().length > MAX_EXAMPLE -> "Tối đa $MAX_EXAMPLE ký tự"
                // trò Điền cụm cần khoét được cụm (hoặc một biến thể) ra khỏi câu ví dụ
                c.text.isNotBlank() && FillBlankState.blank(model) == model.example -> "Câu ví dụ phải chứa cụm “${c.text.trim()}” hoặc một biến thể"
                else -> null
            },
            exampleVi = if (c.exampleVi.trim().length > MAX_EXAMPLE) "Tối đa $MAX_EXAMPLE ký tự" else null,
        )
    }

    // Bài đã có -> bản nháp để sửa; biến thể nối lại thành một chuỗi cách nhau bởi dấu phẩy.
    fun fromModel(q: Question, chunks: List<Chunk>) = QuestionDraft(
        q.id, q.topicId, q.text, q.hint, q.sampleAnswer, q.status, q.order,
        chunks.map { ChunkDraft(it.id, it.text, it.meaning, it.example, it.exampleVi, it.variants.joinToString(", "), it.updatedAt) },
        isNew = false,
    )

    /** Đổi bản nháp đã hợp lệ thành model để lưu; mọi chữ được cắt khoảng trắng thừa, [now] ghi vào updatedAt. */
    fun toModels(d: QuestionDraft, now: Long): Pair<Question, List<Chunk>> {
        val chunks = d.chunks.map { toChunk(it, d.topicId, now) }
        val q = Question(d.id, d.topicId, d.text.trim(), chunks.map { it.id }, d.status, d.order, d.hint.trim(), d.sampleAnswer.trim(), now)
        return q to chunks
    }

    private fun toChunk(c: ChunkDraft, topicId: String, now: Long) = Chunk(
        c.id, topicId, c.text.trim(), c.meaning.trim(), c.example.trim(),
        c.variants.split(',').map { it.trim() }.filter { it.isNotEmpty() }, c.exampleVi.trim(), now,
    )

    private fun norm(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")
}
