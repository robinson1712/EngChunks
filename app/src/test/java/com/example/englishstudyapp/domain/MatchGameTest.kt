package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchGameTest {
    @Test fun correctPairsFinishWithoutMistakes() {
        val s = MatchState(2).answer("a", "a").answer("b", "b")
        assertTrue(s.done)
        assertTrue(s.correctWithoutHint)
    }

    @Test fun wrongPairCountsMistakeAndDoesNotMatch() {
        val s = MatchState(2).answer("a", "b")
        assertEquals(1, s.mistakes)
        assertTrue(s.matched.isEmpty())
        assertFalse(s.correctWithoutHint)
    }

    @Test fun matchedChunkIsIgnoredAgain() {
        val s = MatchState(2).answer("a", "a")
        assertEquals(s, s.answer("a", "b"))
    }
}
