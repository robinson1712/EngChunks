package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionRulesTest {
    private val chunks = listOf(Chunk("a", "t", "take a break", "nghỉ", "x"), Chunk("b", "t", "stay focused", "tập trung", "y"))

    @Test fun xpCountsOnlyChunksReadCorrectly() {
        // câu thứ hai đọc sai cụm "stay focused"
        val r = SessionRules.result("q", "I take a break every hour. I use a timer to stay focus.", chunks, listOf(true, false, true), "2026-12-17")
        assertEquals(listOf("a"), r.usedChunkIds)
        assertEquals(10 + 5 + 10 + 5, r.xp)
    }

    @Test fun skippedSpeakingGivesNoChunkXp() {
        val r = SessionRules.result("q", "", chunks, listOf(true), "2026-12-17")
        assertEquals(emptyList<String>(), r.usedChunkIds)
        assertEquals(10, r.xp)
    }
}
