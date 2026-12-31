package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class LearnedChunksTest {
    private val d = LocalDate.of(2026, 12, 30)
    private fun chunk(id: String, topic: String = "work") = Chunk(id, topic, "text $id", "nghĩa $id", "example $id")

    private val w1 = chunk("w1")
    private val w2 = chunk("w2")
    private val w3 = chunk("w3")
    private val lesson = listOf(w1, w2, w3)

    private fun learned(
        chunks: List<Chunk> = lesson,
        cardIds: Set<String> = emptySet(),
        practiced: Set<Int> = emptySet(),
    ) = Notebook.learnedChunks(chunks, cardIds, practiced)

    // AC-1
    @Test fun nothingIsLearnedWithoutCardOrPractice() {
        assertEquals(emptySet<String>(), learned())
    }

    // AC-2
    @Test fun emptyLessonHasNoLearnedChunkEvenWithData() {
        assertEquals(emptySet<String>(), learned(emptyList(), setOf("chunk-w1"), setOf(VocabIds.ofChunk("w2"))))
    }

    // AC-1
    @Test fun notebookCardAloneMarksChunkLearned() {
        assertEquals(setOf("w2"), learned(cardIds = setOf("chunk-w2")))
    }

    // AC-1, AC-4
    @Test fun flashcardPracticeAloneMarksChunkLearned() {
        assertEquals(setOf("w3"), learned(practiced = setOf(VocabIds.ofChunk("w3"))))
    }

    // AC-1: cụm có cả hai, cụm chỉ có một, cụm không có gì
    @Test fun cardsAndPracticeAreCombined() {
        val result = learned(
            cardIds = setOf("chunk-w1", "chunk-w2"),
            practiced = setOf(VocabIds.ofChunk("w1")),
        )
        assertEquals(setOf("w1", "w2"), result)
    }

    // AC-1: thẻ phải có id "chunk-<id cụm>"
    @Test fun cardIdWithoutChunkPrefixDoesNotCount() {
        assertEquals(emptySet<String>(), learned(cardIds = setOf("w1", "vocab-w2", "own-w3")))
    }

    // AC-2
    @Test fun cardsAndPracticeOfOtherLessonsAreIgnored() {
        val result = learned(cardIds = setOf("chunk-h9"), practiced = setOf(VocabIds.ofChunk("h8")))
        assertEquals(emptySet<String>(), result)
    }

    // AC-2
    @Test fun ownWordsDoNotMarkAnyChunk() {
        val result = learned(cardIds = setOf("own-1", "vocab-7"), practiced = setOf(VocabIds.newOwn()))
        assertEquals(emptySet<String>(), result)
    }

    // AC-1, AC-2
    @Test fun cardOfShorterIdDoesNotMarkLongerId() {
        val chunks = listOf(w1, chunk("w12"))
        assertEquals(setOf("w1"), learned(chunks, cardIds = setOf("chunk-w1")))
        assertEquals(setOf("w12"), learned(chunks, cardIds = setOf("chunk-w12")))
    }

    // AC-1, AC-2
    @Test fun practiceOfShorterIdDoesNotMarkLongerId() {
        val chunks = listOf(w1, chunk("w12"))
        assertEquals(setOf("w1"), learned(chunks, practiced = setOf(VocabIds.ofChunk("w1"))))
        assertEquals(setOf("w12"), learned(chunks, practiced = setOf(VocabIds.ofChunk("w12"))))
    }

    // AC-3: thẻ tạo khi học xong bài làm đúng các cụm đã chọn thành đã học
    @Test fun cardsCreatedFromFinishedLessonMarkSelectedChunks() {
        val cardIds = listOf(w1, w3).map { Notebook.fromChunk(it, d).id }.toSet()
        assertEquals(setOf("w1", "w3"), learned(cardIds = cardIds))
    }

    // AC-3: đã học ở mọi bài có chứa cụm đó
    @Test fun chunkLearnedInOneLessonIsLearnedInEveryLessonContainingIt() {
        val cardIds = setOf(Notebook.fromChunk(w2, d).id)
        val otherLesson = listOf(chunk("h1", "home"), w2)
        assertEquals(setOf("w2"), learned(otherLesson, cardIds = cardIds))
    }

    // AC-5
    @Test fun deletingCardWithoutPracticeMakesChunkUnlearned() {
        val cardIds = setOf("chunk-w1", "chunk-w2")
        assertEquals(setOf("w1", "w2"), learned(cardIds = cardIds))
        assertEquals(setOf("w2"), learned(cardIds = cardIds - "chunk-w1"))
    }

    // AC-5
    @Test fun deletingCardKeepsChunkLearnedWhenPracticed() {
        val practiced = setOf(VocabIds.ofChunk("w1"))
        assertEquals(setOf("w1"), learned(cardIds = setOf("chunk-w1"), practiced = practiced))
        assertEquals(setOf("w1"), learned(cardIds = emptySet(), practiced = practiced))
    }
}
