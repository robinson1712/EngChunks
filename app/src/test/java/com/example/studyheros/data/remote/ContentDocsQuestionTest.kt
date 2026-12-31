package com.example.studyheros.data.remote

import com.example.studyheros.data.local.SeedData
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import org.junit.Assert.assertEquals
import org.junit.Test

class ContentDocsQuestionTest {
    private val oldW1 = listOf("w1", "w2", "w5", "w7", "w9", "w12", "w13", "w15", "w16", "w20")
    private val newW1 = SeedData.questions.first { it.id == "w-1" }.chunkIds

    private fun question(id: String, chunkIds: List<String>) = Question(
        id, "work", "Edited title.", chunkIds, LessonStatus.HIDDEN, order = 7, hint = "gợi ý", sampleAnswer = "mẫu", updatedAt = 1234,
    )

    /** Tài liệu như Firestore trả về: số nguyên là Long. */
    private fun doc(q: Question): Map<String, Any?> = mapOf(
        "topicId" to q.topicId, "text" to q.text, "chunkIds" to q.chunkIds, "status" to q.status.name,
        "order" to q.order.toLong(), "hint" to q.hint, "sampleAnswer" to q.sampleAnswer, "updatedAt" to q.updatedAt.toLong(),
    )

    private fun read(id: String, chunkIds: List<String>) = ContentDocs.question(id, doc(question(id, chunkIds)))

    // AC-16, AC-14: chỉ đổi danh sách cụm, giữ tên, trạng thái, updatedAt và các trường khác
    @Test fun theOldSampleListIsReadAsTheNewList() {
        assertEquals(question("w-1", newW1), read("w-1", oldW1))
    }

    // AC-16
    @Test fun theNewListIsReadAsIs() {
        assertEquals(question("w-1", newW1), read("w-1", newW1))
    }

    // AC-16
    @Test fun aListDifferentFromTheOldSampleIsReadAsIs() {
        val lists = listOf(oldW1.reversed(), oldW1.dropLast(1), oldW1 + "w3", oldW1.dropLast(1) + "w3", listOf("w1", "w2", "w3", "w4", "w6"))
        for (ids in lists) assertEquals(question("w-1", ids), read("w-1", ids))
    }

    // AC-16
    @Test fun aLessonThatIsNotASampleIsReadAsIs() {
        assertEquals(question("n-1", oldW1), read("n-1", oldW1))
    }
}
