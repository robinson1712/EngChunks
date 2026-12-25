package com.example.studyheros.domain

import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic

/** Lọc danh sách câu hỏi ở màn Quản lý bài học: tìm theo câu hỏi hoặc tên chủ đề, lọc trạng thái và chủ đề (null = tất cả). */
object AdminFilter {
    fun apply(questions: List<Question>, topics: Map<String, Topic>, query: String, status: LessonStatus?, topicId: String?): List<Question> {
        val q = query.trim().lowercase()
        return questions.filter {
            (status == null || it.status == status) && (topicId == null || it.topicId == topicId) &&
                (q.isEmpty() || q in it.text.lowercase() || q in topics[it.topicId]?.name.orEmpty().lowercase())
        }
    }

    fun counts(questions: List<Question>): Map<LessonStatus, Int> = LessonStatus.entries.associateWith { s -> questions.count { it.status == s } }
}
