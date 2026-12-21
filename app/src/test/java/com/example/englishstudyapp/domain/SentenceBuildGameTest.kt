package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SentenceBuildGameTest {
    private val c = Chunk("a", "t", "take a break", "nghỉ", "I take a break every hour.")
    private val s = SentenceBuildState(listOf(c))

    @Test fun correctOrderSolvesWithoutMistakes() {
        val st = s.words.indices.fold(s) { acc, i -> acc.tap(i) }
        assertTrue(st.solved)
        assertTrue(st.correctWithoutHint)
    }

    @Test fun wrongWordCountsMistake() {
        val st = s.tap(3)
        assertEquals(1, st.mistakes)
        assertTrue(st.placed.isEmpty())
        assertFalse(st.solved)
    }

    @Test fun duplicateWordsAcceptEitherIndex() {
        val d = SentenceBuildState(listOf(c.copy(example = "go go now")))
        assertEquals(listOf(1), d.tap(1).placed)
    }

    @Test fun poolContainsEveryWordOnce() {
        assertEquals(s.words.indices.toList(), s.pool.sorted())
    }
}
