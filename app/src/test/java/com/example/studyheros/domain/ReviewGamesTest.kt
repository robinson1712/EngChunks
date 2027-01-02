package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ReviewGamesTest {
    private val names = listOf(
        "apple", "banana", "cherry", "mango", "grape", "lemon", "peach", "melon", "papaya", "guava",
        "olive", "carrot", "potato", "tomato", "onion", "garlic", "pepper", "ginger", "radish", "celery",
        "pumpkin", "spinach", "lettuce", "turnip", "parsley",
    )

    private fun w(id: Int, word: String = names[id - 1], meaning: String = "nghĩa $id", example: String = "") =
        VocabEntry(id, word, meaning, example)

    /** Từ có câu dùng được. */
    private fun u(id: Int, meaning: String = "nghĩa $id") =
        w(id, meaning = meaning, example = "I bought a ${names[id - 1]} at the market today.")

    private fun item(v: VocabEntry) = ReviewItem(v, null)
    private fun queue(vararg ids: Int) = ids.map { item(w(it)) }
    private fun ids(words: List<VocabEntry>) = words.map { it.id }
    private fun ReviewGames.Batch.ids() = items.map { it.word.id }

    // AC-6
    @Test fun fullTakesFiveAndMatchAndTypingTakeTwenty() {
        assertEquals(5, ReviewStyle.FULL.batchSize)
        assertEquals(20, ReviewStyle.MATCH.batchSize)
        assertEquals(20, ReviewStyle.TYPING.batchSize)
        assertEquals(5, ReviewGames.FULL_SIZE)
    }

    // AC-6
    @Test fun batchOfEmptyQueueIsEmptyInBothBranches() {
        for (mode in ReviewMode.entries) {
            val b = ReviewGames.batch(mode, emptyList(), emptySet(), 5)
            assertTrue(b.items.isEmpty())
            assertEquals(0, b.rest)
        }
    }

    // AC-6
    @Test fun batchOfExactlyTheLimitLeavesNothing() {
        for (mode in ReviewMode.entries) {
            val b = ReviewGames.batch(mode, queue(1, 2, 3, 4, 5), emptySet(), 5)
            assertEquals(listOf(1, 2, 3, 4, 5), b.ids())
            assertEquals(0, b.rest)
            assertEquals(setOf(1, 2, 3, 4, 5), b.seen)
        }
    }

    // AC-6
    @Test fun batchOneOverTheLimitKeepsQueueOrderAndCountsOneLeft() {
        for (mode in ReviewMode.entries) {
            val b = ReviewGames.batch(mode, queue(6, 5, 4, 3, 2, 1), emptySet(), 5)
            assertEquals(listOf(6, 5, 4, 3, 2), b.ids())
            assertEquals(1, b.rest)
            assertEquals(setOf(6, 5, 4, 3, 2), b.seen)
        }
    }

    // AC-6
    @Test fun batchOfTwentyFromTwentyOne() {
        val b = ReviewGames.batch(ReviewMode.SMART, (1..21).map { item(w(it)) }, emptySet(), 20)
        assertEquals((1..20).toList(), b.ids())
        assertEquals(1, b.rest)
    }

    // AC-7
    @Test fun smartTakesUnseenFirstThenSeenKeepingOrderInEachGroup() {
        val b = ReviewGames.batch(ReviewMode.SMART, queue(1, 2, 3, 4, 5, 6), setOf(1, 2, 3), 5)
        assertEquals(listOf(4, 5, 6, 1, 2), b.ids())
        assertEquals(1, b.rest)
        assertEquals(setOf(1, 2, 3, 4, 5, 6), b.seen)
    }

    // AC-7
    @Test fun smartStillGivesWordsWhenAllWereSeen() {
        val b = ReviewGames.batch(ReviewMode.SMART, queue(1, 2), setOf(1, 2), 5)
        assertEquals(listOf(1, 2), b.ids())
        assertEquals(0, b.rest)
    }

    // AC-8
    @Test fun pickedTakesOnlyUnseenWords() {
        val b = ReviewGames.batch(ReviewMode.PICKED, queue(1, 2, 3, 4, 5, 6, 7), setOf(1, 2, 3, 4, 5), 5)
        assertEquals(listOf(6, 7), b.ids())
        assertEquals(0, b.rest)
        assertEquals(setOf(1, 2, 3, 4, 5, 6, 7), b.seen)
    }

    // AC-8
    @Test fun pickedRestCountsOnlyUnseenWords() {
        val b = ReviewGames.batch(ReviewMode.PICKED, queue(1, 2, 3, 4, 5, 6), setOf(1, 2), 3)
        assertEquals(listOf(3, 4, 5), b.ids())
        assertEquals(1, b.rest)
    }

    // AC-8
    @Test fun pickedStartsOverWhenAllWereSeen() {
        val b = ReviewGames.batch(ReviewMode.PICKED, queue(1, 2, 3), setOf(1, 2, 3), 2)
        assertEquals(listOf(1, 2), b.ids())
        assertEquals(1, b.rest)
        assertEquals(setOf(1, 2), b.seen)
    }

    // AC-9
    @Test fun sameTextWordIsLeftOutAndStillCounted() {
        val q = listOf(item(w(1, "Apple")), item(w(2, "apple!")), item(w(3)))
        for (mode in ReviewMode.entries) {
            val b = ReviewGames.batch(mode, q, emptySet(), 5)
            assertEquals(listOf(1, 3), b.ids())
            assertEquals(1, b.rest)
            assertEquals(setOf(1, 3), b.seen)
        }
    }

    // AC-7, AC-9
    @Test fun leftOutTwinComesFirstInNextSmartBatch() {
        val q = listOf(item(w(1, "Apple")), item(w(2, "apple!")), item(w(3)))
        val b = ReviewGames.batch(ReviewMode.SMART, q, setOf(1, 3), 5)
        assertEquals(listOf(2, 3), b.ids())
        assertEquals(1, b.rest)
    }

    // AC-8, AC-9
    @Test fun leftOutTwinIsTheNextPickedBatch() {
        val q = listOf(item(w(1, "Apple")), item(w(2, "apple!")), item(w(3)))
        val b = ReviewGames.batch(ReviewMode.PICKED, q, setOf(1, 3), 5)
        assertEquals(listOf(2), b.ids())
        assertEquals(0, b.rest)
    }

    // AC-9
    @Test fun symbolOnlyWordsAreComparedExactly() {
        val different = listOf(item(w(1, "+")), item(w(2, "-")))
        assertEquals(listOf(1, 2), ReviewGames.batch(ReviewMode.SMART, different, emptySet(), 5).ids())
        val twins = listOf(item(w(1, "+")), item(w(2, "+")))
        assertEquals(listOf(1), ReviewGames.batch(ReviewMode.SMART, twins, emptySet(), 5).ids())
    }

    // AC-10, AC-12
    @Test fun noFillersWhenAlreadyEnough() {
        assertTrue(ReviewGames.fillers(listOf(w(1), w(2), w(3)), listOf(w(4), w(5)), 3).isEmpty())
    }

    // AC-12
    @Test fun fillersAreTakenInPoolOrderUntilMinimum() {
        val f = ReviewGames.fillers(listOf(w(1)), listOf(w(4), w(3), w(2)), 3)
        assertEquals(listOf(4, 3), ids(f))
    }

    // AC-12
    @Test fun fillersSkipSameIdSameTextAndSameMeaning() {
        val words = listOf(w(1, "apple", "quả táo"))
        val pool = listOf(
            w(1, "apple", "quả táo"),
            w(2, "APPLE.", "khác"),
            w(3, "pome", "  QUẢ   táo "),
            w(4, "banana", "quả chuối"),
        )
        assertEquals(listOf(4), ids(ReviewGames.fillers(words, pool, 3)))
    }

    // AC-12
    @Test fun fillersDoNotDuplicateEachOther() {
        val pool = listOf(
            w(2, "banana", "quả chuối"),
            w(2, "banana", "quả chuối"),
            w(3, "Banana!", "khác"),
            w(4, "plantain", "Quả Chuối"),
            w(5, "cherry", "anh đào"),
        )
        assertEquals(listOf(2, 5), ids(ReviewGames.fillers(listOf(w(1)), pool, 4)))
    }

    // AC-12
    @Test fun fillersReturnFewerWhenPoolIsTooSmall() {
        assertEquals(listOf(2), ids(ReviewGames.fillers(listOf(w(1)), listOf(w(2)), 4)))
        assertTrue(ReviewGames.fillers(listOf(w(1)), emptyList(), 4).isEmpty())
    }

    // AC-11
    @Test fun optionsContainStageWordsAndFillers() {
        val stage = ReviewStage(ReviewGame.FILL_BLANK, listOf(w(1), w(2)), listOf(w(3), w(4)))
        val o = stage.options(w(1))
        assertEquals(4, o.size)
        assertEquals(setOf(1, 2, 3, 4), ids(o).toSet())
    }

    // AC-11
    @Test fun optionsDropSameMeaningAsTheAnswerButKeepTheAnswer() {
        val a = w(1, meaning = "bỏ cuộc")
        val twin = w(2, meaning = "  Bỏ   CUỘC ")
        val stage = ReviewStage(ReviewGame.FILL_BLANK, listOf(a, twin, w(3)), listOf(w(4)))
        assertEquals(setOf(1, 3, 4), ids(stage.options(a)).toSet())
        assertEquals(setOf(2, 3, 4), ids(stage.options(twin)).toSet())
        assertEquals(setOf(1, 2, 3, 4), ids(stage.options(stage.words[2])).toSet())
    }

    // AC-1, AC-5
    @Test fun planIsEmptyWithoutWordsOrForFlip() {
        for (style in ReviewStyle.entries) {
            assertTrue(ReviewGames.plan(style, emptyList(), listOf(w(9)), Random(1)).isEmpty())
        }
        assertTrue(ReviewGames.plan(ReviewStyle.FLIP, listOf(u(1)), listOf(w(9)), Random(1)).isEmpty())
    }

    // AC-10
    @Test fun matchSplitsRoundsLikeFlashCard() {
        val words = (1..12).map { w(it) }
        val stages = ReviewGames.plan(ReviewStyle.MATCH, words, emptyList(), Random(3))
        assertTrue(stages.all { it.game == ReviewGame.MATCH })
        assertEquals(Vocab.rounds(words).map { ids(it) }, stages.map { ids(it.words) })
        assertTrue(stages.all { it.words.size <= 5 })
        stages.forEach { assertEquals(maxOf(0, 3 - it.words.size), it.fillers.size) }
    }

    // AC-10, AC-12
    @Test fun matchWithOneWordAddsTwoFillersFromPool() {
        val stages = ReviewGames.plan(ReviewStyle.MATCH, listOf(w(1)), listOf(w(2), w(3), w(4)), Random(1))
        assertEquals(1, stages.size)
        assertEquals(listOf(1), ids(stages[0].words))
        assertEquals(setOf(2, 3), ids(stages[0].fillers).toSet())
    }

    // AC-10, AC-12
    @Test fun matchWithThreeWordsNeedsNoFiller() {
        val stages = ReviewGames.plan(ReviewStyle.MATCH, listOf(w(1), w(2), w(3)), listOf(w(4)), Random(1))
        assertEquals(1, stages.size)
        assertTrue(stages[0].fillers.isEmpty())
    }

    // AC-10, AC-12
    @Test fun matchFillsShortRoundFromOtherWordsOfTheTurnBeforePool() {
        // Từ 1 và 4 trùng nghĩa nên phải tách vòng; vòng thiếu luôn bù được từ các từ khác của lượt.
        val words = listOf(w(1, meaning = "x"), w(2), w(3), w(4, meaning = "x"))
        val stages = ReviewGames.plan(ReviewStyle.MATCH, words, listOf(w(10), w(11), w(12)), Random(1))
        assertTrue(stages.size >= 2)
        stages.forEach { s ->
            assertEquals(3, s.words.size + s.fillers.size)
            assertTrue(ids(s.fillers).all { it in 1..4 })
        }
    }

    // AC-10, AC-12
    @Test fun matchAcceptsFewerPairsWhenVocabularyIsTooSmall() {
        val stages = ReviewGames.plan(ReviewStyle.MATCH, listOf(w(1)), emptyList(), Random(1))
        assertEquals(1, stages.size)
        assertTrue(stages[0].fillers.isEmpty())
    }

    // AC-6, AC-16
    @Test fun typingAloneIsOneStageInGivenOrderWithoutFillers() {
        val words = (1..20).map { w(it) }
        for (seed in 0..4) {
            val stages = ReviewGames.plan(ReviewStyle.TYPING, words, listOf(w(21)), Random(seed))
            assertEquals(1, stages.size)
            assertEquals(ReviewGame.TYPING, stages[0].game)
            assertEquals((1..20).toList(), ids(stages[0].words))
            assertTrue(stages[0].fillers.isEmpty())
        }
    }

    // AC-14, AC-15
    @Test fun fullPlaysGamesInOrderWithTheSameWords() {
        val words = (1..5).map { u(it) }
        words.forEach { assertTrue(FullPractice.fits(it.word, it.example)) }
        for (seed in 0..4) {
            val stages = ReviewGames.plan(ReviewStyle.FULL, words, emptyList(), Random(seed))
            assertEquals(
                listOf(ReviewGame.MATCH, ReviewGame.FILL_BLANK, ReviewGame.TYPING, ReviewGame.BUILD, ReviewGame.SPEAK),
                stages.map { it.game },
            )
            assertEquals(listOf(1, 2, 3, 4, 5), ids(stages[0].words))
            stages.forEach {
                assertEquals(5, it.words.size)
                assertEquals(setOf(1, 2, 3, 4, 5), ids(it.words).toSet())
                assertTrue(it.fillers.isEmpty())
            }
        }
    }

    // AC-15
    @Test fun wordWithoutUsableSentenceOnlyAppearsInMatchAndTyping() {
        val words = listOf(u(1), u(2), u(3), u(4), w(5))
        val stages = ReviewGames.plan(ReviewStyle.FULL, words, listOf(w(9)), Random(2))
        assertEquals(5, stages.size)
        for (s in stages) {
            val expected = if (s.game == ReviewGame.MATCH || s.game == ReviewGame.TYPING) setOf(1, 2, 3, 4, 5) else setOf(1, 2, 3, 4)
            assertEquals(s.game.name, expected, ids(s.words).toSet())
        }
    }

    // AC-15
    @Test fun fullWithoutAnyUsableSentenceOnlyHasMatchAndTyping() {
        val stages = ReviewGames.plan(ReviewStyle.FULL, listOf(w(1), w(2), w(3)), listOf(w(4)), Random(1))
        assertEquals(listOf(ReviewGame.MATCH, ReviewGame.TYPING), stages.map { it.game })
    }

    // AC-15
    @Test fun topicPhraseVariantMakesSentenceUsable() {
        val phrase = VocabEntry(1, "leave a review", "viết đánh giá", "She left a review on the website.", variants = listOf("left a review"))
        val games = ReviewGames.plan(ReviewStyle.FULL, listOf(phrase), emptyList(), Random(1)).map { it.game }
        assertTrue(ReviewGame.FILL_BLANK in games)
        assertTrue(ReviewGame.BUILD in games)
        assertTrue(ReviewGame.SPEAK in games)
    }

    // AC-11, AC-12
    @Test fun oneWordGetsThreeFillersForFillBlank() {
        val stages = ReviewGames.plan(ReviewStyle.FULL, listOf(u(1)), listOf(w(2), w(3), w(4), w(5)), Random(1))
        val fill = stages.single { it.game == ReviewGame.FILL_BLANK }
        assertEquals(setOf(2, 3, 4), ids(fill.fillers).toSet())
        assertEquals(setOf(1, 2, 3, 4), ids(fill.options(fill.words[0])).toSet())
    }

    // AC-12
    @Test fun fillBlankFillersComeFromTheTurnBeforePool() {
        val words = listOf(u(1), w(2), w(3), w(4))
        val stages = ReviewGames.plan(ReviewStyle.FULL, words, listOf(w(10), w(11), w(12)), Random(1))
        val fill = stages.single { it.game == ReviewGame.FILL_BLANK }
        assertEquals(setOf(2, 3, 4), ids(fill.fillers).toSet())
    }

    // AC-11
    @Test fun sameMeaningWordsAddFillersUntilEveryQuestionHasFourOptions() {
        val words = listOf(u(1, "x"), u(2, "x"), u(3), u(4))
        for (seed in 0..4) {
            val stages = ReviewGames.plan(ReviewStyle.FULL, words, listOf(w(10), w(11)), Random(seed))
            val fill = stages.single { it.game == ReviewGame.FILL_BLANK }
            assertEquals(listOf(10), ids(fill.fillers))
            fill.words.forEach { assertTrue(fill.options(it).size >= 4) }
            assertEquals(4, fill.options(fill.words.single { it.id == 1 }).size)
        }
    }

    // AC-11
    @Test fun fiveWordsWithOneTwinPairAlreadyHaveFourOptions() {
        val words = listOf(u(1, "x"), u(2, "x"), u(3), u(4), u(5))
        val stages = ReviewGames.plan(ReviewStyle.FULL, words, listOf(w(10)), Random(1))
        assertTrue(stages.single { it.game == ReviewGame.FILL_BLANK }.fillers.isEmpty())
    }

    // AC-12
    @Test fun fillBlankAcceptsFewerOptionsWhenVocabularyIsTooSmall() {
        val stages = ReviewGames.plan(ReviewStyle.FULL, listOf(u(1)), listOf(w(2)), Random(1))
        val fill = stages.single { it.game == ReviewGame.FILL_BLANK }
        assertEquals(setOf(1, 2), ids(fill.options(fill.words[0])).toSet())
    }
}
