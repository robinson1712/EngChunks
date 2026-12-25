package com.example.studyheros.domain

/** Bước của một lượt học, theo thứ tự. */
enum class LessonStep { CHUNKS, MATCH, FILL_BLANK, BUILD, SPEAK }

/**
 * Tiến độ bên trong bước đang làm, đủ để mở lại đúng chỗ: câu thứ mấy ([index]), số lỗi, câu hiện tại đã giải chưa,
 * các cặp đã nối ([matched]), các từ đã xếp ([placed]), mức gợi ý đã dùng ([hints]), lời đã nói từng câu ([spoken])
 * và chữ đang gõ/nhận dạng dở ([draft]).
 */
data class GameProgress(
    val index: Int = 0,
    val mistakes: Int = 0,
    val solved: Boolean = false,
    val matched: List<String> = emptyList(),
    val placed: List<Int> = emptyList(),
    val hints: Map<String, Int> = emptyMap(),
    val spoken: List<String> = emptyList(),
    val draft: String = "",
)

/** Lượt học đang dở của một tài khoản. [inLesson] = app đang ở trong bài lúc bị tắt (mở lại thì vào thẳng bài). */
data class LessonSession(
    val questionId: String,
    val chunkIds: List<String>,
    val step: LessonStep,
    val run: LessonRun = LessonRun(),
    val progress: GameProgress = GameProgress(),
    val inLesson: Boolean = true,
) {
    /** Sang bước khác: tiến độ trong bước được làm lại từ đầu, kết quả các bài đã xong vẫn giữ. */
    fun moveTo(step: LessonStep) = copy(step = step, progress = GameProgress())

    fun finishGame(step: Int, clean: Boolean, score: Int, next: LessonStep) = copy(run = run.finishGame(step, clean, score)).moveTo(next)

    fun skip(step: Int, next: LessonStep) = copy(run = run.skip(step)).moveTo(next)
}
