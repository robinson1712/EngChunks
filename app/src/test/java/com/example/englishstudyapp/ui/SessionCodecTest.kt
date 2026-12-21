package com.example.englishstudyapp.ui

import com.example.englishstudyapp.data.ContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionCodecTest {
    @Test fun roundTrip() {
        val work = ContentRepository.question("work-1")!!.chunkIds.take(2)
        for (s in listOf(Screen.Chunks("work-1"), Screen.Drill("work-1", work), Screen.Speak("work-1", work), Screen.Speak("home-1", emptyList()))) {
            assertEquals(s, decodeScreen(s.encode()))
        }
    }

    @Test fun nonLearningScreensAreNotSaved() {
        assertNull(Screen.Ielts.encode())
        assertNull(Screen.Profile.encode())
    }

    @Test fun badInputFallsBackToNull() {
        assertNull(decodeScreen(null))
        assertNull(decodeScreen("Drill|nope|w1"))
        assertNull(decodeScreen("Drill|work-1|"))
        assertNull(decodeScreen("Drill|work-1|gone:phrase"))
        assertNull(decodeScreen("junk"))
    }
}
