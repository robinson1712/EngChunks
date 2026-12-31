package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question

/**
 * Kiểm tra dữ liệu bài học; trả về danh sách lỗi (rỗng = hợp lệ).
 * Trong app hiện không màn nào gọi (trang quản lý bài đã bỏ), chỉ còn unit test dùng.
 */
object LessonValidator {
    fun chunk(c: Chunk): List<String> = buildList {
        if (c.text.isBlank()) add("Thiếu cụm từ")
        if (c.meaning.isBlank()) add("Thiếu nghĩa")
        if (c.example.isBlank()) add("Thiếu câu ví dụ")
        else if (c.text.isNotBlank() && FillBlankState.blank(c) == c.example) add("Câu ví dụ không chứa cụm '${c.text}'")
    }

    fun question(q: Question, known: Map<String, Chunk>): List<String> = buildList {
        if (q.text.isBlank()) add("Thiếu tên bài học")
        if (q.chunkIds.size !in 5..10) add("Cần 5–10 cụm, hiện có ${q.chunkIds.size}")
        if (q.chunkIds.toSet().size != q.chunkIds.size) add("Có cụm bị trùng")
        q.chunkIds.filter { it !in known }.forEach { add("Không tìm thấy cụm $it") }
    }
}
