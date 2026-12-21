package com.example.englishstudyapp.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionCodecTest {
    @Test fun roundTrip() {
        for (s in listOf(Screen.Chunks("work-1"), Screen.Match("work-1", listOf("w1", "w2")), Screen.Speak("home-1", listOf("h1")), Screen.Speak("home-1", emptyList()))) {
            assertEquals(s, decodeScreen(s.encode()))
        }
    }

    @Test fun nonLearningScreensAreNotSaved() {
        assertNull(Screen.Ielts.encode())
        assertNull(Screen.Profile.encode())
    }

    @Test fun badInputFallsBackToNull() {
        assertNull(decodeScreen(null))
        assertNull(decodeScreen("Match|nope|w1"))
        assertNull(decodeScreen("Match|w-1|"))
        assertNull(decodeScreen("junk"))
    }
}
