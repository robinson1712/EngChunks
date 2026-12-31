package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashDeckCardsTest {
    private val ids = listOf("own-3f2b9c1e-7a44-4d0b-9e51-0c6f2a8d1b77", "chunk-w1", "vocab-1610612737", "chunk-te12")

    // AC-16, AC-26
    @Test fun cardsSurviveEncodingInTheSameOrder() {
        assertEquals(FlashDeck.Cards(ids), FlashDeck.decode(FlashDeck.Cards(ids).encode()))
        val reversed = ids.reversed()
        assertEquals(FlashDeck.Cards(reversed), FlashDeck.decode(FlashDeck.Cards(reversed).encode()))
    }

    // AC-16
    @Test fun aSingleCardSurvivesEncoding() {
        val deck = FlashDeck.Cards(listOf("chunk-w1"))
        assertEquals(deck, FlashDeck.decode(deck.encode()))
    }

    // AC-6
    @Test fun anEmptyCardListDecodesToNothing() {
        assertNull(FlashDeck.decode(FlashDeck.Cards(emptyList()).encode()))
    }

    // AC-28
    @Test fun theOldDeckKindsAreUnchanged() {
        assertEquals("topic:work", FlashDeck.OfTopic("work").encode())
        assertEquals("mine:a-1", FlashDeck.Mine("a-1").encode())
        assertEquals(FlashDeck.OfTopic("work"), FlashDeck.decode("topic:work"))
        assertEquals(FlashDeck.Mine("a-1"), FlashDeck.decode("mine:a-1"))
        assertNull(FlashDeck.decode("topic:"))
        assertNull(FlashDeck.decode("junk"))
    }

    // AC-12, AC-13: từ học từ Sổ tay là chính thẻ đó, dù id của từ chỉ là vị trí
    @Test fun theVocabIdOfANotebookWordIsItsCardId() {
        for (id in ids) assertEquals(id, Notebook.vocabId(VocabEntry(0, "w", "n", cardId = id)))
    }

    // AC-28
    @Test fun theVocabIdOfAFlashCardWordIsUnchanged() {
        assertEquals("chunk-w1", Notebook.vocabId(VocabEntry(5, "w", "n", chunkId = "w1")))
        assertEquals("vocab-7", Notebook.vocabId(VocabEntry(7, "w", "n")))
    }

    // AC-19
    @Test fun aChunkFitsThroughItsVariant() {
        val chunk = Chunk("w1", "work", "take a break", "nghỉ", "He took a break.", variants = listOf("took a break"))
        assertTrue(FullPractice.fits(chunk))
    }

    // AC-19
    @Test fun theSameSentenceDoesNotFitWithoutTheVariant() {
        assertFalse(FullPractice.fits(Chunk("w1", "work", "take a break", "nghỉ", "He took a break.")))
    }

    // AC-19, AC-20
    @Test fun aSentenceThatIsOnlyTheVariantDoesNotFit() {
        assertFalse(FullPractice.fits(Chunk("w1", "work", "take a break", "nghỉ", "Took a break.", variants = listOf("took a break"))))
    }
}
