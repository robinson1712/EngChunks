package com.example.studyheros.domain

import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabTest {
    private fun e(id: Int, w: String, m: String = "nghĩa $id") = VocabEntry(id, w, m)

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

    @Test fun roundsNeverRepeatMeaning() {
        val r = Vocab.rounds(listOf(e(1, "w1", "a"), e(2, "w2", "a"), e(3, "w3", "b"), e(4, "w4", "c"), e(5, "w5", "d"), e(6, "w6", "e")), 3)
        assertEquals(6, r.sumOf { it.size })
        assertTrue(r.all { it.size <= 3 && it.map { w -> w.meaning }.toSet().size == it.size })
    }

    // AC-1, AC-20
    @Test fun flashcardsAreTheThousandDistinctChunksOfTenTopics() {
        val s = SeedData.snapshot()
        assertEquals(10, s.topics.size)
        s.topics.forEach { assertEquals(it.id, 100, s.topicChunks(it.id).size) }
        assertEquals(1000, s.flashcardChunks().size)
    }

    @Test fun chunkIdsAreUniqueStableAndApartFromOldWordList() {
        val ids = SeedData.chunks.map { VocabIds.ofChunk(it.id) }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it > 7_101 })
        assertEquals(1350172148, VocabIds.ofChunk("w1")) // tiến độ đã lưu theo số này, không được đổi
        repeat(100) { assertTrue(VocabIds.newOwn() > ids.max()) }
    }

    // việc 84, AC-17
    @Test fun onlyAnOwnWordHasAReviewIdInItsChunkId() {
        val own = VocabIds.newOwn()
        assertEquals(own, VocabIds.ownOf(VocabEntry(own, "hot dog", "xúc xích").toChunk().id))
        assertTrue(SeedData.chunks.all { VocabIds.ownOf(it.id) == null })
        assertEquals(null, VocabIds.ownOf(""))
    }
}

class MyLessonFormTest {
    private fun row(id: Int, w: String, m: String) = MyLessonForm.Row(id, w, m)

    @Test fun blankRowsAreIgnored() {
        val rows = listOf(row(1, " take   off ", " cất cánh "), row(2, " ", ""))
        assertTrue(MyLessonForm.validate("Bài 1", rows).ok)
        assertEquals(listOf(VocabEntry(1, "take off", "cất cánh")), MyLessonForm.words(rows))
    }

    @Test fun reportsMissingPartsAndDuplicates() {
        val e = MyLessonForm.validate(" ", listOf(row(1, "a", ""), row(2, "", "b"), row(3, "A", "c"), row(4, "d", "d"), row(5, "?", "x")))
        assertEquals("Nhập tên bài học", e.title)
        assertEquals("Nhập nghĩa", e.rows[1]?.meaning)
        assertEquals("Nhập từ tiếng Anh", e.rows[2]?.word)
        assertEquals("Từ này đã có trong bài", e.rows[3]?.word)
        assertEquals("Cần có chữ cái hoặc chữ số", e.rows[5]?.word)
        assertFalse(4 in e.rows)
    }

    @Test fun needsAtLeastOneWordAndAtMostFifty() {
        assertEquals("Thêm ít nhất 1 từ", MyLessonForm.validate("Bài", listOf(row(1, "", ""))).words)
        assertFalse(MyLessonForm.validate("Bài", (1..51).map { row(it, "w$it", "m") }).ok)
        assertTrue(MyLessonForm.validate("Bài", (1..50).map { row(it, "w$it", "m") }).ok)
    }
}
