package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkMatcherTest {
    private fun chunk(text: String, vararg v: String) = Chunk(text, "t", text, "m", "e", v.toList())
    private val focus = chunk("stay focused")
    private val role = chunk("play an important role")
    private val brk = chunk("take a break", "took a break")
    private val famous = chunk("be famous for")

    @Test fun matchesInflectedForms() {
        val all = listOf(focus, role, brk, famous)
        assertEquals(listOf(focus), ChunkMatcher.usedChunks("Yesterday I stayed focused all day.", all))
        assertEquals(listOf(role), ChunkMatcher.usedChunks("She is playing an important role!", all))
        assertEquals(listOf(famous), ChunkMatcher.usedChunks("My city is famous for coffee", all))
    }

    @Test fun matchesExplicitIrregularVariant() {
        assertEquals(listOf(brk), ChunkMatcher.usedChunks("I took a break at noon", listOf(focus, brk)))
    }

    @Test fun doesNotMatchPartialWordsOrMissingPhrase() {
        assertTrue(ChunkMatcher.usedChunks("I stay focusedly", listOf(focus)).isEmpty())
        assertTrue(ChunkMatcher.usedChunks("I like to stay calm", listOf(focus)).isEmpty())
    }
}
