package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuePickTest {
    private fun item(id: Int) = ReviewItem(VocabEntry(id, "word$id", "nghĩa $id"), null)
    private fun due(vararg ids: Int) = ids.map { item(it) }
    private fun ids(items: List<ReviewItem>) = items.map { it.word.id }

    // ---- picked ----

    // AC-3
    @Test fun everyDueWordIsPickedWhenNothingIsSkipped() {
        assertEquals(listOf(1, 2, 3), ids(DuePick.picked(due(1, 2, 3), emptySet())))
    }

    // AC-7
    @Test fun pickedOfEmptyDueListIsEmpty() {
        assertTrue(DuePick.picked(emptyList(), emptySet()).isEmpty())
        assertTrue(DuePick.picked(emptyList(), setOf(1, 2)).isEmpty())
    }

    // AC-8
    @Test fun pickedLeavesOutSkippedWordsAndKeepsReviewOrder() {
        assertEquals(listOf(9, 7, 1), ids(DuePick.picked(due(9, 4, 7, 2, 1), setOf(4, 2))))
    }

    // AC-12
    @Test fun pickedIsEmptyWhenEveryDueWordIsSkipped() {
        assertTrue(DuePick.picked(due(1, 2, 3), setOf(1, 2, 3)).isEmpty())
    }

    // AC-12
    @Test fun theOnlyDueWordCanBeSkipped() {
        assertTrue(DuePick.picked(due(1), setOf(1)).isEmpty())
        assertEquals(listOf(1), ids(DuePick.picked(due(1), emptySet())))
    }

    // AC-14
    @Test fun skippedIdThatIsNotDueDoesNotAffectPickedWords() {
        assertEquals(listOf(1, 2), ids(DuePick.picked(due(1, 2), setOf(99))))
    }

    // AC-14
    @Test fun newlyDueWordIsPickedWhileSkippedOneStaysOut() {
        assertEquals(listOf(5, 1, 3), ids(DuePick.picked(due(5, 1, 2, 3), setOf(2))))
    }

    // AC-14
    @Test fun skippedWordStaysOutWhenItBecomesDueAgain() {
        val skipped = setOf(2)
        assertEquals(listOf(1), ids(DuePick.picked(due(1), skipped)))
        assertEquals(listOf(1), ids(DuePick.picked(due(1, 2), skipped)))
    }

    // ---- toggle ----

    // AC-3
    @Test fun toggleSkipsATickedWord() {
        assertEquals(setOf(2), DuePick.toggle(due(1, 2, 3), emptySet(), 2))
    }

    // AC-3
    @Test fun toggleTicksASkippedWordAgain() {
        assertEquals(setOf(1), DuePick.toggle(due(1, 2, 3), setOf(1, 2), 2))
    }

    // AC-3
    @Test fun togglingTwiceReturnsToTheStartingChoice() {
        val d = due(1, 2, 3)
        val once = DuePick.toggle(d, setOf(3), 1)
        assertEquals(setOf(3), DuePick.toggle(d, once, 1))
    }

    // AC-5
    @Test fun toggleCanSkipTheOnlyDueWord() {
        assertEquals(setOf(1), DuePick.toggle(due(1), emptySet(), 1))
        assertEquals(emptySet<Int>(), DuePick.toggle(due(1), setOf(1), 1))
    }

    // AC-5
    @Test fun toggleCanSkipTheLastTickedWord() {
        assertEquals(setOf(1, 2, 3), DuePick.toggle(due(1, 2, 3), setOf(1, 2), 3))
    }

    // AC-3
    @Test fun toggleOfUnknownIdChangesNothing() {
        assertEquals(emptySet<Int>(), DuePick.toggle(due(1, 2), emptySet(), 99))
        assertEquals(setOf(1), DuePick.toggle(due(1, 2), setOf(1), 99))
    }

    // AC-14
    @Test fun toggleOfSkippedIdThatIsNotDueDoesNotForgetIt() {
        assertEquals(setOf(99), DuePick.toggle(due(1, 2), setOf(99), 99))
    }

    // AC-7
    @Test fun toggleOnEmptyDueListChangesNothing() {
        assertEquals(setOf(4), DuePick.toggle(emptyList(), setOf(4), 4))
        assertEquals(emptySet<Int>(), DuePick.toggle(emptyList(), emptySet(), 1))
    }

    // AC-14
    @Test fun toggleRemembersSkippedWordsThatAreNotDue() {
        val d = due(1, 2)
        assertEquals(setOf(99, 1), DuePick.toggle(d, setOf(99), 1))
        assertEquals(setOf(99), DuePick.toggle(d, setOf(99, 1), 1))
    }

    // AC-3
    @Test fun toggleDoesNotChangeTheReviewOrder() {
        val d = due(3, 1, 2)
        val skipped = DuePick.toggle(d, DuePick.toggle(d, emptySet(), 1), 1)
        assertEquals(listOf(3, 1, 2), ids(DuePick.picked(d, skipped)))
        assertEquals(listOf(3, 1, 2), ids(d))
    }

    // ---- toggleAll ----

    // AC-4
    @Test fun toggleAllSkipsEveryDueWordWhenAllAreTicked() {
        assertEquals(setOf(1, 2, 3), DuePick.toggleAll(due(1, 2, 3), emptySet()))
    }

    // AC-4
    @Test fun toggleAllTicksEveryWordWhenOnlyOneIsSkipped() {
        assertEquals(emptySet<Int>(), DuePick.toggleAll(due(1, 2, 3), setOf(2)))
    }

    // AC-4
    @Test fun toggleAllTicksEveryWordWhenAllAreSkipped() {
        assertEquals(emptySet<Int>(), DuePick.toggleAll(due(1, 2, 3), setOf(1, 2, 3)))
    }

    // AC-4
    @Test fun toggleAllWorksBothWaysForASingleWord() {
        assertEquals(setOf(1), DuePick.toggleAll(due(1), emptySet()))
        assertEquals(emptySet<Int>(), DuePick.toggleAll(due(1), setOf(1)))
    }

    // AC-7
    @Test fun toggleAllOnEmptyDueListChangesNothing() {
        assertEquals(emptySet<Int>(), DuePick.toggleAll(emptyList(), emptySet()))
        assertEquals(setOf(5), DuePick.toggleAll(emptyList(), setOf(5)))
    }

    // AC-14
    @Test fun toggleAllSkippingEverythingKeepsSkippedWordsThatAreNotDue() {
        // Không từ đến hạn nào đang bị bỏ, dù có id cũ: phải bỏ hết.
        assertEquals(setOf(99, 1, 2), DuePick.toggleAll(due(1, 2), setOf(99)))
    }

    // AC-14
    @Test fun toggleAllTickingEverythingKeepsSkippedWordsThatAreNotDue() {
        assertEquals(setOf(99), DuePick.toggleAll(due(1, 2), setOf(99, 2)))
    }
}
