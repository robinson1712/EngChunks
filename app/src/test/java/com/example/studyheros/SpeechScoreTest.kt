package com.example.studyheros

import com.example.studyheros.domain.SpeechGrade
import com.example.studyheros.domain.SpeechScorer
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechScoreTest {
    private val ref = "How do you handle a tight deadline?"

    @Test fun exactIsExcellent() {
        val s = SpeechScorer.score(ref, "how do you handle a tight deadline.")
        assertEquals(SpeechGrade.EXCELLENT, s.grade); assertEquals(100, s.percent)
    }

    @Test fun gradesByWrongWords() {
        assertEquals(SpeechGrade.GOOD, SpeechScorer.score(ref, "How do you handle a tight deadlines").grade)
        assertEquals(SpeechGrade.FAIR, SpeechScorer.score(ref, "How do you handle a tie deadlines").grade)
        assertEquals(SpeechGrade.PASS, SpeechScorer.score(ref, "How do you hand a tie deadlines").grade)
        assertEquals(SpeechGrade.FAIL, SpeechScorer.score(ref, "How do you handle the tie that lies").grade)
    }

    @Test fun percentIsCorrectWordRatio() {
        assertEquals(71, SpeechScorer.score(ref, "How do you handle a tie deadlines").percent)
    }
}
