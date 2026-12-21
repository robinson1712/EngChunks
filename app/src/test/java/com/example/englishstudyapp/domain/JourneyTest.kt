package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class JourneyTest {
    @Test fun suggestsFirstUnfinishedStop() {
        val ids = listOf("a", "b", "c")
        assertEquals("a", Journey.suggested(ids, emptySet()))
        assertEquals("b", Journey.suggested(ids, setOf("a", "c")))
        assertEquals("c", Journey.suggested(ids, ids.toSet()))
    }
}
