package com.example.studyheros.domain.model

/**
 * Toàn bộ nội dung bài học tại một thời điểm (đọc từ database). Người học chỉ thấy câu hỏi [LessonStatus.PUBLISHED]
 * thuộc chủ đề đã xuất bản; chủ đề không còn câu nào xuất bản thì ẩn khỏi người học.
 */
class ContentSnapshot(topics: List<Topic>, questions: List<Question>, chunks: List<Chunk>) {
    val allTopics: List<Topic> = topics.sortedBy { it.order }
    val allQuestions: List<Question> = questions.sortedWith(compareBy({ it.topicId }, { it.order }, { it.id }))
    val allChunks: List<Chunk> = chunks

    private val chunkById = chunks.associateBy { it.id }
    private val questionById = questions.associateBy { it.id }
    private val topicById = topics.associateBy { it.id }

    private fun visible(q: Question) = q.status == LessonStatus.PUBLISHED && topicById[q.topicId]?.status == LessonStatus.PUBLISHED

    /** Chủ đề người học thấy: đã xuất bản và có ít nhất một câu hỏi đã xuất bản. */
    val topics: List<Topic> = allTopics.filter { t -> t.status == LessonStatus.PUBLISHED && questions.any { it.topicId == t.id && visible(it) } }

    fun questions(topicId: String): List<Question> = allQuestions.filter { it.topicId == topicId && visible(it) }

    /** Câu hỏi người học mở được; bài đã ẩn trả về null. */
    fun question(id: String): Question? = questionById[id]?.takeIf(::visible)

    /** Câu hỏi bất kể trạng thái, cho nút lùi và việc gộp nội dung (bài đã ẩn vẫn cần tra được). */
    fun anyQuestion(id: String): Question? = questionById[id]

    fun topic(id: String): Topic? = topicById[id]

    fun chunk(id: String): Chunk? = chunkById[id]

    /** Các cụm khác nhau dùng trong những câu hỏi đang xuất bản của chủ đề (nhiều câu hỏi dùng chung cụm). */
    fun topicChunks(topicId: String): List<Chunk> = questions(topicId).flatMap(::chunks).distinctBy { it.id }

    /** Cụm của mọi chủ đề người học thấy, cho phần Flash card. */
    fun flashcardChunks(): List<Chunk> = topics.flatMap { topicChunks(it.id) }.distinctBy { it.id }

    fun chunks(question: Question): List<Chunk> = question.chunkIds.mapNotNull { chunkById[it] }

    /**
     * Các cụm [ids] đã chọn cho một lượt học của [question]: cụm thuộc bài theo thứ tự trong bài, rồi tới cụm bài không còn dùng
     * (danh sách cụm của bài vừa đổi khi lượt đang dở) theo thứ tự trong [ids]. Cụm không còn trong database thì bỏ.
     */
    fun picked(question: Question, ids: List<String>): List<Chunk> {
        val chosen = ids.toSet()
        val inLesson = question.chunkIds.filter { it in chosen }
        return (inLesson + ids).distinct().mapNotNull { chunkById[it] }
    }
}
