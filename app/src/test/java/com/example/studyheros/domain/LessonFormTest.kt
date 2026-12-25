package com.example.studyheros.domain

import com.example.studyheros.domain.model.LessonStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonFormTest {
    private fun c(i: Int, text: String = "chunk $i", example: String = "I use chunk $i every day.") =
        ChunkDraft("c$i", text, "nghĩa $i", example)
    private val good = QuestionDraft("q1", "free", "What do you do in your free time?", chunks = (1..5).map { c(it) })

    @Test fun completeDraftIsValid() {
        assertTrue(LessonForm.validate(good, topicExists = true).ok)
    }

    @Test fun questionFieldsAreChecked() {
        val e = LessonForm.validate(good.copy(text = "Hi", hint = "x".repeat(301)), topicExists = false)
        assertEquals("Chọn chủ đề", e.topic)
        assertEquals("Câu hỏi quá ngắn (ít nhất 5 ký tự)", e.text)
        assertEquals("Tối đa 300 ký tự", e.hint)
        assertEquals(3, e.count)
    }

    @Test fun needsFiveToTenChunks() {
        assertEquals("Cần ít nhất 5 cụm (hiện có 4)", LessonForm.validate(good.copy(chunks = good.chunks.take(4)), true).chunkCount)
        assertEquals("Tối đa 10 cụm (hiện có 11)", LessonForm.validate(good.copy(chunks = (1..11).map { c(it) }), true).chunkCount)
    }

    @Test fun eachChunkFieldIsChecked() {
        val bad = good.copy(chunks = good.chunks.toMutableList().also {
            it[1] = ChunkDraft("c2", "", "", "")
            it[3] = c(4, text = "hang out", example = "We play games.")
        })
        val e = LessonForm.validate(bad, true)
        assertEquals(setOf(1, 3), e.chunks.keys)
        assertEquals("Nhập cụm từ", e.chunks[1]!!.text)
        assertEquals("Nhập nghĩa", e.chunks[1]!!.meaning)
        assertEquals("Câu ví dụ phải chứa cụm “hang out” hoặc một biến thể", e.chunks[3]!!.example)
        assertNull(e.chunks[3]!!.text)
    }

    @Test fun exampleMayUseAVariant() {
        // dạng bất quy tắc (went) không tự sinh được nên phải khai báo biến thể
        val d = ChunkDraft("x", "go out", "đi chơi", "We went out last night.", variants = "went out, gone out")
        assertTrue(LessonForm.chunk(d).ok)
        assertFalse(LessonForm.chunk(d.copy(variants = "")).ok)
    }

    @Test fun duplicateChunkInSameQuestion() {
        val d = good.copy(chunks = good.chunks + c(1).copy(id = "c9", text = "  Chunk  1 "))
        assertEquals("Cụm bị trùng trong câu hỏi này", LessonForm.validate(d, true).chunks[5]!!.text)
    }

    @Test fun roundTripKeepsDataAndTrims() {
        val d = good.copy(text = "  What do you do in your free time?  ", status = LessonStatus.PUBLISHED, hint = " Nói về sở thích ")
        val (q, chunks) = LessonForm.toModels(d, now = 42)
        assertEquals("What do you do in your free time?", q.text)
        assertEquals("Nói về sở thích", q.hint)
        assertEquals(listOf("c1", "c2", "c3", "c4", "c5"), q.chunkIds)
        assertEquals(42, q.updatedAt)
        assertTrue(chunks.all { it.topicId == "free" && it.updatedAt == 42L })
        val back = LessonForm.fromModel(q, chunks)
        assertEquals(q, LessonForm.toModels(back, 42).first)
        assertFalse(back.isNew)
    }

    @Test fun variantsAreSplitByComma() {
        val d = good.copy(chunks = listOf(c(1).copy(variants = " a , b,, c ")) + good.chunks.drop(1))
        assertEquals(listOf("a", "b", "c"), LessonForm.toModels(d, 1).second[0].variants)
    }
}
