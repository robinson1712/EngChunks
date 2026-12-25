package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class LessonSessionTest {
    private val start = LessonSession("w-1", listOf("w1", "w2", "w3"), LessonStep.MATCH)

    @Test fun finishingAGameMovesOnWithFreshProgress() {
        val s = start.copy(progress = GameProgress(matched = listOf("w1"), mistakes = 1)).finishGame(0, false, 87, LessonStep.FILL_BLANK)
        assertEquals(LessonStep.FILL_BLANK, s.step)
        assertEquals(GameProgress(), s.progress)
        assertEquals(87, s.run.scores[0])
    }

    @Test fun goingBackKeepsOtherResults() {
        val s = start.finishGame(0, true, 100, LessonStep.FILL_BLANK).finishGame(1, true, 100, LessonStep.BUILD)
            .copy(progress = GameProgress(index = 2)).moveTo(LessonStep.FILL_BLANK)
        assertEquals(LessonStep.FILL_BLANK, s.step)
        assertEquals(0, s.progress.index)
        assertEquals(listOf(100, 100, null, null), s.run.scores)
    }

    @Test fun skipClearsThatGame() {
        val s = start.finishGame(0, true, 100, LessonStep.FILL_BLANK).moveTo(LessonStep.MATCH).skip(0, LessonStep.FILL_BLANK)
        assertEquals(null, s.run.scores[0])
        assertEquals(emptyList<Boolean>(), s.run.gameResults)
    }
}
