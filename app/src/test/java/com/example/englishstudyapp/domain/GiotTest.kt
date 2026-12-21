package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.GiotRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GiotTest {
    @Test fun everyQuestionHasIdeasSamplesAndKnownPhrases() {
        ContentRepository.allQuestions().forEach { q ->
            val lesson = GiotRepository.lesson(q.id)!!
            val bank = ContentRepository.chunks(q).map { it.text }
            assertTrue(q.id, lesson.ideas.size >= 4 && lesson.samples.size >= 2)
            lesson.ideas.flatMap { it.options }.forEach { assertTrue("${q.id}: ${it.phrase}", it.phrase in bank) }
        }
    }

    @Test fun repeatMarksMissingWordsAndForgivesPunctuationAndContractions() {
        val target = "I'm from a small town, near the sea."
        assertTrue(RepeatCheck.compare(target, "i am from a small town near a sea").complete)
        val partly = RepeatCheck.compare(target, "I am from a town near the sea")
        assertEquals("small", partly.missing)
        assertEquals(1, partly.words.count { !it.ok })
    }

    @Test fun ideaPagesWrapAndKeywordsAreUnique() {
        assertEquals(listOf(5, 1, 2, 3), GiotPicks.page(listOf(1, 2, 3, 4, 5), 1))
        assertEquals(listOf("Sea", "walk"), GiotPicks.keywords(listOf(listOf("Sea"), listOf("sea", "walk"))))
    }
}
