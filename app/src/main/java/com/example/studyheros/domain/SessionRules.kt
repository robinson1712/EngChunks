package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk

/** Kết quả một lượt học, lưu lại để tính XP/lịch ôn. */
data class SessionResult(
    val questionId: String,
    val transcript: String,
    val usedChunkIds: List<String>,
    val gameResults: List<Boolean>,
    val xp: Int,
    val date: String,
    /** Điểm 4 bài theo thứ tự nối cụm, điền cụm, ghép câu, luyện nói; null = bỏ qua. */
    val scores: List<Int?> = emptyList(),
)

/** Lượt học hoàn thành khi lời nói đủ ≥ 20 từ và dùng ≥ 1 cụm, hoặc người học tự xác nhận. */
object SessionRules {
    const val MIN_WORDS = 20

    fun used(transcript: String, chunks: List<Chunk>) = ChunkMatcher.usedChunks(transcript, chunks)

    fun isComplete(transcript: String, chunks: List<Chunk>, selfConfirmed: Boolean) =
        selfConfirmed || (ChunkMatcher.wordCount(transcript) >= MIN_WORDS && used(transcript, chunks).isNotEmpty())

    /** Gợi ý nói lại khi chưa đủ điều kiện; null nếu đã đủ. */
    fun retryHint(transcript: String, chunks: List<Chunk>): String? {
        val words = ChunkMatcher.wordCount(transcript)
        return when {
            words < MIN_WORDS -> "Mới $words/$MIN_WORDS từ, hãy nói thêm nhé."
            used(transcript, chunks).isEmpty() -> "Hãy dùng ít nhất 1 cụm đã chọn trong câu trả lời."
            else -> null
        }
    }

    /** Nối một lượt nói mới vào câu trả lời đang có (viết hoa đầu câu, thêm dấu chấm nếu thiếu). */
    fun appendSpoken(answer: String, said: String): String {
        val s = said.trim().replaceFirstChar(Char::uppercase)
        if (s.isEmpty()) return answer
        val sentence = if (s.last() in ".!?") s else "$s."
        return listOf(answer.trim(), sentence).filter { it.isNotEmpty() }.joinToString(" ")
    }

    fun result(questionId: String, transcript: String, chunks: List<Chunk>, gameResults: List<Boolean>, date: String, scores: List<Int?> = emptyList()): SessionResult {
        val usedIds = used(transcript, chunks).map { it.id }
        return SessionResult(questionId, transcript, usedIds, gameResults, XpStreak.sessionXp(gameResults, usedIds.size), date, scores)
    }
}
