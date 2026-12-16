package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ChunkSelectionTest {
    @Test fun togglesOnAndOff() {
        val a = ChunkSelection.toggle(emptySet(), "a")
        assertEquals(setOf("a"), a)
        assertEquals(emptySet<String>(), ChunkSelection.toggle(a, "a"))
    }

    @Test fun ignoresFourthChunk() {
        val three = setOf("a", "b", "c")
        assertEquals(three, ChunkSelection.toggle(three, "d"))
        assertEquals(setOf("a", "b"), ChunkSelection.toggle(three, "c"))
    }
}
