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

/** Một bài học; [text] là tên bài, viết bằng câu khẳng định tiếng Anh (vd "I can handle a tight deadline."). */
data class Question(
    val id: String,
    val topicId: String,
    val text: String,
    val chunkIds: List<String>,
    val status: LessonStatus = LessonStatus.PUBLISHED,
    /** Thứ tự trong chủ đề (nhỏ đứng trước). */
    val order: Int = 0,
    /** Gợi ý cho phần tự trả lời của bản cũ; không còn hiện ở đâu, giữ để không mất dữ liệu đã nhập. */
    val hint: String = "",
    /** Câu trả lời mẫu của bản cũ, giữ như [hint]. */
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
