package com.example.studyheros.domain

/**
 * Kết quả từng bài của một lượt học, ghi theo vị trí bài: nối cụm (0), điền cụm (1), ghép câu (2), luyện nói (3).
 * Làm lại một bài thì ghi đè kết quả cũ của chính bài đó, nên quay lại chơi lại không cộng thêm XP.
 */
data class LessonRun(
    /** Ba trò chơi: true = đúng hết không gợi ý, false = có lỗi/gợi ý, null = chưa làm hoặc bỏ qua. */
    val games: List<Boolean?> = List(GAMES) { null },
    /** Điểm 4 bài; null = chưa làm hoặc bỏ qua. */
    val scores: List<Int?> = List(STEPS) { null },
    /** Kết quả xấu nhất của từng cụm đã trả lời trong lượt này, theo id cụm (AC-22 việc 88). Chơi lại hay bỏ qua trò không xoá. */
    val recalls: Map<String, Recall> = emptyMap(),
) {
    init {
        require(games.size == GAMES && scores.size == STEPS)
    }

    fun finishGame(step: Int, clean: Boolean, score: Int): LessonRun {
        require(step in 0 until GAMES)
        return copy(games = games.set(step, clean), scores = scores.set(step, score))
    }

    fun skip(step: Int): LessonRun {
        require(step in 0 until STEPS)
        return copy(games = if (step < GAMES) games.set(step, null) else games, scores = scores.set(step, null))
    }

    /** Ghi một lần trả lời cụm [chunkId], giữ kết quả xấu hơn. */
    fun answered(chunkId: String, recall: Recall): LessonRun = copy(recalls = recalls + (chunkId to Recall.worst(recalls[chunkId], recall)))

    fun finishSpeaking(score: Int?) = copy(scores = scores.set(SPEAKING, score))

    /** Kết quả các trò đã làm xong, theo thứ tự bài, dùng để tính XP. */
    val gameResults: List<Boolean> get() = games.filterNotNull()

    companion object {
        const val GAMES = 3
        const val STEPS = 4
        const val SPEAKING = 3

        private fun <T> List<T>.set(i: Int, v: T) = toMutableList().also { it[i] = v }
    }
}
