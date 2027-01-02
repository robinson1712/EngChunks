package com.example.studyheros.ui.review

import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewRound
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReviewGameUiStateTest {
    private val today: LocalDate = LocalDate.of(2027, 1, 2)
    private val due = SpacedRepetition.Schedule(1, today)
    private val later = SpacedRepetition.Schedule(2, today.plusDays(7))
    private val lapsed = SpacedRepetition.Schedule(0, today, lapses = 1, lapsedAt = today.atTime(9, 0))

    private fun item(id: Int) = ReviewItem(VocabEntry(id, "word$id", "nghĩa $id"), due)

    private fun state(mode: ReviewMode, rest: Int, schedules: Map<Int, SpacedRepetition.Schedule>, vararg ids: Int) =
        ReviewGameUiState(mode, ids.map { item(it) }, ReviewRound(ReviewStyle.TYPING, emptyList()), rest, schedules = schedules)

    // AC-29
    @Test fun smartCountsRestAndTurnWordsStillDue() {
        // Từ 1 đã nhớ (hẹn sau), từ 2 sai (vẫn đến hạn), từ 3 chưa trả lời (lịch cũ đến hạn).
        val ui = state(ReviewMode.SMART, 4, mapOf(1 to later, 2 to lapsed), 1, 2, 3)
        assertEquals(6, ui.remaining(today))
    }

    // AC-29
    @Test fun smartIsZeroWhenEverythingWasRemembered() {
        assertEquals(0, state(ReviewMode.SMART, 0, mapOf(1 to later, 2 to later), 1, 2).remaining(today))
    }

    // AC-29
    @Test fun smartCountsASingleWrongWordWithNoRest() {
        assertEquals(1, state(ReviewMode.SMART, 0, mapOf(1 to lapsed), 1).remaining(today))
    }

    // AC-30
    @Test fun pickedOnlyCountsWordsNotYetSeen() {
        assertEquals(3, state(ReviewMode.PICKED, 3, mapOf(1 to lapsed), 1, 2).remaining(today))
        assertEquals(0, state(ReviewMode.PICKED, 0, mapOf(1 to lapsed), 1, 2).remaining(today))
    }
}
