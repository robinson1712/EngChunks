package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.Question
import com.example.englishstudyapp.data.ContentRepository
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

    @Test fun questionNeedsFiveToEightKnownUniqueChunks() {
        val known = ContentRepository.allChunks().associateBy { it.id }
        assertTrue(LessonValidator.question(ContentRepository.allQuestions().first(), known).isEmpty())
        val (a, b, c) = ContentRepository.allQuestions().first().chunkIds
        assertEquals(1, LessonValidator.question(Question("q", "work", "Hi?", listOf(a, b)), known).size)
        val errs = LessonValidator.question(Question("q", "work", " ", listOf(a, a, b, c, "zz")), known)
        assertEquals(3, errs.size)
    }

    @Test fun seedDataIsValid() {
        val known = ContentRepository.allChunks().associateBy { it.id }
        assertTrue(ContentRepository.allChunks().flatMap(LessonValidator::chunk).isEmpty())
        assertTrue(ContentRepository.allQuestions().flatMap { LessonValidator.question(it, known) }.isEmpty())
    }
}
