package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingResultTest {
    // AC-10
    @Test fun waitingIsNotDoneAndDoesNotMoveOn() {
        assertFalse(TypingResult.WAITING.done)
        assertFalse(TypingResult.WAITING.movesOn)
    }

    // AC-10
    @Test fun wrongAnswerFinishesTheWord() {
        val r = TypingResult.WAITING.answer(false)
        assertEquals(TypingResult.WRONG, r)
        assertTrue(r.done)
    }

    // AC-10
    @Test fun wrongWordCannotBeRetypedOrRevealed() {
        assertEquals(TypingResult.WRONG, TypingResult.WRONG.answer(true))
        assertEquals(TypingResult.WRONG, TypingResult.WRONG.reveal())
    }

    // AC-11
    @Test fun wrongWordMovesOnByItself() {
        assertTrue(TypingResult.WRONG.movesOn)
    }

    // AC-13
    @Test fun wrongWordIsNeverRemembered() {
        assertFalse(TypingResult.WRONG.remembered(hintUsed = false))
        assertFalse(TypingResult.WRONG.remembered(hintUsed = true))
    }

    // AC-14
    @Test fun rightAnswerFinishesAndWaitsForLearner() {
        val r = TypingResult.WAITING.answer(true)
        assertEquals(TypingResult.RIGHT, r)
        assertTrue(r.done)
        assertFalse(r.movesOn)
    }

    // AC-14
    @Test fun rightWithoutHintIsRemembered() {
        assertTrue(TypingResult.RIGHT.remembered(hintUsed = false))
    }

    // AC-14
    @Test fun rightWithHintIsNotRemembered() {
        assertFalse(TypingResult.RIGHT.remembered(hintUsed = true))
    }

    // AC-15
    @Test fun revealFinishesWordAndWaitsForLearner() {
        val r = TypingResult.WAITING.reveal()
        assertEquals(TypingResult.REVEALED, r)
        assertTrue(r.done)
        assertFalse(r.movesOn)
    }

    // AC-15
    @Test fun revealedWordIsNeverRemembered() {
        assertFalse(TypingResult.REVEALED.remembered(hintUsed = false))
        assertFalse(TypingResult.REVEALED.remembered(hintUsed = true))
    }

    // AC-18
    @Test fun secondSubmitKeepsFirstResult() {
        assertEquals(TypingResult.RIGHT, TypingResult.RIGHT.answer(false))
        assertEquals(TypingResult.RIGHT, TypingResult.RIGHT.answer(true))
        assertEquals(TypingResult.WRONG, TypingResult.WRONG.answer(false))
        assertEquals(TypingResult.REVEALED, TypingResult.REVEALED.answer(true))
        assertEquals(TypingResult.REVEALED, TypingResult.REVEALED.answer(false))
    }

    // AC-18
    @Test fun revealAfterWordIsDoneKeepsResult() {
        assertEquals(TypingResult.RIGHT, TypingResult.RIGHT.reveal())
        assertEquals(TypingResult.REVEALED, TypingResult.REVEALED.reveal())
    }
}
