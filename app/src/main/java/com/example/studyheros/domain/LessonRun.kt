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
