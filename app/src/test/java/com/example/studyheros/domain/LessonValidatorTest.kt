package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question
import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonValidatorTest {
    private val ok = Chunk("a", "t", "take a break", "nghỉ", "I take a break.")

    @Test fun validChunk() = assertTrue(LessonValidator.chunk(ok).isEmpty())

    @Test fun missingFieldsReported() {
        assertEquals(3, LessonValidator.chunk(Chunk("a", "t", "", "", "")).size - 0)
    }

    @Test fun exampleMustContainChunk() {
        assertEquals(listOf("Câu ví dụ không chứa cụm 'take a break'"), LessonValidator.chunk(ok.copy(example = "Nothing here.")))
    }

    @Test fun questionNeedsFiveToTenKnownUniqueChunks() {
        val known = SeedData.chunks.associateBy { it.id }
        assertTrue(LessonValidator.question(SeedData.questions.first(), known).isEmpty())
        assertEquals(1, LessonValidator.question(Question("q", "work", "Hi?", listOf("w1", "w2")), known).size)
        val errs = LessonValidator.question(Question("q", "work", " ", listOf("w1", "w1", "w2", "w3", "zz")), known)
        assertEquals(3, errs.size)
    }

    @Test fun seedDataIsValid() {
        val known = SeedData.chunks.associateBy { it.id }
        assertTrue(SeedData.chunks.flatMap(LessonValidator::chunk).isEmpty())
        assertTrue(SeedData.questions.flatMap { LessonValidator.question(it, known) }.isEmpty())
    }
}
