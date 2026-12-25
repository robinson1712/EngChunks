package com.example.studyheros.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {
    @Test fun tenTopicsWithTenQuestionsEach() {
        assertEquals(10, ContentRepository.topics().size)
        ContentRepository.topics().forEach { assertEquals(10, ContentRepository.questions(it.id).size) }
    }

    @Test fun everyQuestionResolvesAllItsChunksInSameTopic() {
        SeedData.questions.forEach { q ->
            val chunks = ContentRepository.chunks(q)
            assertEquals("missing chunk in ${q.id}", q.chunkIds.size, chunks.size)
            assertTrue(q.chunkIds.size in 5..7)
            assertTrue(chunks.all { it.topicId == q.topicId })
        }
    }

    @Test fun everyExampleHasVietnameseTranslation() {
        SeedData.chunks.forEach { assertTrue("missing exampleVi for ${it.id}", it.exampleVi.isNotBlank()) }
    }

    @Test fun questionIdsAreUnique() {
        assertEquals(SeedData.questions.size, SeedData.questions.map { it.id }.toSet().size)
    }

    @Test fun chunkIdsAreUnique() {
        assertEquals(SeedData.chunks.size, SeedData.chunks.map { it.id }.toSet().size)
    }
}
