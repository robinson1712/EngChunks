package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonScoreTest {
    @Test fun gameScoreDropsWithEachMistake() {
        assertEquals(100, LessonScore.game(0))
        assertEquals(87, LessonScore.game(1))
        assertEquals(73, LessonScore.game(2))
        assertEquals(50, LessonScore.game(3))
        assertEquals(0, LessonScore.game(4))
        assertEquals(0, LessonScore.game(9))
    }

    @Test fun fourMistakesFailTheGame() {
        assertFalse(LessonScore.failed(3))
        assertTrue(LessonScore.failed(4))
    }

    @Test fun speakingScoreIsPercentOfCorrectWords() {
        assertEquals(100, LessonScore.speaking("Where did you grow up?", "where did you grow up"))
        assertEquals(80, LessonScore.speaking("Where did you grow up?", "where did you go up"))
        assertEquals(0, LessonScore.speaking("Where did you grow up?", " "))
    }

    @Test fun speakingManySentencesAveragesEachSentence() {
        val refs = listOf("Where did you grow up?", "I like my job.", "It is cold.")
        assertEquals(100, LessonScore.speaking(refs, listOf("where did you grow up", "I like my job", "it is cold")))
        // 80 + 100 + 0 (câu cuối chưa nói)
        assertEquals(60, LessonScore.speaking(refs, listOf("where did you go up", "I like my job")))
        assertEquals(0, LessonScore.speaking(emptyList(), emptyList()))
    }

    @Test fun averageCountsSkippedAsZero() {
        assertEquals(78, LessonScore.average(listOf(100, 87, 73, 50)))
        assertEquals(47, LessonScore.average(listOf(100, null, 87, 0)))
        assertEquals(0, LessonScore.average(emptyList()))
    }
}
