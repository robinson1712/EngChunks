package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.ContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FillBlankGameTest {
    private val stay = Chunk("a", "t", "stay focused", "m", "I use a timer to stay focused.")
    private val role = Chunk("b", "t", "play an important role", "m", "Teachers play an important role.")

    @Test fun blanksTheChunkInTheExample() {
        assertEquals("I use a timer to ____.", FillBlankState.blank(stay))
    }

    @Test fun everySeedExampleContainsItsChunk() {
        ContentRepository.allChunks().forEach { assertTrue(it.id, FillBlankState.blank(it).contains("____")) }
    }

    @Test fun wrongPickCountsMistakeCorrectPickSolvesAndNextAdvances() {
        var s = FillBlankState(listOf(stay, role)).pick("b")
        assertEquals(1, s.mistakes)
        assertFalse(s.solved)
        s = s.pick("a")
        assertTrue(s.solved)
        s = s.next()
        assertEquals(1, s.index)
        assertFalse(s.finished)
        assertTrue(s.next().finished)
    }
}
