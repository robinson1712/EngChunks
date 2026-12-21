package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionRulesTest {
    private val chunks = listOf(Chunk("a", "t", "take a break", "nghỉ", "x"), Chunk("b", "t", "stay focused", "tập trung", "y"))
    private val long = "I usually take a break after studying for one hour because it helps me stay fresh and keep going all day long."

    @Test fun enoughWordsAndChunk() {
        assertTrue(SessionRules.isComplete(long, chunks, false))
        assertNull(SessionRules.retryHint(long, chunks))
    }

    @Test fun tooShortNeedsRetryUnlessConfirmed() {
        assertFalse(SessionRules.isComplete("I take a break.", chunks, false))
        assertNotNull(SessionRules.retryHint("I take a break.", chunks))
        assertTrue(SessionRules.isComplete("I take a break.", chunks, true))
    }

    @Test fun longButNoChunk() {
        val t = "I like to walk in the park every single morning before work because the air is fresh and quiet there today."
        assertFalse(SessionRules.isComplete(t, chunks, false))
    }

    @Test fun speakNowNeedsOnlyEnoughWords() {
        val t = "I like to walk in the park every single morning before work because the air is fresh and quiet there today."
        assertTrue(SessionRules.isComplete(t, emptyList(), false))
        assertNull(SessionRules.retryHint(t, emptyList()))
        assertEquals(10 + 5, SessionRules.result("q", long, chunks, emptyList(), "2026-12-17").xp)
    }

    @Test fun resultComputesXp() {
        val r = SessionRules.result("q", long, chunks, listOf(true, false, true), "2026-12-17")
        assertEquals(listOf("a"), r.usedChunkIds)
        assertEquals(10 + 5 + 10 + 5, r.xp)
    }
}
