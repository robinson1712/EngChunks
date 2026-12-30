package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk

/** Kết quả một lượt học, lưu lại để tính XP/lịch ôn. */
data class SessionResult(
    val questionId: String,
    /** Các câu mẫu người học đã đọc (chữ nhận dạng được), nối liền nhau. */
    val transcript: String,
    val usedChunkIds: List<String>,
    val gameResults: List<Boolean>,
    val xp: Int,
    val date: String,
    /** Điểm 4 bài theo thứ tự nối cụm, điền cụm, ghép câu, luyện nói; null = bỏ qua. */
    val scores: List<Int?> = emptyList(),
)

/** Tổng kết một lượt học: cụm nào được đọc đúng trong bài nói thì tính XP cho cụm đó. */
object SessionRules {
    fun result(questionId: String, transcript: String, chunks: List<Chunk>, gameResults: List<Boolean>, date: String, scores: List<Int?> = emptyList()): SessionResult {
        val usedIds = ChunkMatcher.usedChunks(transcript, chunks).map { it.id }
        return SessionResult(questionId, transcript, usedIds, gameResults, XpStreak.sessionXp(gameResults, usedIds.size), date, scores)
    }
}
