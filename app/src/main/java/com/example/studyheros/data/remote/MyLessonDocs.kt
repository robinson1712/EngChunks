package com.example.studyheros.data.remote

import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry

/**
 * Đổi bài học tự tạo sang tài liệu Firestore `users/{uid}/lessons/{id bài}` và ngược lại. Tên trường khớp với firebase/firestore.rules:
 * `title`, `words` (danh sách {`id`, `word`, `meaning`, `example`, `exampleVi`}), `updatedAt`.
 */
// AI GỌI: MyLessonRepository (đọc, ghi bài), UserSync (gửi bài chờ, xem từ nào đã có trên máy chủ)
object MyLessonDocs {
    /** Tên bộ sưu tập dưới `users/{uid}`. */
    const val COLLECTION = "lessons"

    /** Trường chứa danh sách từ, để chỉ ghi lại phần này khi thêm câu. */
    const val WORDS = "words"

    /** Cả tài liệu của [l] (AC-1). */
    fun toMap(l: MyLesson): Map<String, Any> = mapOf("title" to l.title, WORDS to words(l), "updatedAt" to l.updatedAt)

    /** Giá trị của trường [WORDS]: các từ theo thứ tự, mỗi từ đủ 5 khoá, `id` là số nguyên. */
    fun words(l: MyLesson): List<Map<String, Any>> = l.words.map {
        mapOf("id" to it.id, "word" to it.word, "meaning" to it.meaning, "example" to it.example, "exampleVi" to it.exampleVi)
    }

    /**
     * Bài trong tài liệu [id]; null nếu thiếu `title` hoặc `words` hay sai kiểu (AC-6). Từ thiếu `id`, `word` hoặc `meaning` thì bỏ;
     * thiếu câu, nghĩa câu thì để trống; thiếu `updatedAt` thì là 0. Số từ Firestore về là Long.
     */
    fun lesson(id: String, d: Map<String, Any?>): MyLesson? {
        val title = d["title"] as? String ?: return null
        val words = d[WORDS] as? List<*> ?: return null
        return MyLesson(id, title, words.mapNotNull(::word), (d["updatedAt"] as? Number)?.toLong() ?: 0)
    }

    private fun word(value: Any?): VocabEntry? {
        val w = value as? Map<*, *> ?: return null
        return VocabEntry(
            (w["id"] as? Number)?.toInt() ?: return null,
            w["word"] as? String ?: return null,
            w["meaning"] as? String ?: return null,
            example = w["example"] as? String ?: "",
            exampleVi = w["exampleVi"] as? String ?: "",
        )
    }
}
