package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk

/** Kết quả một lượt học, lưu lại để tính XP/lịch ôn. */
data class SessionResult(
    val questionId: String,
    val transcript: String,
    val usedChunkIds: List<String>,
    val gameResults: List<Boolean>,
    val xp: Int,
    val date: String,
)

/** Lượt học hoàn thành khi lời nói đủ ≥ 20 từ và dùng ≥ 1 cụm đã chọn (nói ngay thì không cần cụm), hoặc người học tự xác nhận. */
object SessionRules {
    const val MIN_WORDS = 20

    fun used(transcript: String, chunks: List<Chunk>) = ChunkMatcher.usedChunks(transcript, chunks)

    fun isComplete(transcript: String, chunks: List<Chunk>, selfConfirmed: Boolean) =
        selfConfirmed || (ChunkMatcher.wordCount(transcript) >= MIN_WORDS && (chunks.isEmpty() || used(transcript, chunks).isNotEmpty()))

    /** Gợi ý nói lại khi chưa đủ điều kiện; null nếu đã đủ. */
    fun retryHint(transcript: String, chunks: List<Chunk>): String? {
        val words = ChunkMatcher.wordCount(transcript)
        return when {
            words < MIN_WORDS -> "Mới $words/$MIN_WORDS từ, hãy nói thêm nhé."
            chunks.isNotEmpty() && used(transcript, chunks).isEmpty() -> "Hãy dùng ít nhất 1 cụm đã chọn trong câu trả lời."
            else -> null
        }
    }

    fun result(questionId: String, transcript: String, chunks: List<Chunk>, gameResults: List<Boolean>, date: String): SessionResult {
        val usedIds = used(transcript, chunks).map { it.id }
        return SessionResult(questionId, transcript, usedIds, gameResults, XpStreak.sessionXp(gameResults, usedIds.size), date)
    }
}
