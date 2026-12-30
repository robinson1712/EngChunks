package com.example.studyheros.domain

/** Bộ từ đang học trong phần Flash card: các cụm của một chủ đề, hoặc một bài học người học tự tạo. */
sealed interface FlashDeck {
    data class OfTopic(val topicId: String) : FlashDeck
    data class Mine(val lessonId: String) : FlashDeck

    fun encode(): String = when (this) {
        is OfTopic -> "topic:$topicId"
        is Mine -> "mine:$lessonId"
    }

    companion object {
        fun decode(s: String): FlashDeck? {
            val id = s.substringAfter(':', "").ifEmpty { return null }
            return when (s.substringBefore(':')) {
                "topic" -> OfTopic(id)
                "mine" -> Mine(id)
                else -> null
            }
        }
    }
}

/** Bài học người học tự tạo. */
data class MyLesson(val id: String, val title: String, val words: List<VocabEntry>)

/** Kiểm tra form thêm/sửa bài học tự tạo. */
object MyLessonForm {
    const val MAX_TITLE = 60
    const val MAX_WORDS = 50
    const val MAX_WORD = Notebook.MAX_TEXT
    const val MAX_MEANING = Notebook.MAX_MEANING

    /** Một dòng trong form; [id] giữ nguyên khi sửa để không mất tiến độ ôn của từ. */
    data class Row(val id: Int, val word: String = "", val meaning: String = "") {
        val blank get() = word.isBlank() && meaning.isBlank()
    }

    data class RowErrors(val word: String? = null, val meaning: String? = null)

    /** [rows] chỉ chứa dòng có lỗi, theo id dòng. */
    data class Errors(val title: String? = null, val words: String? = null, val rows: Map<Int, RowErrors> = emptyMap()) {
        val ok get() = title == null && words == null && rows.isEmpty()
    }

    /** Dòng trống hoàn toàn được bỏ qua; dòng điền dở, quá dài hoặc trùng từ thì báo lỗi. */
    fun validate(title: String, rows: List<Row>): Errors {
        val filled = rows.filterNot { it.blank }
        val seen = HashSet<String>()
        val rowErrors = filled.associate { r ->
            r.id to RowErrors(
                word = when {
                    r.word.isBlank() -> "Nhập từ tiếng Anh"
                    r.word.trim().length > MAX_WORD -> "Tối đa $MAX_WORD ký tự"
                    // gõ chữ so theo dạng chuẩn hoá nên từ chỉ có dấu câu thì không bao giờ gõ đúng được
                    Vocab.normalize(r.word).isEmpty() -> "Cần có chữ cái hoặc chữ số"
                    !seen.add(Vocab.normalize(r.word)) -> "Từ này đã có trong bài"
                    else -> null
                },
                meaning = when {
                    r.meaning.isBlank() -> "Nhập nghĩa"
                    r.meaning.trim().length > MAX_MEANING -> "Tối đa $MAX_MEANING ký tự"
                    else -> null
                },
            )
        }.filterValues { it.word != null || it.meaning != null }
        return Errors(
            title = when {
                title.isBlank() -> "Nhập tên bài học"
                title.trim().length > MAX_TITLE -> "Tối đa $MAX_TITLE ký tự"
                else -> null
            },
            words = when {
                filled.isEmpty() -> "Thêm ít nhất 1 từ"
                filled.size > MAX_WORDS -> "Tối đa $MAX_WORDS từ mỗi bài"
                else -> null
            },
            rows = rowErrors,
        )
    }

    /** Các từ sẽ lưu: bỏ dòng trống và khoảng trắng thừa. */
    fun words(rows: List<Row>): List<VocabEntry> = rows.filterNot { it.blank }.map { VocabEntry(it.id, clean(it.word), clean(it.meaning)) }

    fun clean(s: String) = s.trim().replace(Regex("\\s+"), " ")
}
