package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeakingLevelTest {
    @Test fun onlyHigherLevelsStartWithTheStrongSample() {
        assertEquals(listOf(SpeakingLevel.B1_PLUS, SpeakingLevel.B2_PLUS), SpeakingLevel.entries.filter { it.strongSample })
    }
}
