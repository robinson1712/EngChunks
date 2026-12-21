package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.Question

/** Gợi ý trong lúc nói: 1 câu hỏi gợi ý tưởng, 2 cụm chưa dùng, 3 khung câu. */
object SpeakingHints {
    const val IDEAS = 1
    const val PHRASES = 2
    const val FRAMES = 3

    fun lines(q: Question, chunks: List<Chunk>, transcript: String, level: Int): List<String> = when (level) {
        IDEAS -> q.ideas
        PHRASES -> (chunks - ChunkMatcher.usedChunks(transcript, chunks).toSet()).map { "${it.text}: ${it.meaning}" }
            .ifEmpty { listOf("Bạn đã dùng hết các cụm, giỏi lắm!") }
        FRAMES -> listOf(q.reasonFrame, q.exampleFrame)
        else -> emptyList()
    }.filter { it.isNotBlank() }
}
