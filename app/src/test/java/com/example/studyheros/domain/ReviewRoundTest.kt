package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReviewRoundTest {
    private val today: LocalDate = LocalDate.of(2027, 1, 2)

    private fun w(id: Int) = VocabEntry(id, "word$id", "nghĩa $id")
    private fun stage(game: ReviewGame, vararg ids: Int, fillers: List<Int> = emptyList()) =
        ReviewStage(game, ids.map { w(it) }, fillers.map { w(it) })

    private fun round(style: ReviewStyle, vararg stages: ReviewStage) = ReviewRound(style, stages.toList())

    /** Chạy một chuỗi thao tác, gom mọi lần ghi theo thứ tự. */
    private class Play(var round: ReviewRound) {
        val writes = mutableListOf<ReviewRound.Write>()
        fun answer(id: Int, recall: Recall) = take(round.answered(id, recall))
        fun finish() = take(round.finishStage())
        private fun take(n: ReviewRound.Next): List<ReviewRound.Write> {
            round = n.round
            writes += n.writes
            return n.writes
        }
    }

    private fun write(id: Int, recall: Recall, drill: Boolean = false) = ReviewRound.Write(id, recall, drill)

    private fun apply(start: SpacedRepetition.Schedule?, writes: List<ReviewRound.Write>): SpacedRepetition.Schedule? =
        writes.fold(start) { s, x ->
            if (x.drill) SpacedRepetition.drill(s, x.recall, today) else SpacedRepetition.practice(s, x.recall, today)
        }

    private fun fullRound() = round(
        ReviewStyle.FULL,
        stage(ReviewGame.MATCH, 1, 2),
        stage(ReviewGame.FILL_BLANK, 1),
        stage(ReviewGame.TYPING, 1, 2),
        stage(ReviewGame.BUILD, 1),
        stage(ReviewGame.SPEAK, 1),
    )

    // AC-14
    @Test fun severalMatchRoundsCountAsOneStep() {
        val p = Play(
            round(
                ReviewStyle.FULL,
                stage(ReviewGame.MATCH, 1),
                stage(ReviewGame.MATCH, 2),
                stage(ReviewGame.FILL_BLANK, 1),
                stage(ReviewGame.TYPING, 1),
            ),
        )
        val seen = mutableListOf<Int>()
        repeat(4) {
            assertEquals(3, p.round.steps)
            seen += p.round.step
            p.finish()
        }
        assertEquals(listOf(1, 1, 2, 3), seen)
        assertTrue(p.round.done)
        assertNull(p.round.stage)
        assertEquals(3, p.round.step)
    }

    // AC-15
    @Test fun stepsOnlyCountGamesThatArePlayed() {
        val r = round(ReviewStyle.FULL, stage(ReviewGame.MATCH, 1), stage(ReviewGame.TYPING, 1))
        assertEquals(2, r.steps)
        assertEquals(1, r.step)
    }

    // AC-13
    @Test fun answerOnFillerChangesNothing() {
        val r = round(ReviewStyle.MATCH, stage(ReviewGame.MATCH, 1, fillers = listOf(2, 3)))
        val n = r.answered(2, Recall.FORGOT)
        assertEquals(r, n.round)
        assertTrue(n.writes.isEmpty())
        assertFalse(n.round.unsaved)
    }

    // AC-13, AC-18
    @Test fun fillerThatBelongsToAnotherRoundIsNotGradedHere() {
        val p = Play(round(ReviewStyle.MATCH, stage(ReviewGame.MATCH, 1, 2, 3), stage(ReviewGame.MATCH, 4, fillers = listOf(1, 2))))
        p.finish()
        assertTrue(p.answer(1, Recall.FORGOT).isEmpty())
    }

    // AC-21
    @Test fun answerForWordNotOnScreenChangesNothing() {
        val r = fullRound()
        val n = r.answered(99, Recall.FORGOT)
        assertEquals(r, n.round)
        assertTrue(n.writes.isEmpty())
    }

    // AC-20
    @Test fun speakingNeverAffectsTheSchedule() {
        val r = round(ReviewStyle.FULL, stage(ReviewGame.SPEAK, 1))
        val n = r.answered(1, Recall.FORGOT)
        assertEquals(r, n.round)
        assertTrue(n.writes.isEmpty())
        assertTrue(r.finishStage().writes.isEmpty())
    }

    // AC-27
    @Test fun callsAfterTheRoundIsOverDoNothing() {
        val p = Play(round(ReviewStyle.TYPING, stage(ReviewGame.TYPING, 1)))
        p.finish()
        val over = p.round
        assertTrue(over.done)
        assertTrue(p.answer(1, Recall.FORGOT).isEmpty())
        assertEquals(over, p.round)
        assertTrue(p.finish().isEmpty())
        assertEquals(over, p.round)
    }

    // AC-18, AC-22
    @Test fun matchAloneWritesEveryMistakeAtOnceAndOnlyTheFirstIsReal() {
        val p = Play(round(ReviewStyle.MATCH, stage(ReviewGame.MATCH, 1, 2, 3)))
        assertEquals(listOf(write(1, Recall.FORGOT)), p.answer(1, Recall.FORGOT))
        assertEquals(listOf(write(1, Recall.FORGOT, drill = true)), p.answer(1, Recall.FORGOT))
        assertTrue(p.answer(1, Recall.REMEMBERED).isEmpty())
        assertTrue(p.finish().isEmpty())
    }

    // AC-18
    @Test fun matchAloneWritesCleanWordsWhenTheRoundEnds() {
        val p = Play(round(ReviewStyle.MATCH, stage(ReviewGame.MATCH, 1, 2, 3)))
        assertTrue(p.answer(1, Recall.REMEMBERED).isEmpty())
        assertTrue(p.answer(2, Recall.SHAKY).isEmpty())
        assertTrue(p.round.unsaved)
        assertEquals(setOf(write(1, Recall.REMEMBERED), write(2, Recall.SHAKY)), p.finish().toSet())
        assertEquals(2, p.writes.size)
        assertEquals(setOf(1, 2), p.round.written)
        assertFalse(p.round.unsaved)
    }

    // AC-19
    @Test fun typingAloneWritesEachWordWhenChecked() {
        val p = Play(round(ReviewStyle.TYPING, stage(ReviewGame.TYPING, 1, 2, 3)))
        assertEquals(listOf(write(1, Recall.REMEMBERED)), p.answer(1, Recall.REMEMBERED))
        assertFalse(p.round.unsaved)
        assertEquals(listOf(write(2, Recall.FORGOT)), p.answer(2, Recall.FORGOT))
        assertEquals(listOf(write(3, Recall.SHAKY)), p.answer(3, Recall.SHAKY))
        assertTrue(p.finish().isEmpty())
        assertEquals(setOf(1, 2, 3), p.round.written)
    }

    // AC-20
    @Test fun fullWritesRememberedWordsAfterTheirLastGradedGame() {
        val p = Play(fullRound())
        assertTrue(p.answer(1, Recall.REMEMBERED).isEmpty())
        assertTrue(p.answer(2, Recall.REMEMBERED).isEmpty())
        assertTrue(p.round.unsaved)
        assertTrue(p.finish().isEmpty()) // xong Nối từ
        assertTrue(p.answer(1, Recall.REMEMBERED).isEmpty())
        assertTrue(p.finish().isEmpty()) // xong Điền cụm
        assertTrue(p.answer(1, Recall.REMEMBERED).isEmpty()) // còn Ghép câu
        assertEquals(listOf(write(2, Recall.REMEMBERED)), p.answer(2, Recall.REMEMBERED)) // không còn trò chấm
        assertTrue(p.finish().isEmpty()) // xong Gõ chữ
        assertTrue(p.answer(1, Recall.REMEMBERED).isEmpty())
        assertEquals(listOf(write(1, Recall.REMEMBERED)), p.finish()) // xong Ghép câu
        assertFalse(p.round.unsaved)
        assertTrue(p.finish().isEmpty()) // xong Luyện nói
        assertEquals(2, p.writes.size)
    }

    // AC-20
    @Test fun fullKeepsTheWorstResultShakyOverRemembered() {
        val p = Play(fullRound())
        p.answer(1, Recall.SHAKY)
        p.finish()
        p.answer(1, Recall.REMEMBERED)
        p.finish()
        p.finish()
        p.answer(1, Recall.REMEMBERED)
        p.finish()
        assertEquals(Recall.SHAKY, p.round.results[1])
        assertEquals(listOf(write(1, Recall.SHAKY)), p.writes)
    }

    // AC-20
    @Test fun fullWritesAMistakeAtOnceAndExactlyOnce() {
        val p = Play(fullRound())
        p.answer(1, Recall.SHAKY)
        assertEquals(listOf(write(1, Recall.FORGOT)), p.answer(1, Recall.FORGOT))
        assertFalse(p.round.unsaved)
        assertTrue(p.answer(1, Recall.FORGOT).isEmpty())
        p.finish()
        p.answer(1, Recall.REMEMBERED)
        p.finish()
        p.answer(1, Recall.FORGOT)
        p.finish()
        p.answer(1, Recall.SHAKY)
        p.finish()
        p.finish()
        assertEquals(listOf(write(1, Recall.FORGOT)), p.writes)
        assertEquals(Recall.FORGOT, p.round.results[1])
    }

    // AC-20, AC-21
    @Test fun skippingTheLastGradedGameStillWritesEarlierAnswers() {
        val p = Play(fullRound())
        p.answer(1, Recall.REMEMBERED)
        assertTrue(p.finish().isEmpty())
        assertTrue(p.finish().isEmpty()) // bỏ qua Điền cụm
        assertTrue(p.finish().isEmpty()) // bỏ qua Gõ chữ, còn Ghép câu
        assertEquals(listOf(write(1, Recall.REMEMBERED)), p.finish()) // bỏ qua Ghép câu
    }

    // AC-21
    @Test fun skippingEveryGameWritesNothing() {
        val p = Play(fullRound())
        repeat(5) { p.finish() }
        assertTrue(p.round.done)
        assertTrue(p.writes.isEmpty())
        assertTrue(p.round.results.isEmpty())
        assertTrue(p.round.written.isEmpty())
    }

    // AC-25
    @Test fun nothingIsUnsavedBeforeAnyAnswer() {
        assertFalse(fullRound().unsaved)
    }

    // AC-17, AC-18
    @Test fun twoMismatchesOnANewWordGiveTwoLapsesAndThirtySixPercent() {
        val p = Play(round(ReviewStyle.MATCH, stage(ReviewGame.MATCH, 1, 2, 3)))
        p.answer(1, Recall.FORGOT)
        p.answer(1, Recall.FORGOT)
        p.finish()
        val s = apply(null, p.writes)!!
        assertEquals(0, s.level)
        assertEquals(today, s.nextReview)
        assertEquals(2, s.lapses)
        assertEquals(36, ForgettingCurve.percent(s, today))
    }

    // AC-17, AC-20
    @Test fun twoMistakesInFullCountOnlyOnce() {
        val p = Play(fullRound())
        p.answer(1, Recall.FORGOT)
        p.answer(1, Recall.FORGOT)
        val s = apply(SpacedRepetition.Schedule(2, today), p.writes)!!
        assertEquals(1, s.level)
        assertEquals(today, s.nextReview)
        assertEquals(1, s.lapses)
        assertEquals(60, ForgettingCurve.percent(s, today))
    }

    // AC-17, AC-18
    @Test fun cleanMatchOnDueWordMovesUpOneLevel() {
        val p = Play(round(ReviewStyle.MATCH, stage(ReviewGame.MATCH, 1, 2, 3)))
        p.answer(1, Recall.REMEMBERED)
        p.finish()
        val s = apply(SpacedRepetition.Schedule(1, today), p.writes)!!
        assertEquals(2, s.level)
        assertEquals(today.plusDays(7), s.nextReview)
        assertEquals(0, s.lapses)
        assertEquals(100, ForgettingCurve.percent(s, today))
    }

    // AC-17
    @Test fun shakyOnDueWordDropsOneLevel() {
        val p = Play(round(ReviewStyle.TYPING, stage(ReviewGame.TYPING, 1)))
        p.answer(1, Recall.SHAKY)
        val s = apply(SpacedRepetition.Schedule(1, today), p.writes)!!
        assertEquals(0, s.level)
        assertEquals(today.plusDays(1), s.nextReview)
        assertEquals(100, ForgettingCurve.percent(s, today))
    }

    // AC-17
    @Test fun everyStyleGivesTheSameScheduleForTheSameAnswer() {
        val start = SpacedRepetition.Schedule(1, today)
        val results = listOf(ReviewStyle.MATCH, ReviewStyle.TYPING, ReviewStyle.FULL).map { style ->
            val game = if (style == ReviewStyle.MATCH) ReviewGame.MATCH else ReviewGame.TYPING
            val p = Play(round(style, stage(game, 1)))
            p.answer(1, Recall.REMEMBERED)
            p.finish()
            apply(start, p.writes)!!
        }
        assertEquals(results[0], results[1])
        assertEquals(results[0], results[2])
    }

    // AC-22
    @Test fun firstWriteOfANewRoundClearsTodaysEarlierMistake() {
        val start = SpacedRepetition.Schedule(1, today, lapses = 1, lapsedAt = today.atTime(8, 0))
        val p = Play(round(ReviewStyle.TYPING, stage(ReviewGame.TYPING, 1)))
        p.answer(1, Recall.REMEMBERED)
        assertEquals(listOf(write(1, Recall.REMEMBERED, drill = false)), p.writes)
        val s = apply(start, p.writes)!!
        assertEquals(0, s.lapses)
        assertNull(s.lapsedAt)
        assertEquals(1, s.level)
        assertEquals(today.plusDays(3), s.nextReview)
        assertEquals(100, ForgettingCurve.percent(s, today))
    }
}
