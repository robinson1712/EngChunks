package com.example.studyheros.domain.model

import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSnapshotTest {
    private val topics = listOf(Topic("a", "A", "🅰", 2), Topic("b", "B", "🅱", 1), Topic("c", "C", "©", 3, LessonStatus.HIDDEN))
    private val chunks = listOf(Chunk("x", "a", "x", "x", "x"), Chunk("y", "a", "y", "y", "y"))
    private val questions = listOf(
        Question("a-1", "a", "Pub?", listOf("x", "y", "missing"), order = 1),
        Question("a-0", "a", "Pub first?", listOf("x"), order = 0),
        Question("a-2", "a", "Unpublished?", listOf("x"), LessonStatus.HIDDEN),
        Question("b-1", "b", "Hidden?", listOf("x"), LessonStatus.HIDDEN),
        Question("c-1", "c", "In hidden topic", listOf("x")),
    )
    private val s = ContentSnapshot(topics, questions, chunks)

    // việc 91, AC-10: bài không xuất bản thì không hiện
    @Test fun learnersOnlySeePublishedQuestionsInOrder() {
        assertEquals(listOf("a-0", "a-1"), s.questions("a").map { it.id })
        assertNull(s.question("a-2"))
        assertNull(s.question("b-1"))
        assertNotNull(s.question("a-1"))
    }

    @Test fun topicsWithoutPublishedQuestionsOrHiddenTopicsAreNotShown() {
        assertEquals(listOf("a"), s.topics.map { it.id })
        assertNull(s.question("c-1"))
        assertEquals(listOf("b", "a", "c"), s.allTopics.map { it.id })
    }

    @Test fun allQuestionsStillIncludesUnpublishedOnes() {
        assertEquals(5, s.allQuestions.size)
        assertEquals(LessonStatus.HIDDEN, s.anyQuestion("a-2")?.status)
    }

    @Test fun missingChunksAreSkipped() {
        assertEquals(listOf("x", "y"), s.chunks(s.question("a-1")!!).map { it.id })
    }

    @Test fun seedQuestionsKeepListOrder() {
        val seed = SeedData.snapshot()
        assertTrue(seed.questions("work").zipWithNext().all { (a, b) -> a.order < b.order })
        assertEquals("w-1", seed.questions("work").first().id)
    }
}
