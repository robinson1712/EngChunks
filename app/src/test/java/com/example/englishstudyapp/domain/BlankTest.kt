package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.ContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlankTest {
    @Test fun blanksTheChunkInTheExample() {
        assertEquals("I use a timer to ____.", ChunkMatcher.blank(Chunk("a", "t", "stay focused", "m", "I use a timer to stay focused.")))
    }

    @Test fun everySeedExampleContainsItsChunk() {
        ContentRepository.allChunks().forEach { assertTrue(it.id, ChunkMatcher.blank(it).contains("____")) }
    }
}
