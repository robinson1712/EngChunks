package com.example.studyheros.domain

import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FlashLessonDeckTest {
    // AC-10
    @Test fun aLessonDeckSurvivesEncoding() {
        for (q in SeedData.questions) {
            val deck = FlashDeck.OfLesson(q.id)
            assertEquals(deck, FlashDeck.decode(deck.encode()))
        }
        assertEquals(FlashDeck.OfLesson("w-10"), FlashDeck.decode("lesson:w-10"))
    }

    // AC-10
    @Test fun anOwnDeckSurvivesEncoding() {
        assertEquals("mine:a-1", FlashDeck.Mine("a-1").encode())
        assertEquals(FlashDeck.Mine("a-1"), FlashDeck.decode("mine:a-1"))
    }

    // AC-10
    @Test fun aLessonDeckWithoutAnIdDecodesToNothing() {
        assertNull(FlashDeck.decode("lesson:"))
        assertNull(FlashDeck.decode("lesson"))
        assertNull(FlashDeck.decode(""))
    }

    // AC-10, AC-12: không còn bộ học cả chủ đề
    @Test fun theOldTopicDeckDecodesToNothing() {
        assertNull(FlashDeck.decode("topic:work"))
        assertNull(FlashDeck.decode("cards:chunk-w1,own-a")) // việc 90, AC-4: thẻ Sổ tay
    }

    // AC-3, AC-12
    @Test fun theTenWordsOfEverySampleLessonMakeTwoRoundsOfFivePairs() {
        val byId = SeedData.chunks.associateBy { it.id }
        val bad = SeedData.questions.filterNot { q ->
            val words = q.chunkIds.map { VocabEntry.of(byId.getValue(it)) }
            val rounds = Vocab.rounds(words)
            words.size == 10 &&
                rounds.map { it.size } == listOf(5, 5) &&
                rounds.all { r -> r.map { it.meaning }.toSet().size == 5 } &&
                rounds.flatten().toSet() == words.toSet()
        }.map { it.id }
        assertEquals(emptyList<String>(), bad)
    }
}
