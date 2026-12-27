package com.example.studyheros.ui

import com.example.studyheros.domain.ReviewMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionCodecTest {
    private val known: (String) -> Boolean = { it in setOf("w-1", "h-1") }

    @Test fun roundTrip() {
        for (s in listOf(Screen.Chunks("w-1"), Screen.Match("w-1", listOf("w1", "w2")), Screen.Speak("h-1", listOf("h1")))) {
            assertEquals(s, decodeScreen(s.encode(), known))
        }
    }

    @Test fun nonLearningScreensAreNotSaved() {
        assertNull(Screen.Home.encode())
        assertNull(Screen.Profile.encode())
    }

    @Test fun everyScreenSurvivesRoute() {
        val all = listOf(
            Screen.Home, Screen.Profile, Screen.Notebook, Screen.Review, Screen.ReviewSession(ReviewMode.SMART), Screen.ReviewSession(ReviewMode.PICKED), Screen.VocabPick, Screen.Vocab, Screen.VocabLessons, Screen.VocabLesson(3),
            Screen.VocabFlash(), Screen.VocabFlash(2), Screen.VocabMatch(), Screen.VocabTyping(7), Screen.Questions(), Screen.Questions("home"),
            Screen.Chunks("w-1"), Screen.Build("w-1", listOf("w1")), Screen.Result("w-1", listOf(100, null, 87, 50)),
            Screen.Admin, Screen.AdminEdit(), Screen.AdminEdit("q-1"),
        )
        all.forEach { assertEquals(it, screenFromRoute(it.route(), known)) }
        assertEquals(Screen.Home, screenFromRoute("junk", known))
    }

    @Test fun badInputFallsBackToNull() {
        assertNull(decodeScreen(null, known))
        assertNull(decodeScreen("Match|nope|w1", known))
        assertNull(decodeScreen("Match|w-1|", known))
        assertNull(decodeScreen("junk", known))
    }
}
