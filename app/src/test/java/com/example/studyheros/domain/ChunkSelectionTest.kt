package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkSelectionTest {
    @Test fun togglesOnAndOff() {
        val a = ChunkSelection.toggle(emptySet(), "a")
        assertEquals(setOf("a"), a)
        assertEquals(emptySet<String>(), ChunkSelection.toggle(a, "a"))
    }

    @Test fun ignoresSeventhChunk() {
        val six = setOf("a", "b", "c", "d", "e", "f")
        assertEquals(six, ChunkSelection.toggle(six, "g"))
        assertEquals(six - "c", ChunkSelection.toggle(six, "c"))
    }

    @Test fun needsAtLeastThreeChunksToStart() {
        assertFalse(ChunkSelection.canStart(emptySet()))
        assertFalse(ChunkSelection.canStart(setOf("a", "b")))
        assertTrue(ChunkSelection.canStart(setOf("a", "b", "c")))
        assertTrue(ChunkSelection.canStart(setOf("a", "b", "c", "d", "e", "f")))
    }
}
