package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LessonRunTest {
    @Test fun redoingAGameReplacesItsResult() {
        val run = LessonRun().finishGame(0, true, 100).finishGame(1, false, 87).finishGame(2, true, 100)
            // quay lại điền cụm rồi làm lại, rồi ghép câu lại
            .finishGame(1, true, 100).finishGame(2, true, 100)
        assertEquals(listOf(true, true, true), run.gameResults)
        assertEquals(listOf(100, 100, 100, null), run.scores)
        assertEquals(XpStreak.sessionXp(listOf(true, true, true), 0), XpStreak.sessionXp(run.gameResults, 0))
    }

    @Test fun skippedGameGivesNoXpAndNoScore() {
        val run = LessonRun().finishGame(0, true, 100).skip(1).finishGame(2, false, 73)
        assertEquals(listOf(true, false), run.gameResults)
        assertEquals(listOf(100, null, 73, null), run.scores)
    }

    @Test fun skippingAfterFinishingClearsTheOldResult() {
        val run = LessonRun().finishGame(1, true, 100).skip(1)
        assertEquals(emptyList<Boolean>(), run.gameResults)
        assertEquals(null, run.scores[1])
    }

    @Test fun speakingScoreIsLastStep() {
        val run = LessonRun().finishSpeaking(95)
        assertEquals(listOf(null, null, null, 95), run.scores)
        assertEquals(listOf(null, null, null, null), LessonRun().finishSpeaking(95).skip(3).scores)
    }
}
