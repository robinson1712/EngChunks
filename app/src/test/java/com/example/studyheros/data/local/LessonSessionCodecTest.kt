package com.example.studyheros.data.local

import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonRun
import org.junit.Assert.assertEquals
import org.junit.Test

class LessonSessionCodecTest {
    @Test fun runRoundTrip() {
        val r = LessonRun().finishGame(0, true, 100).finishGame(2, false, 50).finishSpeaking(77)
        val (g, s) = LessonSessionCodec.encodeRun(r)
        assertEquals(r, LessonSessionCodec.decodeRun(g, s))
        val (eg, es) = LessonSessionCodec.encodeRun(LessonRun())
        assertEquals(LessonRun(), LessonSessionCodec.decodeRun(eg, es))
    }

    @Test fun brokenRunFallsBackToEmpty() {
        assertEquals(LessonRun(), LessonSessionCodec.decodeRun("", ""))
        assertEquals(listOf(true, null, null), LessonSessionCodec.decodeRun("1", "100").games)
    }

    @Test fun progressRoundTrip() {
        val p = GameProgress(2, 3, true, listOf("w1", "w3"), listOf(0, 4, 1), mapOf("w1" to 2), listOf("I take a break."), "draft text")
        assertEquals(p, LessonSessionCodec.decodeProgress(LessonSessionCodec.encodeProgress(p)))
    }

    @Test fun missingOrBrokenProgressIsEmpty() {
        assertEquals(GameProgress(), LessonSessionCodec.decodeProgress(null))
        assertEquals(GameProgress(), LessonSessionCodec.decodeProgress("not json"))
    }
}
