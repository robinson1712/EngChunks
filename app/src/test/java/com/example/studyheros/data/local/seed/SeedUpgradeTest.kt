package com.example.studyheros.data.local.seed

import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SeedUpgradeTest {
    private val oldW1 = listOf("w1", "w2", "w5", "w7", "w9", "w12", "w13", "w15", "w16", "w20")
    private fun newList(id: String) = SeedData.questions.first { it.id == id }.chunkIds
    private fun unchanged(questionId: String, ids: List<String>) = assertEquals(ids, SeedUpgrade.chunkIds(questionId, ids))

    // AC-14
    @Test fun theOldSampleListOfW1IsKnown() {
        assertEquals(oldW1, SeedUpgrade.oldChunkIds("w-1"))
    }

    // AC-14
    @Test fun anUntouchedSampleLessonGetsTheNewList() {
        assertNotEquals(oldW1, newList("w-1"))
        assertEquals(newList("w-1"), SeedUpgrade.chunkIds("w-1", oldW1))
    }

    // AC-14: cả 100 bài mẫu
    @Test fun everySampleLessonUpgradesFromItsOldList() {
        val bad = SeedData.questions.filter { q ->
            val old = SeedUpgrade.oldChunkIds(q.id)
            old == null || SeedUpgrade.chunkIds(q.id, old) != q.chunkIds
        }.map { it.id }
        assertEquals(emptyList<String>(), bad)
    }

    // AC-2, AC-14: mẫu cũ có 10 cụm khác nhau, lấy trong 20 cụm cũ của chủ đề
    @Test fun everyOldListIsTenOfTheOldChunksOfItsTopic() {
        val bad = SeedData.questions.filterNot { q ->
            val prefix = q.id.substringBefore('-')
            val old = SeedUpgrade.oldChunkIds(q.id).orEmpty()
            old.size == 10 && old.toSet().size == 10 && (1..20).map { "$prefix$it" }.containsAll(old)
        }.map { "${it.id}: ${SeedUpgrade.oldChunkIds(it.id)}" }
        assertEquals(emptyList<String>(), bad)
    }

    // AC-14: chạy lần nữa không đổi gì
    @Test fun upgradingTwiceChangesNothingMore() {
        val once = SeedUpgrade.chunkIds("w-1", oldW1)
        assertEquals(once, SeedUpgrade.chunkIds("w-1", once))
    }

    // AC-14, AC-15: "đúng thứ tự"
    @Test fun theOldChunksInAnotherOrderAreKept() {
        unchanged("w-1", oldW1.reversed())
        unchanged("w-1", listOf("w2", "w1") + oldW1.drop(2))
    }

    // AC-15
    @Test fun aListMissingOneOldChunkIsKept() {
        unchanged("w-1", oldW1.dropLast(1))
        unchanged("w-1", oldW1.drop(1))
    }

    // AC-15
    @Test fun aListWithOneMoreOrOneDifferentChunkIsKept() {
        unchanged("w-1", oldW1 + "w3")
        unchanged("w-1", oldW1.dropLast(1) + "w3")
    }

    // AC-15
    @Test fun anEmptyListIsKept() {
        unchanged("w-1", emptyList())
    }

    // AC-15: danh sách mẫu cũ của bài khác không phải mẫu cũ của bài này
    @Test fun theOldListOfAnotherLessonIsKept() {
        assertNotEquals(SeedUpgrade.oldChunkIds("h-1"), oldW1)
        unchanged("h-1", oldW1)
    }

    // AC-15
    @Test fun aLessonThatIsNotASampleHasNoOldListAndIsKept() {
        for (id in listOf("n-1", "w-0", "w-11", "")) {
            assertNull(id, SeedUpgrade.oldChunkIds(id))
            unchanged(id, oldW1)
        }
    }
}
