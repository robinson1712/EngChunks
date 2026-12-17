package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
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
}
