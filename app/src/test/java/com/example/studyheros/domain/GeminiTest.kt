package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GeminiTest {
    private val a = "AIzaTestKeyNumberOne_000001"
    private val b = "AQ.TestKeyNumberTwo-000002"

    @Test fun readsAnswerAndSkipsThoughts() {
        val body = """{"candidates":[{"content":{"parts":[{"thought":true,"text":"hmm"},{"text":"[{\"phrase\":"},{"text":"\"hot dog\"}]"}]}}]}"""
        assertEquals(GeminiReply.Ok("""[{"phrase":"hot dog"}]"""), GeminiReply.of(200, body))
        assertEquals(GeminiReply.Failed, GeminiReply.of(200, """{"promptFeedback":{"blockReason":"SAFETY"}}"""))
        assertEquals(GeminiReply.Failed, GeminiReply.of(200, "không phải JSON"))
    }

    @Test fun tellsBadKeyFromQuotaAndServerErrors() {
        assertEquals(GeminiReply.BadKey, GeminiReply.of(400, """{"error":{"message":"API key not valid.","details":[{"reason":"API_KEY_INVALID"}]}}"""))
        assertEquals(GeminiReply.BadKey, GeminiReply.of(403, """{"error":{"status":"PERMISSION_DENIED"}}"""))
        assertEquals(GeminiReply.NoFreeTier, GeminiReply.of(403, "The Gemini API free tier is not available for this project."))
        assertEquals(GeminiReply.NoQuota, GeminiReply.of(429, """{"error":{"status":"RESOURCE_EXHAUSTED"}}"""))
        assertEquals(GeminiReply.Failed, GeminiReply.of(400, """{"error":{"message":"Invalid JSON payload"}}"""))
        assertEquals(GeminiReply.Failed, GeminiReply.of(503, ""))
    }

    @Test fun acceptsOneOrManyPastedKeys() {
        assertEquals(listOf(a), GeminiKeys.parse("  $a \n"))
        assertEquals(listOf(a, b), GeminiKeys.parse("$a\n$b,$a"))
        assertNull(GeminiKeys.parse(" "))
        assertNull(GeminiKeys.parse("…_dLA"))
        assertNull(GeminiKeys.parse("$a\nkhoá của tôi"))
    }

    @Test fun keepsOrderWithoutDuplicatesUpToLimit() {
        assertEquals(listOf(a, b), GeminiKeys.add(listOf(a), listOf(a, b)))
        assertEquals(GeminiKeys.MAX, GeminiKeys.add(emptyList(), List(GeminiKeys.MAX + 3) { "$a$it" }).size)
    }

    @Test fun showsOnlyLastFourCharacters() = assertEquals("…0001", GeminiKeys.mask(a))
}
