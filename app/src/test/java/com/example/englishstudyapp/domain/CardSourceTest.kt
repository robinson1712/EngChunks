package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.ContentRepository
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardSourceTest {
    @Test fun findsTheChunkUnlessTheLearnerRewroteTheCard() {
        val chunks = ContentRepository.allChunks()
        val card = Notebook.fromChunk(chunks.first(), LocalDate.of(2026, 12, 21))
        assertEquals(chunks.first(), Notebook.source(card, chunks))
        assertNull(Notebook.source(card.copy(text = "my own words"), chunks))
        assertNull(Notebook.source(card.copy(id = "own-1"), chunks))
    }
}
