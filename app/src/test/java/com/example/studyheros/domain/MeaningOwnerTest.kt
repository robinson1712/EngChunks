package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MeaningOwnerTest {
    private val chunks = listOf(
        VocabEntry(1, "give up", "Bỏ cuộc").toChunk(),
        VocabEntry(2, "throw in the towel", "  bỏ   cuộc ").toChunk(),
        VocabEntry(3, "hot dog", "xúc xích").toChunk(),
    )

    private fun MatchState.tap(picked: String, tapped: String) = answer(picked, meaningOwner(chunks, picked, tapped))

    // AC-14
    @Test fun eitherOfTwoIdenticalMeaningsCountsForThePickedWord() {
        assertEquals("1", meaningOwner(chunks, "1", "2"))
        assertEquals("2", meaningOwner(chunks, "2", "1"))
        assertEquals("1", meaningOwner(chunks, "1", "1"))
    }

    // AC-14
    @Test fun aDifferentMeaningStaysWithTheTappedTile() {
        assertEquals("3", meaningOwner(chunks, "1", "3"))
        assertEquals("1", meaningOwner(chunks, "3", "1"))
    }

    // AC-14: khác dấu là khác nghĩa
    @Test fun meaningsThatDifferByAToneMarkAreNotTheSame() {
        val two = listOf(VocabEntry(1, "cow", "bò").toChunk(), VocabEntry(2, "bundle", "bó").toChunk())
        assertEquals("2", meaningOwner(two, "1", "2"))
    }

    // AC-14
    @Test fun theRoundCanBeFinishedByTappingTheSwappedTiles() {
        val done = MatchState(3).tap("1", "2").tap("2", "1").tap("3", "3")
        assertEquals(setOf("1", "2", "3"), done.matched)
        assertEquals(0, done.mistakes)
    }

    // AC-14
    @Test fun aWrongTileIsStillAMistake() {
        val state = MatchState(3).tap("1", "3")
        assertEquals(emptySet<String>(), state.matched)
        assertEquals(1, state.mistakes)
    }
}
