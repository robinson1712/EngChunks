package com.example.studyheros.domain

import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic

/** Lọc danh sách câu hỏi ở màn Quản lý bài học: tìm theo câu hỏi hoặc tên chủ đề, lọc trạng thái và chủ đề (null = tất cả). */
object AdminFilter {
    // Nhận mọi câu hỏi và ba điều kiện, trả các câu khớp cả ba; ô tìm không phân biệt hoa thường nhưng phân biệt dấu.
    fun apply(questions: List<Question>, topics: Map<String, Topic>, query: String, status: LessonStatus?, topicId: String?): List<Question> {
        val q = query.trim().lowercase()
        return questions.filter {
            (status == null || it.status == status) && (topicId == null || it.topicId == topicId) &&
                (q.isEmpty() || q in it.text.lowercase() || q in topics[it.topicId]?.name.orEmpty().lowercase())
        }
    }

    // Số câu theo từng trạng thái, tính trên danh sách được đưa vào (màn đưa cả danh sách nên không đổi theo bộ lọc).
    fun counts(questions: List<Question>): Map<LessonStatus, Int> = LessonStatus.entries.associateWith { s -> questions.count { it.status == s } }
}
