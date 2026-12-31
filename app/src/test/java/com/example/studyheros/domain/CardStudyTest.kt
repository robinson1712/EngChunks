package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CardStudyTest {
    private val today = LocalDate.of(2026, 1, 15)
    private val schedule = SpacedRepetition.Schedule(0, today)

    private fun card(id: String, text: String, meaning: String = "nghĩa $id", example: String = "", topicId: String = "") =
        Flashcard(id, text, meaning, topicId, schedule, example)

    private val a = card("chunk-w1", "take a break", "nghỉ một lát", "I take a break at noon.", "work")
    private val b = card("vocab-1610612737", "hot dog", "xúc xích", "I eat a hot dog.", "vocab")
    private val c = card("own-3f2b9c1e-7a44-4d0b-9e51-0c6f2a8d1b77", "give up", "bỏ cuộc", "Never give up now.")
    private val d = card("own-d", "look after", "chăm sóc", "I look after my cat.")
    private val e = card("own-e", "run out", "hết sạch", "We run out of milk.")
    private val f = card("own-f", "set off", "khởi hành", "We set off early.")
    private val g = card("own-g", "turn down", "từ chối", "They turn down the offer.")
    private val all = listOf(a, b, c, d, e, f, g)
    private fun ids(vararg cards: Flashcard) = cards.map { it.id }

    // AC-3, AC-18: cỡ lượt học và id câu hỏi riêng
    @Test fun choosesBetweenFourAndSixCards() {
        assertEquals(4, CardStudy.MIN)
        assertEquals(6, CardStudy.MAX)
        assertEquals("Học thẻ trong Sổ tay", CardStudy.TITLE) // AC-24
    }

    // AC-7
    @Test fun lessonChunkSelectionStaysThreeToSix() {
        assertEquals(3, ChunkSelection.MIN)
        assertEquals(6, ChunkSelection.MAX)
        assertTrue(ChunkSelection.canStart(listOf("1", "2", "3")))
    }

    // AC-3
    @Test fun toggleAddsTheFirstCard() {
        assertEquals(ids(a), CardStudy.toggle(emptyList(), a.id, all))
    }

    // AC-3
    @Test fun toggleAppendsAtTheEndInTheOrderChosen() {
        assertEquals(ids(c, a, b), CardStudy.toggle(ids(c, a), b.id, all))
    }

    // AC-3
    @Test fun toggleRemovesASelectedCardAndKeepsTheOrderOfTheOthers() {
        assertEquals(ids(c, b), CardStudy.toggle(ids(c, a, b), a.id, all))
        assertEquals(emptyList<String>(), CardStudy.toggle(ids(a), a.id, all))
    }

    // AC-3
    @Test fun toggleAcceptsTheSixthCard() {
        assertEquals(ids(a, b, c, d, e, f), CardStudy.toggle(ids(a, b, c, d, e), f.id, all))
    }

    // AC-3
    @Test fun toggleIgnoresTheSeventhCard() {
        assertEquals(ids(a, b, c, d, e, f), CardStudy.toggle(ids(a, b, c, d, e, f), g.id, all))
    }

    // AC-3
    @Test fun toggleStillRemovesACardWhenSixAreSelected() {
        assertEquals(ids(a, b, d, e, f), CardStudy.toggle(ids(a, b, c, d, e, f), c.id, all))
    }

    // AC-3
    @Test fun toggleRefusesACardWithTheSameTextIgnoringCaseAndSpaces() {
        val twin = card("own-twin", "  Take   A BREAK ")
        assertEquals(ids(a), CardStudy.toggle(ids(a), twin.id, all + twin))
        assertEquals(listOf("own-twin"), CardStudy.toggle(listOf("own-twin"), a.id, all + twin))
    }

    // AC-3
    @Test fun toggleAllowsTheTwinAfterTheFirstOneIsRemoved() {
        val twin = card("own-twin", "Take a break")
        val cards = all + twin
        val none = CardStudy.toggle(ids(a), a.id, cards)
        assertEquals(listOf("own-twin"), CardStudy.toggle(none, twin.id, cards))
    }

    // AC-3: chỉ cụm trùng mới chặn, nghĩa trùng thì không
    @Test fun toggleAllowsCardsThatOnlyShareTheMeaning() {
        val synonym = card("own-rest", "have a rest", a.meaning)
        assertEquals(listOf(a.id, "own-rest"), CardStudy.toggle(ids(a), synonym.id, all + synonym))
    }

    // AC-3
    @Test fun clashesListsEveryUnselectedTwinButNotTheSelectedCard() {
        val twin1 = card("own-t1", "TAKE A BREAK")
        val twin2 = card("own-t2", "take  a  break ")
        val cards = all + twin1 + twin2
        assertEquals(setOf("own-t1", "own-t2"), CardStudy.clashes(ids(a), cards))
        assertEquals(setOf(a.id, "own-t2"), CardStudy.clashes(listOf("own-t1", b.id), cards))
    }

    // AC-3
    @Test fun clashesIsEmptyWithoutSelectionOrTwins() {
        val twin = card("own-t1", "take a break")
        assertEquals(emptySet<String>(), CardStudy.clashes(emptyList(), all + twin))
        assertEquals(emptySet<String>(), CardStudy.clashes(ids(a, b), all))
        assertEquals(emptySet<String>(), CardStudy.clashes(ids(a), all + card("own-s", "take a breath")))
    }

    // AC-3: dấu câu hay dấu phụ khác nhau thì không phải trùng cụm
    @Test fun punctuationAndMarksMakeDifferentTexts() {
        val plain = card("own-p1", "cafe")
        val accented = card("own-p2", "café")
        val dotted = card("own-p3", "cafe!")
        val cards = listOf(plain, accented, dotted)
        assertEquals(emptySet<String>(), CardStudy.clashes(ids(plain), cards))
        assertEquals(ids(plain, accented, dotted), CardStudy.toggle(ids(plain, accented), dotted.id, cards))
    }

    // AC-3
    @Test fun canStartOnlyFromFourToSixCards() {
        assertFalse(CardStudy.canStart(emptyList()))
        assertFalse(CardStudy.canStart(ids(a, b, c)))
        assertTrue(CardStudy.canStart(ids(a, b, c, d)))
        assertTrue(CardStudy.canStart(ids(a, b, c, d, e, f)))
        assertFalse(CardStudy.canStart(ids(a, b, c, d, e, f, g)))
    }

    // AC-6
    @Test fun presentDropsDeletedCardsAndKeepsTheChosenOrder() {
        assertEquals(ids(d, a), CardStudy.present(ids(d, b, a), listOf(a, c, d)))
    }

    // AC-6
    @Test fun presentHandlesEmptyInput() {
        assertEquals(emptyList<String>(), CardStudy.present(emptyList(), all))
        assertEquals(emptyList<String>(), CardStudy.present(ids(a, b), emptyList()))
    }

    // AC-8, AC-10, AC-12
    @Test fun entriesFollowTheChosenOrderAndPointBackToTheirCards() {
        val words = CardStudy.entries(ids(c, a, d, b), all)
        assertEquals(listOf(0, 1, 2, 3), words.map { it.id })
        assertEquals(ids(c, a, d, b), words.map { it.cardId })
        assertEquals(listOf("give up", "take a break", "look after", "hot dog"), words.map { it.word })
        assertEquals(listOf("bỏ cuộc", "nghỉ một lát", "chăm sóc", "xúc xích"), words.map { it.meaning })
        // cả ba loại id thẻ đều ghi về đúng thẻ
        assertEquals(ids(c, a, d, b), words.map { Notebook.vocabId(it) })
    }

    // AC-17
    @Test fun deletingACardInTheMiddleDoesNotRenumberTheOtherWords() {
        val words = CardStudy.entries(ids(a, b, c, d), listOf(a, c, d))
        assertEquals(listOf(0, 2, 3), words.map { it.id })
        assertEquals(ids(a, c, d), words.map { it.cardId })
    }

    // AC-17
    @Test fun entriesAreEmptyWhenEveryCardIsGone() {
        assertTrue(CardStudy.entries(ids(a, b), emptyList()).isEmpty())
        assertTrue(CardStudy.entries(emptyList(), all).isEmpty())
    }

    private fun word(id: Int, cardId: String, text: String, meaning: String) = VocabEntry(id, text, meaning, cardId = cardId)
    private fun same(w: VocabEntry, others: List<VocabEntry>) = CardStudy.sameMeaning(listOf(w), others)[w.id].orEmpty()

    // AC-9
    @Test fun sameMeaningIgnoresLetterCaseAndExtraSpaces() {
        val asked = word(0, "own-1", "big", "to lớn")
        val other = word(1, "own-2", "large", "  To   LỚN ")
        assertEquals(listOf(other), same(asked, listOf(other)))
    }

    // AC-9
    @Test fun sameMeaningAcceptsFlashCardWords() {
        val asked = word(0, "own-1", "big", "to lớn")
        val flash = VocabEntry(77, "huge", "to lớn")
        val topic = VocabEntry(88, "great", "To lớn", chunkId = "w9")
        val found = same(asked, listOf(flash, topic))
        assertEquals(setOf(flash, topic), found.toSet())
        assertTrue(Vocab.isCorrect("Huge", asked, found))
        assertTrue(Vocab.isCorrect("great", asked, found))
    }

    // AC-9: khác dấu hoặc chỉ chứa nhau thì không phải cùng nghĩa
    @Test fun sameMeaningNeedsTheWholeMeaningWithItsMarks() {
        val asked = word(0, "own-1", "cow", "bò")
        val others = listOf(word(1, "own-2", "quit", "bỏ"), word(2, "own-3", "ox", "bò đực"))
        assertTrue(same(asked, others).isEmpty())
        assertTrue(same(asked, emptyList()).isEmpty())
    }

    // AC-9
    @Test fun aBlankMeaningHasNoSynonyms() {
        val others = listOf(word(1, "own-2", "large", ""), word(2, "own-3", "huge", "   "))
        assertTrue(same(word(0, "own-1", "big", ""), others).isEmpty())
        assertTrue(same(word(0, "own-1", "big", "  "), others).isEmpty())
    }

    // AC-9: chính thẻ đó (thẻ tự thêm) không phải từ cùng nghĩa
    @Test fun anOwnCardIsNotItsOwnSynonym() {
        val asked = word(0, c.id, c.text, c.meaning)
        assertTrue(same(asked, listOf(word(5, c.id, c.text, c.meaning))).isEmpty())
    }

    // AC-9: thẻ chunk-… và từ Flash card của cụm đó là một
    @Test fun aTopicCardIsNotASynonymOfItsOwnChunkWord() {
        val asked = word(0, "chunk-w1", "take a break", "nghỉ một lát")
        val itself = VocabEntry(VocabIds.ofChunk("w1"), "take a break", "nghỉ một lát", chunkId = "w1")
        assertTrue(same(asked, listOf(itself)).isEmpty())
    }

    // AC-9: thẻ vocab-<số> và từ Flash card có id đó là một
    @Test fun aSavedVocabCardIsNotASynonymOfItsOwnWord() {
        val asked = word(0, "vocab-1610612737", "hot dog", "xúc xích")
        val itself = VocabEntry(1610612737, "hot dog", "xúc xích")
        val another = VocabEntry(1610612738, "sausage", "xúc xích")
        assertEquals(listOf(another), same(asked, listOf(itself, another)))
    }

    // AC-9
    @Test fun sameMeaningIsKeyedByTheAskedWord() {
        val first = word(0, "own-1", "big", "to lớn")
        val second = word(2, "own-2", "fast", "nhanh")
        val large = VocabEntry(10, "large", "to lớn")
        val quick = VocabEntry(11, "quick", "nhanh")
        val found = CardStudy.sameMeaning(listOf(first, second), listOf(large, quick, first, second))
        assertEquals(listOf(large), found[0].orEmpty())
        assertEquals(listOf(quick), found[2].orEmpty())
    }

    private val source = Chunk(
        "w1", "work", "take a break", "nghỉ giải lao", "He took a break.",
        variants = listOf("took a break"), exampleVi = "Anh ấy đã nghỉ một lát.",
    )
    private val saved = card("chunk-w1", "take a break", "nghỉ một lát", "He took a break.", "work")

    // AC-19
    @Test fun anUneditedCardBorrowsSentenceMeaningAndVariantsFromItsSource() {
        val chunk = CardStudy.chunk(saved, source)
        assertEquals("chunk-w1", chunk.id)
        assertEquals("take a break", chunk.text)
        assertEquals("He took a break.", chunk.example)
        assertEquals("Anh ấy đã nghỉ một lát.", chunk.exampleVi)
        assertEquals(listOf("took a break"), chunk.variants)
        assertTrue(FullPractice.fits(chunk))
    }

    // AC-19: nghĩa và chủ đề luôn theo thẻ, sửa nghĩa không làm mất câu gốc
    @Test fun meaningAndTopicAlwaysComeFromTheCard() {
        val chunk = CardStudy.chunk(saved.copy(meaning = "giải lao chút", topicId = "home"), source)
        assertEquals("giải lao chút", chunk.meaning)
        assertEquals("home", chunk.topicId)
        assertEquals("Anh ấy đã nghỉ một lát.", chunk.exampleVi)
        assertEquals(listOf("took a break"), chunk.variants)
    }

    private fun assertCardContentOnly(card: Flashcard, source: Chunk?) {
        val chunk = CardStudy.chunk(card, source)
        assertEquals(card.id, chunk.id)
        assertEquals(card.text, chunk.text)
        assertEquals(card.meaning, chunk.meaning)
        assertEquals(card.example, chunk.example)
        assertEquals("", chunk.exampleVi)
        assertEquals(emptyList<String>(), chunk.variants)
    }

    // AC-19
    @Test fun anEditedTextUsesOnlyTheCard() {
        assertCardContentOnly(saved.copy(text = "take a rest"), source)
        assertCardContentOnly(saved.copy(text = "Take a break"), source) // so đúng từng ký tự
    }

    // AC-19
    @Test fun anEditedSentenceUsesOnlyTheCard() {
        assertCardContentOnly(saved.copy(example = "I took a break."), source)
        assertCardContentOnly(saved.copy(example = "He took a break. "), source)
        // không còn biến thể của gốc nên "took" không che được
        assertFalse(FullPractice.fits(CardStudy.chunk(saved.copy(example = "I took a break."), source)))
    }

    // AC-19
    @Test fun aCardWithoutASourceUsesOnlyItsOwnContent() {
        assertCardContentOnly(c, null)
    }

    // AC-20
    @Test fun aCardWithoutASentenceIsNotUsable() {
        assertFalse(FullPractice.fits(CardStudy.chunk(c.copy(example = ""), null)))
    }

    // AC-18, AC-24
    @Test fun theQuestionCarriesTheTitleAndTheChosenCardsInOrder() {
        val q = CardStudy.question(ids(c, a, d, b))
        assertEquals(CardStudy.QUESTION_ID, q.id)
        assertEquals("Học thẻ trong Sổ tay", q.text)
        assertEquals(ids(c, a, d, b), q.chunkIds)
    }

    // AC-18
    @Test fun theQuestionIdIsNotAnOwnLesson() {
        assertNull(FullPractice.lessonId(CardStudy.QUESTION_ID))
    }

    private fun chunkOf(card: Flashcard) = Chunk(card.id, card.topicId, card.text, card.meaning, card.example)
    private val chunks = all.map(::chunkOf)

    // AC-18
    @Test fun playableWithFourToSixUsableCards() {
        assertTrue(CardStudy.playable(ids(a, b, c, d), chunks))
        assertTrue(CardStudy.playable(ids(a, b, c, d, e, f), chunks))
    }

    // AC-3, AC-18
    @Test fun notPlayableOutsideFourToSixCards() {
        assertFalse(CardStudy.playable(emptyList(), chunks))
        assertFalse(CardStudy.playable(ids(a, b, c), chunks))
        assertFalse(CardStudy.playable(ids(a, b, c, d, e, f, g), chunks))
    }

    // AC-25
    @Test fun notPlayableWhenASelectedCardIsGone() {
        assertFalse(CardStudy.playable(ids(a, b, c, d), chunks.filterNot { it.id == c.id }))
    }

    // AC-18, AC-20, AC-25
    @Test fun notPlayableWhenASelectedCardHasNoUsableSentence() {
        fun withSentence(s: String) = chunks.map { if (it.id == d.id) it.copy(example = s) else it }
        assertFalse(CardStudy.playable(ids(a, b, c, d), withSentence("")))
        assertFalse(CardStudy.playable(ids(a, b, c, d), withSentence("I like my cat.")))
        assertFalse(CardStudy.playable(ids(a, b, c, d), withSentence("Look after!")))
    }

    // AC-18: thẻ ngoài lựa chọn không ảnh hưởng, thiếu nghĩa câu vẫn chơi được
    @Test fun unselectedCardsDoNotBlockTheRun() {
        val broken = chunks.map { if (it.id == g.id) it.copy(example = "") else it }
        assertTrue(CardStudy.playable(ids(a, b, c, d), broken))
    }

    // AC-19
    @Test fun playableThanksToTheSourceVariants() {
        val cards = listOf(CardStudy.chunk(saved, source)) + listOf(b, c, d).map(::chunkOf)
        assertTrue(CardStudy.playable(ids(saved, b, c, d), cards))
    }

    private val run = ids(a, b, c, d)
    private val before = listOf(a, b, c, d).map(::chunkOf)
    private fun cardsWith(changed: Flashcard) = all.map { if (it.id == changed.id) changed else it }

    // AC-25
    @Test fun keepsTheRunWhenNothingChanged() {
        assertTrue(CardStudy.keeps(run, before, all))
    }

    // AC-25
    @Test fun keepsTheRunWhenOnlyScheduleOrTopicChanged() {
        val later = a.copy(schedule = SpacedRepetition.Schedule(2, today.plusDays(7)))
        assertTrue(CardStudy.keeps(run, before, cardsWith(later)))
        assertTrue(CardStudy.keeps(run, before, cardsWith(a.copy(topicId = "home"))))
    }

    // AC-25: nghĩa câu và biến thể lấy từ gốc không được xét
    @Test fun keepsTheRunThatBorrowedFromASource() {
        val borrowed = listOf(source.copy(id = "chunk-w1", meaning = saved.meaning)) + listOf(b, c, d).map(::chunkOf)
        assertTrue(CardStudy.keeps(ids(saved, b, c, d), borrowed, listOf(saved, b, c, d)))
    }

    // AC-25
    @Test fun keepsTheRunWhenAnUnselectedCardChangesOrDisappears() {
        assertTrue(CardStudy.keeps(run, before, cardsWith(g.copy(text = "turn up"))))
        assertTrue(CardStudy.keeps(run, before, listOf(a, b, c, d)))
    }

    // AC-25
    @Test fun dropsTheRunWhenASelectedCardIsDeleted() {
        assertFalse(CardStudy.keeps(run, before, all.filterNot { it.id == b.id }))
        assertFalse(CardStudy.keeps(run, before, emptyList()))
    }

    // AC-25
    @Test fun dropsTheRunWhenASelectedCardChangesItsText() {
        assertFalse(CardStudy.keeps(run, before, cardsWith(b.copy(text = "hot dogs"))))
    }

    // AC-25: so đúng từng ký tự
    @Test fun dropsTheRunWhenASelectedCardChangesOnlyLetterCase() {
        assertFalse(CardStudy.keeps(run, before, cardsWith(b.copy(text = "Hot dog"))))
    }

    // AC-25
    @Test fun dropsTheRunWhenASelectedCardChangesItsMeaning() {
        assertFalse(CardStudy.keeps(run, before, cardsWith(b.copy(meaning = "lạp xưởng"))))
    }

    // AC-25
    @Test fun dropsTheRunWhenASelectedCardChangesItsSentence() {
        assertFalse(CardStudy.keeps(run, before, cardsWith(b.copy(example = "She eats a hot dog."))))
        assertFalse(CardStudy.keeps(run, before, cardsWith(b.copy(example = ""))))
    }
}
