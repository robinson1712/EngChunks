package com.example.studyheros.domain

import com.example.studyheros.data.Chunk
import org.junit.Assert.assertEquals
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
}
