package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question

/**
 * Học thẻ trong Sổ tay: chọn [MIN]–[MAX] thẻ rồi gõ chữ, nối từ hoặc ôn luyện toàn diện. AC ở docs/ac/87-hoc-the-so-tay.md.
 *
 * Màn Flash card khoá từ theo số còn thẻ có id chuỗi, nên thẻ đi vào hai màn đó dưới dạng [VocabEntry] có id là vị trí trong
 * lựa chọn và [VocabEntry.cardId] là id thẻ. Ôn luyện toàn diện dùng thẳng id thẻ làm id cụm. Kết quả luôn ghi theo id thẻ.
 */
object CardStudy {
    const val MIN = 4
    const val MAX = 6

    /** Id câu hỏi của lượt Ôn luyện toàn diện mở từ Sổ tay; khác mọi id của chủ đề và bài tự tạo ([FullPractice.questionId]). */
    const val QUESTION_ID = "notebook"

    /** Tên lượt học, hiện ở thẻ "Tiếp tục bài đang học" và màn kết quả. */
    const val TITLE = "Học thẻ trong Sổ tay"

    /**
     * Chạm thẻ [id]: chưa chọn thì thêm vào cuối, đã chọn thì bỏ. Đủ [MAX] thẻ, hoặc trùng cụm với thẻ đã chọn ([clashes]) thì không thêm được.
     * [cards] là toàn bộ sổ tay.
     */
    fun toggle(selected: List<String>, id: String, cards: List<Flashcard>): List<String> = when {
        id in selected -> selected - id
        selected.size >= MAX || id in clashes(selected, cards) -> selected
        else -> selected + id
    }

    /**
     * Id các thẻ chưa chọn mà trùng cụm với một thẻ đã chọn, không kể hoa/thường và khoảng trắng thừa. Sổ tay chặn trùng ở form,
     * nhưng cùng một từ vẫn có thể vào sổ tay từ chủ đề và từ bài tự tạo.
     */
    fun clashes(selected: List<String>, cards: List<Flashcard>): Set<String> {
        val taken = cards.filter { it.id in selected }.mapTo(HashSet()) { same(it.text) }
        return cards.filter { it.id !in selected && same(it.text) in taken }.mapTo(HashSet()) { it.id }
    }

    fun canStart(selected: Collection<String>): Boolean = selected.size in MIN..MAX

    /** Lựa chọn sau khi bỏ các thẻ không còn trong [cards], giữ thứ tự chọn. */
    fun present(selected: List<String>, cards: List<Flashcard>): List<String> {
        val ids = cards.mapTo(HashSet()) { it.id }
        return selected.filter { it in ids }
    }

    /**
     * Các thẻ [ids] dưới dạng từ của màn Flash card, theo thứ tự [ids]. Id của từ là vị trí trong [ids], nên thẻ bị xoá
     * giữa chừng chỉ làm thiếu từ đó chứ không đổi id các từ còn lại.
     */
    fun entries(ids: List<String>, cards: List<Flashcard>): List<VocabEntry> {
        val byId = cards.associateBy { it.id }
        return ids.mapIndexedNotNull { i, id ->
            byId[id]?.let { VocabEntry(i, it.text, it.meaning, it.example, topicId = it.topicId, cardId = it.id) }
        }
    }

    /**
     * Với mỗi từ trong [words] (khoá là [VocabEntry.id]): các từ của [others] có cùng nghĩa, không kể hoa/thường và khoảng trắng thừa;
     * gõ chúng cũng đúng. Không kể chính thẻ đó ([Notebook.vocabId]); nghĩa trống thì không có từ nào cùng nghĩa.
     */
    fun sameMeaning(words: List<VocabEntry>, others: List<VocabEntry>): Map<Int, List<VocabEntry>> {
        val byMeaning = others.groupBy { same(it.meaning) }
        return words.associate { w ->
            val alike = same(w.meaning).takeIf { it.isNotEmpty() }?.let(byMeaning::get).orEmpty()
            w.id to alike.filter { Notebook.vocabId(it) != Notebook.vocabId(w) }
        }
    }

    /**
     * Thẻ dưới dạng cụm cho chuỗi trò chơi; id cụm là id thẻ. [source] = cụm gốc của thẻ (chủ đề hoặc bài tự tạo), null nếu không có:
     * cụm và câu của thẻ còn y như gốc thì lấy thêm nghĩa câu và biến thể của gốc, còn nghĩa và chủ đề luôn theo thẻ.
     */
    fun chunk(card: Flashcard, source: Chunk?): Chunk =
        if (source != null && source.text == card.text && source.example == card.example) source.copy(id = card.id, meaning = card.meaning, topicId = card.topicId)
        else Chunk(card.id, card.topicId, card.text, card.meaning, card.example)

    /** Lượt ôn luyện dưới dạng câu hỏi, tên là [TITLE]. */
    fun question(chunkIds: List<String>): Question = Question(QUESTION_ID, "", TITLE, chunkIds)

    /** Đã đủ thẻ và đủ câu để vào (hoặc mở lại) lượt ôn luyện: [ids] hợp lệ ([canStart]), thẻ nào cũng có trong [chunks] với câu dùng được. */
    fun playable(ids: List<String>, chunks: List<Chunk>): Boolean {
        val byId = chunks.associateBy { it.id }
        return canStart(ids) && ids.all { id -> byId[id]?.let { FullPractice.fits(it) } == true }
    }

    /**
     * Lượt dở còn học tiếp được không: mọi thẻ đã chọn ([ids]) còn trong [cards] với cụm, nghĩa và câu y như lúc bắt đầu ([before]).
     * Không xét lịch ôn, chủ đề, hay nghĩa câu lấy từ cụm gốc.
     */
    fun keeps(ids: List<String>, before: List<Chunk>, cards: List<Flashcard>): Boolean {
        val old = before.associateBy { it.id }
        val now = cards.associateBy { it.id }
        return ids.all { id ->
            val a = old[id]
            val b = now[id]
            a != null && b != null && a.text == b.text && a.meaning == b.meaning && a.example == b.example
        }
    }

    private fun same(s: String) = MyLessonForm.clean(s).lowercase()
}
