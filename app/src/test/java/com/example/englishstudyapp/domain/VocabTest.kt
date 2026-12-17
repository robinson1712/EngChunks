package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.Random

class VocabTest {
    private val today = LocalDate.of(2026, 12, 17)
    private fun e(id: Int, w: String, m: String = "nghĩa $id") = VocabEntry(id, w, "n", "", m)

    @Test fun parseSkipsBrokenLines() {
        val r = Vocab.parse(sequenceOf("a\tn\t/a/\tmột", "hỏng", "\tn\t\tthiếu từ", "b\t\t\thai"))
        assertEquals(listOf("a", "b"), r.map { it.word })
        assertEquals(listOf(0, 3), r.map { it.id })
    }

    @Test fun realAssetHasAboutTenThousandCompleteWords() {
        val all = Vocab.parse(File("src/main/assets/vocab.tsv").readLines().asSequence())
        assertTrue(all.size > 9000)
        assertTrue(all.all { it.word.isNotBlank() && it.meaning.isNotBlank() })
    }

    @Test fun typedAnswerIgnoresCaseAccentPunctuationAndHyphen() {
        assertTrue(Vocab.isCorrect("  absent minded ", e(1, "Absent-minded")))
        assertTrue(Vocab.isCorrect("am", e(1, "A.m")))
        assertTrue(Vocab.isCorrect("cafe", e(1, "Café")))
        assertFalse(Vocab.isCorrect("", e(1, "x")))
        assertFalse(Vocab.isCorrect("abandon", e(1, "Abandonment")))
    }

    @Test fun synonymsWithSameMeaningAreAccepted() {
        assertTrue(Vocab.isCorrect("action movie", e(1, "Action film"), listOf(e(2, "Action movie"))))
    }

    @Test fun pickPrefersDueThenNewAndSkipsMastered() {
        val all = (1..6).map { e(it, "w$it") }
        val progress = mapOf(
            1 to SpacedRepetition.Schedule(1, today.minusDays(1)),
            2 to SpacedRepetition.Schedule(1, today.plusDays(3)),
            3 to SpacedRepetition.Schedule(3, today, mastered = true),
        )
        val picked = Vocab.pick(all, progress, today, 3, Random(1))
        assertEquals(1, picked.first().id)
        assertEquals(setOf(1, 4, 5, 6).intersect(picked.map { it.id }.toSet()), picked.map { it.id }.toSet())
    }

    @Test fun distinctMeaningsDropsDuplicates() {
        val all = listOf(e(1, "a", "x"), e(2, "b", "x"), e(3, "c", "y"))
        assertEquals(2, Vocab.pick(all, emptyMap(), today, 5, Random(1), distinctMeanings = true).size)
    }
}

class VocabLessonsTest {
    private val all = Vocab.parse(File("src/main/assets/vocab.tsv").readLines().asSequence())
    private val lessons = Vocab.lessons(all)

    @Test fun aboutFiveHundredLessonsOfTwentyWords() {
        assertEquals(492, lessons.size)
        assertTrue(lessons.all { it.size in 20..21 })
        assertEquals(all.size, lessons.sumOf { it.size })
    }

    @Test fun everyWordAppearsExactlyOnce() {
        assertEquals(all.map { it.id }.toSet(), lessons.flatten().map { it.id }.toSet())
    }

    @Test fun firstLettersAreSpreadEvenly() {
        for (letter in all.map { Vocab.firstLetter(it.word) }.toSet()) {
            val counts = lessons.map { l -> l.count { Vocab.firstLetter(it.word) == letter } }
            assertTrue("$letter: ${counts.min()}..${counts.max()}", counts.max() - counts.min() <= 1)
        }
    }

    @Test fun stableBetweenRuns() {
        assertEquals(lessons.map { l -> l.map { it.id } }, Vocab.lessons(all).map { l -> l.map { it.id } })
    }

    @Test fun roundsNeverRepeatMeaning() {
        val e = { id: Int, m: String -> VocabEntry(id, "w$id", "", "", m) }
        val r = Vocab.rounds(listOf(e(1, "a"), e(2, "a"), e(3, "b"), e(4, "c"), e(5, "d"), e(6, "e")), 3)
        assertEquals(6, r.sumOf { it.size })
        assertTrue(r.all { it.size <= 3 && it.map { w -> w.meaning }.toSet().size == it.size })
    }

    @Test fun firstLetterHandlesAccentsAndSymbols() {
        assertEquals('C', Vocab.firstLetter("Café"))
        assertEquals('#', Vocab.firstLetter("123"))
    }
}
