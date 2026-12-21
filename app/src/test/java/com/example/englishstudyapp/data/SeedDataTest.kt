package com.example.englishstudyapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {
    @Test fun threeTopicsWithFourQuestionsEach() {
        assertEquals(3, ContentRepository.topics().size)
        ContentRepository.topics().forEach { assertEquals(4, ContentRepository.questions(it.id).size) }
    }

    @Test fun everyQuestionResolvesAllItsChunksInSameTopic() {
        SeedData.questions.forEach { q ->
            val chunks = ContentRepository.chunks(q)
            assertEquals("missing chunk in ${q.id}", q.chunkIds.size, chunks.size)
            assertTrue(q.chunkIds.size in 5..7)
            assertTrue(chunks.all { it.topicId == q.topicId })
        }
    }

    @Test fun chunkIdsAreUnique() {
        assertEquals(SeedData.chunks.size, SeedData.chunks.map { it.id }.toSet().size)
    }
}
