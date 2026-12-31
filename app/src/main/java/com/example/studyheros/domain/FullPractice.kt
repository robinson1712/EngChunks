package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question

/**
 * "Ôn luyện toàn diện" cho bài học tự tạo: chạy đúng chuỗi trò chơi của chủ đề (nối cụm, điền cụm, ghép câu, luyện nói).
 *
 * Bài tự tạo được đưa vào chuỗi đó dưới dạng một [Question] có id riêng ([questionId]) và mỗi từ là một [Chunk]
 * ([VocabEntry.toChunk]), nên màn chơi, cách chấm và lượt học dở dùng chung, không có bản riêng.
 */
object FullPractice {
    /** Bài ít từ hơn thì không đủ để chọn (xem [ChunkSelection]). */
    const val MIN_WORDS = ChunkSelection.MIN

    /** Câu dùng được: che được [word] ([FillBlankState.blank]) và phần còn lại vẫn có chữ. */
    fun fits(word: String, example: String): Boolean = fits(Chunk("", "", word, "", example))

    /** Như trên cho cụm có sẵn, xét cả các biến thể của cụm. */
    fun fits(c: Chunk): Boolean {
        val blanked = FillBlankState.blank(c)
        return blanked != c.example && blanked.replace("____", "").any(Char::isLetterOrDigit)
    }

    /** Các từ luyện được (có câu dùng được), giữ thứ tự. */
    fun ready(words: List<VocabEntry>): List<VocabEntry> = words.filter { fits(it.word, it.example) }

    /** Các từ chưa luyện được, giữ thứ tự. */
    fun missing(words: List<VocabEntry>): List<VocabEntry> = words.filterNot { fits(it.word, it.example) }

    fun questionId(lessonId: String): String = FlashDeck.Mine(lessonId).encode()

    /** Id bài tự tạo của [questionId]; null nếu là câu hỏi của chủ đề. */
    fun lessonId(questionId: String): String? = (FlashDeck.decode(questionId) as? FlashDeck.Mine)?.lessonId

    /** Bài tự tạo dưới dạng câu hỏi: tên bài là tiêu đề, chỉ gồm các từ luyện được. */
    fun question(l: MyLesson): Question = Question(questionId(l.id), "", l.title, chunks(l).map { it.id })

    /** Các từ luyện được của bài, dạng cụm, cùng thứ tự với [Question.chunkIds] của [question]. */
    fun chunks(l: MyLesson): List<Chunk> = ready(l.words).map { it.toChunk() }

    /** Sửa bài xong còn học tiếp lượt dở được không: mọi từ đã chọn ([chunkIds]) phải còn và không đổi nội dung. */
    fun keeps(chunkIds: List<String>, before: List<Chunk>, after: List<Chunk>): Boolean {
        val old = before.associateBy { it.id }
        val new = after.associateBy { it.id }
        return chunkIds.all { new[it] != null && new[it] == old[it] }
    }

    /**
     * Cả lượt có tính là nhớ các từ không: điểm trung bình các bài đã làm từ [PASS] trở lên. Bài bỏ qua không tính;
     * bỏ qua hết thì null (không ghi vào lịch ôn).
     */
    fun remembered(scores: List<Int?>): Boolean? =
        scores.filterNotNull().takeIf { it.isNotEmpty() }?.let { LessonScore.average(it) >= PASS }

    const val PASS = 50
}
