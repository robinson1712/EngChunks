package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream

class TypingProgressTest {
    private fun w(id: Int, word: String, meaning: String) = VocabEntry(id, word, meaning)

    // AC-26
    @Test fun startsAtFirstWordWithNothingTyped() {
        val p = TypingProgress()
        assertEquals(0, p.index)
        assertEquals("", p.input)
        assertEquals(TypingResult.WAITING, p.result)
        assertEquals(0, p.remembered)
        assertFalse(p.hintUsed)
    }

    // AC-27
    @Test fun nextDoesNothingForAnUnansweredWord() {
        val p = TypingProgress(index = 1, input = "app", remembered = 1)
        assertEquals(p, p.next())
    }

    // AC-16
    @Test fun nextAfterRightAnswerCountsItAndClearsTheBox() {
        val n = TypingProgress(index = 1, input = "apple", result = TypingResult.RIGHT, remembered = 1).next()
        assertEquals(2, n.index)
        assertEquals("", n.input)
        assertEquals(TypingResult.WAITING, n.result)
        assertEquals(2, n.remembered)
        assertFalse(n.hintUsed)
    }

    // AC-16
    @Test fun nextAfterWrongOrRevealedDoesNotCountIt() {
        for (r in listOf(TypingResult.WRONG, TypingResult.REVEALED)) {
            val n = TypingProgress(input = "x", result = r, remembered = 1).next()
            assertEquals(1, n.index)
            assertEquals("", n.input)
            assertEquals(TypingResult.WAITING, n.result)
            assertEquals(1, n.remembered)
        }
    }

    // AC-27
    @Test fun secondNextDoesNotSkipAWord() {
        val once = TypingProgress(result = TypingResult.RIGHT).next()
        assertEquals(once, once.next())
    }

    // AC-16 (khoá gợi ý là id cụm của từ đang làm)
    @Test fun anyHintForTheCurrentWordCountsAsHintUsed() {
        val key = w(1, "apple", "quả táo").toChunk().id
        assertTrue(TypingProgress(hints = mapOf(key to 1)).hintUsed)
        assertFalse(TypingProgress(hints = emptyMap()).hintUsed)
    }

    // AC-16, AC-17
    @Test fun nextAfterRightAnswerWithAHintDoesNotCountItAndClearsHints() {
        val key = w(1, "apple", "quả táo").toChunk().id
        val n = TypingProgress(input = "apple", result = TypingResult.RIGHT, hints = mapOf(key to 1), remembered = 1).next()
        assertEquals(1, n.index)
        assertEquals("", n.input)
        assertEquals(TypingResult.WAITING, n.result)
        assertEquals(1, n.remembered)
        assertTrue(n.hints.isEmpty())
        assertFalse(n.hintUsed)
    }

    // AC-26
    @Test fun keepFinishesTheSessionWhenTheRemovedCurrentWordWasLast() {
        val key = w(3, "cherry", "anh đào").toChunk().id
        val n = TypingProgress(index = 2, input = "che", hints = mapOf(key to 1), remembered = 2)
            .keep(listOf(1, 2, 3), setOf(1, 2))
        assertEquals(2, n.index)
        assertEquals("", n.input)
        assertEquals(TypingResult.WAITING, n.result)
        assertEquals(2, n.remembered)
    }

    // AC-26
    @Test fun keepCountsOnlyTheSurvivingWordsBeforeTheCurrentOne() {
        val n = TypingProgress(index = 3, input = "x", remembered = 2).keep(listOf(1, 2, 3, 4, 5), setOf(2, 4, 5))
        assertEquals(1, n.index)
        assertEquals("x", n.input)
        assertEquals(2, n.remembered)
    }

    // AC-26
    @Test fun keepLeavesProgressAloneWhenNoWordWasRemoved() {
        val p = TypingProgress(index = 1, input = "ban", remembered = 1)
        assertEquals(p, p.keep(listOf(1, 2, 3), setOf(1, 2, 3)))
    }

    // AC-26
    @Test fun keepFollowsTheCurrentWordWhenAnEarlierOneIsRemoved() {
        val n = TypingProgress(index = 2, input = "che", remembered = 1).keep(listOf(1, 2, 3, 4), setOf(1, 3, 4))
        assertEquals(1, n.index)
        assertEquals("che", n.input)
        assertEquals(1, n.remembered)
    }

    // AC-26
    @Test fun keepIsUnchangedWhenOnlyALaterWordIsRemoved() {
        val p = TypingProgress(index = 1, input = "ban", result = TypingResult.WRONG)
        assertEquals(p, p.keep(listOf(1, 2, 3), setOf(1, 2)))
    }

    // AC-26
    @Test fun keepStartsTheNextWordEmptyWhenTheCurrentOneIsRemoved() {
        val n = TypingProgress(index = 2, input = "che", result = TypingResult.WRONG, remembered = 1)
            .keep(listOf(1, 2, 3, 4), setOf(1, 2, 4))
        assertEquals(2, n.index)
        assertEquals("", n.input)
        assertEquals(TypingResult.WAITING, n.result)
        assertEquals(1, n.remembered)
    }

    // AC-26
    @Test fun progressSurvivesSerialization() {
        val p = TypingProgress(3, "app", TypingResult.REVEALED, mapOf("a" to 2), 2)
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(p) }
        val back = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use { it.readObject() }
        assertEquals(p, back)
    }

    // AC-16 (AC-14 việc 85: từ khác cùng nghĩa cũng đúng)
    @Test fun sameMeaningIgnoresCaseAndExtraSpacesAndExcludesItself() {
        val a = w(1, "big", "to lớn")
        val all = listOf(a, w(2, "large", "  TO   Lớn "), w(3, "small", "nhỏ"))
        val map = Vocab.sameMeaning(listOf(a), all)
        assertEquals(listOf(2), map[1].orEmpty().map { it.id })
    }

    // AC-16
    @Test fun sameMeaningIsEmptyWithoutATwin() {
        val a = w(1, "big", "to lớn")
        assertTrue(Vocab.sameMeaning(listOf(a), listOf(a, w(3, "small", "nhỏ")))[1].orEmpty().isEmpty())
        assertTrue(Vocab.sameMeaning(emptyList(), listOf(a)).isEmpty())
    }

    // AC-15
    @Test fun variantsSurviveConversionBetweenChunkAndEntry() {
        val c = Chunk("7", "t", "leave a review", "viết đánh giá", "She left a review.", variants = listOf("left a review"))
        assertEquals(listOf("left a review"), VocabEntry.of(c).variants)
        val v = VocabEntry(7, "leave a review", "viết đánh giá", variants = listOf("left a review"))
        assertEquals(listOf("left a review"), v.toChunk().variants)
    }

    // AC-15
    @Test fun readyAcceptsASentenceThatUsesAVariant() {
        val v = VocabEntry(1, "leave a review", "viết đánh giá", "She left a review on the website.", variants = listOf("left a review"))
        assertEquals(listOf(1), FullPractice.ready(listOf(v)).map { it.id })
    }

    // AC-15
    @Test fun readyNeedsTheVariantWhenTheWordItselfIsNotInTheSentence() {
        val without = VocabEntry(1, "color", "màu", "I really love this colour.")
        val with = without.copy(id = 2, variants = listOf("colour"))
        assertEquals(listOf(2), FullPractice.ready(listOf(without, with)).map { it.id })
    }
}
