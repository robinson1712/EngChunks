package com.example.englishstudyapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentTest {
    @Test fun sixTopicsWithFourQuestionsEach() {
        assertEquals(6, ContentRepository.topics().size)
        ContentRepository.topics().forEach { assertEquals(4, ContentRepository.questions(it.id).size) }
    }

    @Test fun everyQuestionResolvesAllItsChunksInSameTopic() {
        ContentRepository.allQuestions().forEach { q ->
            val chunks = ContentRepository.chunks(q)
            assertEquals("missing chunk in ${q.id}", q.chunkIds.size, chunks.size)
            assertTrue(chunks.all { it.topicId == q.topicId })
        }
    }

    @Test fun idsAreUnique() {
        val chunks = ContentRepository.allChunks().map { it.id }
        assertEquals(chunks.size, chunks.toSet().size)
        val questions = ContentRepository.allQuestions().map { it.id }
        assertEquals(questions.size, questions.toSet().size)
    }
}
