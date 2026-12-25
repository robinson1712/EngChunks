package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NotebookTest {
    private val d = LocalDate.of(2026, 12, 17)
    private val a = Notebook.fromChunk(Chunk("1", "work", "take a break", "nghỉ giải lao", "x"), d)
    private val b = Notebook.fromChunk(Chunk("2", "home", "come from", "đến từ", "y"), d).let { it.copy(schedule = it.schedule.copy(mastered = true)) }
    private val all = listOf(a, b)

    @Test fun searchMatchesTextOrMeaning() {
        assertEquals(listOf(a), Notebook.filter(all, " BREAK ", null, null))
        assertEquals(listOf(b), Notebook.filter(all, "đến", null, null))
    }

    @Test fun filtersByTopicAndStatus() {
        assertEquals(listOf(b), Notebook.filter(all, "", "home", null))
        assertEquals(listOf(b), Notebook.filter(all, "", null, CardStatus.MASTERED))
        assertEquals(emptyList<Flashcard>(), Notebook.filter(all, "", "work", CardStatus.MASTERED))
    }

    @Test fun dueOnlyWhenDateReachedAndNotMastered() {
        assertEquals(emptyList<Flashcard>(), Notebook.due(all, d))
        assertEquals(listOf(a), Notebook.due(all, d.plusDays(1)))
    }

    @Test fun fromVocabUsesStableIdAndVocabTopic() {
        val c = Notebook.fromVocab(VocabEntry(7, "abandon", "v", "/əˈbændən/", "từ bỏ"), d)
        assertEquals("vocab-7", c.id)
        assertEquals("abandon", c.text)
        assertEquals("từ bỏ", c.meaning)
        assertEquals(listOf(c), Notebook.filter(all + c, "", Notebook.VOCAB_TOPIC, null))
        assertEquals(emptyList<Flashcard>(), Notebook.due(listOf(c), d))
        assertEquals(listOf(c), Notebook.due(listOf(c), d.plusDays(1)))
    }

    @Test fun dueFilterKeepsOnlyCardsToReviewThatDay() {
        assertEquals(emptyList<Flashcard>(), Notebook.filter(all, "", null, null, d))
        assertEquals(listOf(a), Notebook.filter(all, "", null, null, d.plusDays(1)))
        assertEquals(emptyList<Flashcard>(), Notebook.filter(all, "", "home", null, d.plusDays(1)))
    }

    @Test fun searchAlsoLooksInExample() {
        val c = a.copy(id = "own-1", text = "chill out", meaning = "thư giãn", example = "I chill out with a good BOOK.")
        assertEquals(listOf(c), Notebook.filter(all + c, "book", null, null))
    }

    @Test fun formRequiresTextAndMeaning() {
        val e = Notebook.validate(" ", "", "", "", all)
        assertEquals("Nhập cụm từ", e.text)
        assertEquals("Nhập nghĩa", e.meaning)
        assertFalse(e.ok)
        assertTrue(Notebook.validate("chill out", "thư giãn", "", "", all).ok)
    }

    @Test fun formRejectsDuplicateButNotItself() {
        assertEquals("Cụm này đã có trong sổ tay", Notebook.validate("  Take  A break ", "nghỉ", "", "", all).text)
        assertTrue(Notebook.validate("take a break", "nghỉ", "", a.id, all).ok)
    }

    @Test fun formChecksExampleAndLengths() {
        assertEquals("Câu ví dụ nên chứa cụm “chill out”", Notebook.validate("chill out", "thư giãn", "I relax at home.", "", all).example)
        assertNull(Notebook.validate("chill out", "thư giãn", "I CHILL  OUT on Sundays.", "", all).example)
        assertNotNull(Notebook.validate("x".repeat(Notebook.MAX_TEXT + 1), "m", "", "", all).text)
        assertNotNull(Notebook.validate("a", "m".repeat(Notebook.MAX_MEANING + 1), "", "", all).meaning)
    }
}
