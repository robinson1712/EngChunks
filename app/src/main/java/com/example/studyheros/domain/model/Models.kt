package com.example.studyheros.domain.model

/** Trạng thái bài học do admin đặt; người học chỉ thấy bài [PUBLISHED]. */
enum class LessonStatus(val label: String) { DRAFT("Nháp"), PUBLISHED("Đã xuất bản"), HIDDEN("Ẩn") }

data class Topic(
    val id: String,
    val name: String,
    val emoji: String,
    val order: Int,
    val status: LessonStatus = LessonStatus.PUBLISHED,
    val updatedAt: Long = 0,
)

data class Question(
    val id: String,
    val topicId: String,
    val text: String,
    val chunkIds: List<String>,
    val status: LessonStatus = LessonStatus.PUBLISHED,
    /** Thứ tự trong chủ đề (nhỏ đứng trước). */
    val order: Int = 0,
    /** Gợi ý ý trả lời cho phần tự nói, do admin nhập. */
    val hint: String = "",
    /** Câu trả lời mẫu (đáp án tham khảo) cho phần tự nói. */
    val sampleAnswer: String = "",
    val updatedAt: Long = 0,
)

/** [variants]: extra surface forms (irregular verbs) used when matching speech, e.g. "took a break". */
data class Chunk(
    val id: String,
    val topicId: String,
    val text: String,
    val meaning: String,
    val example: String,
    val variants: List<String> = emptyList(),
    /** Nghĩa tiếng Việt của cả câu [example]. */
    val exampleVi: String = "",
    val updatedAt: Long = 0,
)
