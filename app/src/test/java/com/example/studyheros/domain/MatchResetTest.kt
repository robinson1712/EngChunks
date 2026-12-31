package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchResetTest {
    private fun flash(total: Int = 4) = MatchState(total, resetFrom = MatchState.RESET_FROM)

    /** Cặp sai: cụm "c" với nghĩa của "d" (cả hai chưa nối). */
    private fun MatchState.wrong(times: Int = 1): MatchState {
        var s = this
        repeat(times) { s = s.answer("c", "d") }
        return s
    }

    private fun MatchState.right(vararg ids: String): MatchState {
        var s = this
        for (id in ids) s = s.answer(id, id)
        return s
    }

    // AC-2
    @Test fun resetThresholdIsFourthMistake() {
        assertEquals(4, MatchState.RESET_FROM)
    }

    // AC-1
    @Test fun firstMistakeKeepsMatchedPairsAndCountsOne() {
        val s = flash().right("a", "b").wrong()
        assertEquals(setOf("a", "b"), s.matched)
        assertEquals(1, s.mistakes)
    }

    // AC-1
    @Test fun thirdMistakeStillKeepsMatchedPairs() {
        val s = flash().right("a", "b").wrong(3)
        assertEquals(setOf("a", "b"), s.matched)
        assertEquals(3, s.mistakes)
    }

    // AC-2
    @Test fun fourthMistakeClearsAllMatchedPairs() {
        val s = flash().right("a", "b").wrong(4)
        assertTrue(s.matched.isEmpty())
        assertEquals(4, s.mistakes)
        assertFalse(s.done)
    }

    // AC-2
    @Test fun fourthMistakeWithNothingMatchedOnlyCounts() {
        val s = flash().wrong(4)
        assertTrue(s.matched.isEmpty())
        assertEquals(4, s.mistakes)
        assertFalse(s.done)
    }

    // AC-3
    @Test fun fifthMistakeClearsPairsRematchedAfterReset() {
        val s = flash().right("a").wrong(4).right("a", "b").wrong()
        assertTrue(s.matched.isEmpty())
        assertEquals(5, s.mistakes)
    }

    // AC-3
    @Test fun sixthMistakeClearsPairsRematchedSinceFifth() {
        val five = flash().wrong(5).right("a", "b")
        assertEquals(setOf("a", "b"), five.matched)
        assertEquals(5, five.mistakes)

        val six = five.wrong()
        assertTrue(six.matched.isEmpty())
        assertEquals(6, six.mistakes)
    }

    // AC-6
    @Test fun tappingMatchedChunkAfterThreeMistakesDoesNotCountOrClear() {
        val s = flash().right("a", "b").wrong(3)
        assertEquals(s, s.answer("a", "c"))
        assertEquals(s, s.answer("a", "a"))
    }

    // AC-6
    @Test fun tappingMatchedChunkAfterResetAndRematchDoesNotClear() {
        val s = flash().wrong(4).right("a")
        assertEquals(s, s.answer("a", "b"))
    }

    // AC-7
    @Test fun restoredStateWithThreeMistakesClearsOnNextMistake() {
        val restored = MatchState(4, matched = setOf("a", "b"), mistakes = 3, resetFrom = MatchState.RESET_FROM)
        val s = restored.wrong()
        assertTrue(s.matched.isEmpty())
        assertEquals(4, s.mistakes)
    }

    // AC-7
    @Test fun restoredStateWithFourMistakesClearsAgainOnNextMistake() {
        val restored = MatchState(4, matched = setOf("a"), mistakes = 4, resetFrom = MatchState.RESET_FROM)
        val s = restored.wrong()
        assertTrue(s.matched.isEmpty())
        assertEquals(5, s.mistakes)
    }

    // AC-7
    @Test fun restoredStateKeepsPairsWhileMatchingCorrectly() {
        val restored = MatchState(4, matched = setOf("a"), mistakes = 4, resetFrom = MatchState.RESET_FROM)
        val s = restored.right("b")
        assertEquals(setOf("a", "b"), s.matched)
        assertEquals(4, s.mistakes)
    }

    // AC-8
    @Test fun newRoundAllowsThreeMistakesAgain() {
        val old = flash().right("a").wrong(5)
        assertEquals(5, old.mistakes)

        val next = flash()
        assertEquals(0, next.mistakes)
        val s = next.right("a").wrong(3)
        assertEquals(setOf("a"), s.matched)
    }

    // AC-9
    @Test fun roundCompletedAfterResetIsDoneButNotWithoutMistakes() {
        // AC-4: các cặp cũ nối lại được ngay
        val s = flash().right("a", "b").wrong(4).right("a", "b", "c", "d")
        assertEquals(setOf("a", "b", "c", "d"), s.matched)
        assertEquals(4, s.mistakes)
        assertTrue(s.done)
        assertFalse(s.correctWithoutHint)
    }

    // AC-19
    @Test fun withoutResetFromFourthMistakeKeepsMatchedPairs() {
        val s = MatchState(4).right("a", "b").wrong(4)
        assertEquals(setOf("a", "b"), s.matched)
        assertEquals(4, s.mistakes)
    }

    // AC-19
    @Test fun withoutResetFromManyMistakesNeverClear() {
        val s = MatchState(4, resetFrom = null).right("a", "b").wrong(20)
        assertEquals(setOf("a", "b"), s.matched)
        assertEquals(20, s.mistakes)
    }
}
