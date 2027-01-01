package com.example.studyheros.domain

import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** việc 99, AC-10: admin mở bài mẫu rồi lưu mà không đổi gì. */
class SeedLessonFormTest {
    private val chunksById = SeedData.chunks.associateBy { it.id }
    private val topicIds = SeedData.topics.map { it.id }.toSet()

    private fun chunksOf(id: String, chunkIds: List<String>) =
        chunkIds.map { requireNotNull(chunksById[it]) { "bài $id: không có cụm $it" } }

    // việc 99, AC-10
    @Test fun thereAreOneHundredSeedLessonsWithTenChunksEach() {
        assertEquals(100, SeedData.questions.size)
        assertEquals(1000, SeedData.chunks.size)
        SeedData.questions.forEach { assertEquals("bài ${it.id}", 10, it.chunkIds.size) }
    }

    // việc 99, AC-10
    @Test fun everySeedLessonPassesTheFormUnchanged() {
        val failures = mutableListOf<String>()
        for (q in SeedData.questions) {
            val draft = LessonForm.fromModel(q, chunksOf(q.id, q.chunkIds))
            val e = LessonForm.validate(draft, topicExists = q.topicId in topicIds)
            if (e.ok) continue
            // LessonErrors in ra đủ ô sai; thêm lỗi từng cụm kèm id và nội dung
            val bad = draft.chunks.mapIndexedNotNull { i, c ->
                val ce = LessonForm.chunk(c)
                if (ce.ok) null else "cụm #$i ${c.id} '${c.text}' / ví dụ '${c.example}': $ce"
            }
            failures += "bài ${q.id} (${e.count} lỗi): $e $bad"
        }
        assertTrue(failures.joinToString("\n", prefix = "${failures.size} bài bị form báo lỗi:\n"), failures.isEmpty())
    }

    // việc 99, AC-10: giới hạn của rules, kiểm trên dữ liệu sẽ được lưu
    @Test fun everySavedSeedLessonStaysWithinRuleLimits() {
        val failures = mutableListOf<String>()
        for (q in SeedData.questions) {
            val draft = LessonForm.fromModel(q, chunksOf(q.id, q.chunkIds))
            val (saved, chunks) = LessonForm.toModels(draft, now = 1)
            fun check(ok: Boolean, field: String) {
                if (!ok) failures += "bài ${q.id}: ô $field ngoài giới hạn"
            }
            check(saved.text.length in 5..200, "text='${saved.text}'")
            check(saved.chunkIds.size in 5..10, "chunkIds (${saved.chunkIds.size})")
            check(saved.hint.length <= LessonForm.MAX_HINT, "hint")
            check(saved.sampleAnswer.length <= LessonForm.MAX_SAMPLE, "sampleAnswer")
            check(chunks.size == saved.chunkIds.size, "số cụm (${chunks.size})")
            for (c in chunks) {
                check(c.text.length in 1..80, "${c.id}.text='${c.text}'")
                check(c.meaning.length in 1..120, "${c.id}.meaning='${c.meaning}'")
                check(c.example.length in 1..200, "${c.id}.example='${c.example}'")
                check(c.exampleVi.length <= 200, "${c.id}.exampleVi='${c.exampleVi}'")
            }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    // việc 99, AC-10: lưu mà không đổi gì thì nội dung giữ nguyên
    @Test fun savingAnUntouchedSeedLessonKeepsItsContent() {
        for (q in SeedData.questions) {
            val original = chunksOf(q.id, q.chunkIds)
            val (saved, chunks) = LessonForm.toModels(LessonForm.fromModel(q, original), now = 1)
            assertEquals("bài ${q.id}: text", q.text, saved.text)
            assertEquals("bài ${q.id}: topicId", q.topicId, saved.topicId)
            assertEquals("bài ${q.id}: status", q.status, saved.status)
            assertEquals("bài ${q.id}: chunkIds", q.chunkIds, saved.chunkIds)
            original.zip(chunks).forEach { (a, b) ->
                assertEquals("bài ${q.id}: ${a.id}.text", a.text, b.text)
                assertEquals("bài ${q.id}: ${a.id}.meaning", a.meaning, b.meaning)
                assertEquals("bài ${q.id}: ${a.id}.example", a.example, b.example)
                assertEquals("bài ${q.id}: ${a.id}.exampleVi", a.exampleVi, b.exampleVi)
                assertEquals("bài ${q.id}: ${a.id}.variants", a.variants, b.variants)
            }
        }
    }

    // việc 99, AC-10: chủ đề cũng được đẩy lên nên phải qua rules
    @Test fun everySeedTopicStaysWithinRuleLimits() {
        for (t in SeedData.topics) {
            assertTrue("chủ đề ${t.id}: name='${t.name}'", t.name.length in 1..60)
            assertTrue("chủ đề ${t.id}: emoji='${t.emoji}'", t.emoji.length <= 16)
        }
    }
}
