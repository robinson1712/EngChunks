package com.example.studyheros.domain

/**
 * Điểm từng bài trong một lượt học.
 * Bài chơi (nối cụm, điền cụm, ghép câu): không sai = 100, sai 1 lần = 87, 2 lần = 73, 3 lần = 50;
 * sai đến lần thứ [MAX_MISTAKES] thì trượt bài (0 điểm), màn chơi hiện cửa sổ điểm và chờ bấm nút mới sang bài kế tiếp.
 * Bài luyện nói: điểm là phần trăm số từ nói đúng.
 */
object LessonScore {
    const val MAX_MISTAKES = 4

    /** Ghép câu dễ chạm nhầm nên 2 lần chạm sai mới tính 1 lỗi. */
    const val BUILD_TAPS_PER_MISTAKE = 2
    private val BY_MISTAKES = listOf(100, 87, 73, 50)

    fun game(mistakes: Int): Int = BY_MISTAKES.getOrElse(mistakes) { 0 }

    fun failed(mistakes: Int) = mistakes >= MAX_MISTAKES

    fun speaking(reference: String, spoken: String): Int =
        if (spoken.isBlank()) 0 else SpeechScorer.score(reference, spoken).percent

    /** Luyện nói nhiều câu (mỗi cụm đã chọn 1 câu): trung bình điểm từng câu, câu chưa nói tính 0. */
    fun speaking(references: List<String>, spoken: List<String>): Int =
        average(references.mapIndexed { i, ref -> speaking(ref, spoken.getOrElse(i) { "" }) })

    /** Điểm trung bình cả lượt; bài bỏ qua (null) tính 0 điểm. */
    fun average(scores: List<Int?>): Int =
        if (scores.isEmpty()) 0 else Math.round(scores.sumOf { it ?: 0 } / scores.size.toDouble()).toInt()
}
