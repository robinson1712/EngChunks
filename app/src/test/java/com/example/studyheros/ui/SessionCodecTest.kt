package com.example.studyheros.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionCodecTest {
    @Test fun roundTrip() {
        for (s in listOf(Screen.Chunks("w-1"), Screen.Match("w-1", listOf("w1", "w2")), Screen.Speak("h-1", listOf("h1")))) {
            assertEquals(s, decodeScreen(s.encode()))
        }
    }

    @Test fun nonLearningScreensAreNotSaved() {
        assertNull(Screen.Home.encode())
        assertNull(Screen.Profile.encode())
    }

    @Test fun everyScreenSurvivesRoute() {
        val all = listOf(
            Screen.Home, Screen.Profile, Screen.Notebook, Screen.Review, Screen.Vocab, Screen.VocabLessons, Screen.VocabLesson(3),
            Screen.VocabFlash(), Screen.VocabFlash(2), Screen.VocabMatch(), Screen.VocabTyping(7), Screen.Questions(), Screen.Questions("home"),
            Screen.Chunks("w-1"), Screen.Build("w-1", listOf("w1")), Screen.Result("w-1", listOf(100, null, 87, 50)),
            Screen.Admin, Screen.AdminEdit(), Screen.AdminEdit("q-1"),
        )
        all.forEach { assertEquals(it, screenFromRoute(it.route())) }
        assertEquals(Screen.Home, screenFromRoute("junk"))
    }

    @Test fun badInputFallsBackToNull() {
        assertNull(decodeScreen(null))
        assertNull(decodeScreen("Match|nope|w1"))
        assertNull(decodeScreen("Match|w-1|"))
        assertNull(decodeScreen("junk"))
    }
}
