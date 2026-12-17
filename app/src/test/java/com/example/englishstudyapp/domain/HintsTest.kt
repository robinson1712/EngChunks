package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HintsTest {
    private val c = Chunk("a", "t", "take a break", "nghỉ giải lao", "I take a break.")

    @Test fun threeLevels() {
        assertEquals("nghỉ giải lao", HintState.text(c, 1))
        assertEquals("t___ a b____", HintState.text(c, 2))
        assertEquals("I take a break.", HintState.text(c, 3))
    }

    @Test fun levelsCapAtThreeAndAreRecorded() {
        var h = HintState()
        assertFalse(h.anyUsed)
        repeat(5) { h = h.next("a") }
        assertEquals(3, h.level("a"))
        assertEquals(0, h.level("b"))
        assertTrue(h.anyUsed)
    }
}
