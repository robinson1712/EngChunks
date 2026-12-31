package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechHyphenTest {
    // AC-15
    @Test fun sayingAHyphenatedWordAsTwoWordsCostsNothing() {
        val score = SpeechScorer.score("She is a well-known singer.", "she is a well known singer")
        assertEquals(0, score.wrong)
        assertEquals(100, score.percent)
    }

    // AC-15
    @Test fun aHyphenatedWordAtTheEndOfTheSentenceCostsNothing() {
        val score = SpeechScorer.score("He is well-known.", "he is well known")
        assertEquals(0, score.wrong)
        assertEquals(100, score.percent)
    }

    // AC-15: bỏ mất một nửa của từ ghép vẫn bị tính sai
    @Test fun leavingOutHalfOfTheHyphenatedWordIsStillWrong() {
        val score = SpeechScorer.score("She is a well-known singer.", "she is a well singer")
        assertTrue(score.wrong > 0)
        assertTrue(score.percent < 100)
    }
}
