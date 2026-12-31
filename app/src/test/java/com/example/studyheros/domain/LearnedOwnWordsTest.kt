package com.example.studyheros.domain

import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LearnedOwnWordsTest {
    private val ownId = VocabIds.newOwn()
    private val otherId = generateSequence { VocabIds.newOwn() }.first { it != ownId }
    private val own = VocabEntry(ownId, "hot dog", "xúc xích", "I eat a hot dog.").toChunk()
    private val other = VocabEntry(otherId, "walk the dog", "dắt chó", "I walk the dog.").toChunk()
    private val topic = SeedData.chunks.first()

    // AC-17
    @Test fun readsTheReviewIdOfAnOwnWordFromItsChunkId() {
        assertEquals(ownId, VocabIds.ownOf(own.id))
    }

    // AC-17
    @Test fun aTopicChunkOrAnEmptyIdIsNotAnOwnWord() {
        assertEquals(emptyList<String>(), SeedData.chunks.map { it.id }.filter { VocabIds.ownOf(it) != null })
        assertNull(VocabIds.ownOf(""))
    }

    // AC-17
    @Test fun marksAPractisedOwnWordAsLearned() {
        assertEquals(setOf(own.id), Notebook.learnedChunks(listOf(own, other), emptySet(), setOf(ownId)))
    }

    // AC-17
    @Test fun anOwnWordNeverPractisedIsNotLearned() {
        assertEquals(emptySet<String>(), Notebook.learnedChunks(listOf(own, other), emptySet(), emptySet()))
    }

    // AC-17: cụm chủ đề vẫn như cũ
    @Test fun marksATopicChunkFromItsReviewOrNotebookCard() {
        assertEquals(setOf(topic.id), Notebook.learnedChunks(listOf(topic), emptySet(), setOf(VocabIds.ofChunk(topic.id))))
        assertEquals(setOf(topic.id), Notebook.learnedChunks(listOf(topic), setOf("chunk-${topic.id}"), emptySet()))
        assertEquals(emptySet<String>(), Notebook.learnedChunks(listOf(topic), emptySet(), emptySet()))
    }
}
