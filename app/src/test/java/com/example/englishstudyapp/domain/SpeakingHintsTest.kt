package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.ContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeakingHintsTest {
    @Test fun everyQuestionHasAllThreeLevels() {
        ContentRepository.allQuestions().forEach { q ->
            val chunks = ContentRepository.chunks(q)
            (SpeakingHints.IDEAS..SpeakingHints.FRAMES).forEach {
                assertTrue("${q.id} level $it", SpeakingHints.lines(q, chunks, "", it).isNotEmpty())
            }
        }
    }

    @Test fun phrasesAlreadySpokenAreHidden() {
        val q = ContentRepository.allQuestions().first()
        val chunks = ContentRepository.chunks(q).take(2)
        val lines = SpeakingHints.lines(q, chunks, "It has ${chunks[0].text}.", SpeakingHints.PHRASES)
        assertEquals(listOf("${chunks[1].text}: ${chunks[1].meaning}"), lines)
    }
}
