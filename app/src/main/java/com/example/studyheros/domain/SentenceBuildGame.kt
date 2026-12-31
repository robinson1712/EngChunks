package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk

/** Trò 3: ghép các mảnh (từ) của câu ví dụ theo đúng thứ tự. Chạm đúng mảnh kế tiếp thì xếp vào, sai thì tính 1 lỗi. */
data class SentenceBuildState(
    val chunks: List<Chunk>,
    val index: Int = 0,
    val placed: List<Int> = emptyList(),
    val mistakes: Int = 0,
    val seed: Long = 11,
) {
    val current get() = chunks[index]
    val words: List<String> get() = current.example.split(' ').filter { it.isNotEmpty() }
    val solved get() = placed.size == words.size
    val correctWithoutHint get() = mistakes == 0

    /** Số lỗi dùng để chấm điểm: cứ [LessonScore.BUILD_TAPS_PER_MISTAKE] lần chạm sai mới tính 1 lỗi. */
    val scoredMistakes get() = mistakes / LessonScore.BUILD_TAPS_PER_MISTAKE

    /** Thứ tự xáo trộn cố định theo câu để xoay màn hình không đổi bố cục. */
    val pool: List<Int> get() = words.indices.shuffled(java.util.Random(seed + index))

    fun tap(wordIndex: Int): SentenceBuildState = when {
        solved || wordIndex in placed -> this
        words[wordIndex] == words[placed.size] -> copy(placed = placed + wordIndex)
        else -> copy(mistakes = mistakes + 1)
    }

    /**
     * Kết quả của cụm đang ghép sau lần chạm vừa đưa [before] thành trạng thái này (AC-21 việc 88): vừa bị tính một lỗi, hoặc xếp xong
     * mà có dùng gợi ý thì chưa chắc; xếp xong không gợi ý thì nhớ; còn lại null.
     */
    fun recallAfter(before: SentenceBuildState, hintUsed: Boolean): Recall? = when {
        scoredMistakes > before.scoredMistakes -> Recall.SHAKY
        solved && !before.solved -> Recall.of(correct = true, hintUsed)
        else -> null
    }

    fun next() = copy(index = index + 1, placed = emptyList())
    val last get() = index == chunks.lastIndex
}
