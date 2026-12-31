package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk

/** Bộ từ đang học trong phần Flash card: các cụm của một chủ đề, một bài học người học tự tạo, hoặc các thẻ chọn trong Sổ tay. */
sealed interface FlashDeck {
    data class OfTopic(val topicId: String) : FlashDeck
    data class Mine(val lessonId: String) : FlashDeck
    /** Các thẻ chọn trong Sổ tay, theo thứ tự chọn (xem [CardStudy]); id thẻ không chứa dấu phẩy hay gạch đứng. */
    data class Cards(val ids: List<String>) : FlashDeck

    fun encode(): String = when (this) {
        is OfTopic -> "topic:$topicId"
        is Mine -> "mine:$lessonId"
        is Cards -> "cards:" + ids.joinToString(",")
    }

    companion object {
        fun decode(s: String): FlashDeck? {
            val id = s.substringAfter(':', "").ifEmpty { return null }
            return when (s.substringBefore(':')) {
                "topic" -> OfTopic(id)
                "mine" -> Mine(id)
                "cards" -> id.split(',').filter { it.isNotEmpty() }.takeIf { it.isNotEmpty() }?.let(::Cards)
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
    const val MAX_EXAMPLE = Notebook.MAX_EXAMPLE

    /** Một dòng trong form; [id] giữ nguyên khi sửa để không mất tiến độ ôn của từ. */
    data class Row(val id: Int, val word: String = "", val meaning: String = "", val example: String = "", val exampleVi: String = "") {
        /** Không xét hai ô câu: chúng chỉ hiện khi dòng đã có từ hoặc nghĩa. */
        val blank get() = word.isBlank() && meaning.isBlank()
    }

    data class RowErrors(val word: String? = null, val meaning: String? = null, val example: String? = null, val exampleVi: String? = null) {
        val ok get() = word == null && meaning == null && example == null && exampleVi == null
    }

    /** [rows] chỉ chứa dòng có lỗi, theo id dòng. */
    data class Errors(val title: String? = null, val words: String? = null, val rows: Map<Int, RowErrors> = emptyMap()) {
        val ok get() = title == null && words == null && rows.isEmpty()
    }

    /** Dòng trống hoàn toàn được bỏ qua; dòng điền dở, quá dài hoặc trùng từ thì báo lỗi. */
    fun validate(title: String, rows: List<Row>): Errors {
        val filled = rows.filterNot { it.blank }
        val seen = HashSet<String>()
        val rowErrors = filled.associate { r ->
            val wordError = when {
                r.word.isBlank() -> "Nhập từ tiếng Anh"
                r.word.trim().length > MAX_WORD -> "Tối đa $MAX_WORD ký tự"
                // gõ chữ so theo dạng chuẩn hoá nên từ chỉ có dấu câu thì không bao giờ gõ đúng được
                Vocab.normalize(r.word).isEmpty() -> "Cần có chữ cái hoặc chữ số"
                !seen.add(Vocab.normalize(r.word)) -> "Từ này đã có trong bài"
                else -> null
            }
            r.id to RowErrors(
                word = wordError,
                meaning = when {
                    r.meaning.isBlank() -> "Nhập nghĩa"
                    r.meaning.trim().length > MAX_MEANING -> "Tối đa $MAX_MEANING ký tự"
                    else -> null
                },
                example = exampleError(clean(r.word), clean(r.example), r.exampleVi.isNotBlank(), wordError == null),
                exampleVi = if (clean(r.exampleVi).length > MAX_EXAMPLE) "Tối đa $MAX_EXAMPLE ký tự" else null,
            )
        }.filterValues { !it.ok }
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

    /** Câu trống là hợp lệ, trừ khi đã nhập nghĩa câu. [checkWord] = false khi ô từ đang lỗi nên chưa so được. */
    private fun exampleError(word: String, example: String, hasMeaning: Boolean, checkWord: Boolean): String? = when {
        example.isEmpty() -> if (hasMeaning) "Nhập câu ví dụ" else null
        example.length > MAX_EXAMPLE -> "Tối đa $MAX_EXAMPLE ký tự"
        !checkWord || FullPractice.fits(word, example) -> null
        FillBlankState.blank(Chunk("", "", word, "", example)) != example -> "Câu cần thêm chữ ngoài “$word”"
        else -> "Câu phải chứa đúng “$word”"
    }

    /** Các từ sẽ lưu: bỏ dòng trống và khoảng trắng thừa. */
    fun words(rows: List<Row>): List<VocabEntry> = rows.filterNot { it.blank }.map {
        VocabEntry(it.id, clean(it.word), clean(it.meaning), example = clean(it.example), exampleVi = clean(it.exampleVi))
    }

    fun clean(s: String) = s.trim().replace(Regex("\\s+"), " ")
}
