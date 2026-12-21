package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.TalkRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TalkContentTest {
    @Test fun sixTopicsTwelveLessonsOfThreePhrases() {
        assertEquals(6, TalkRepository.topics.size)
        assertEquals(12, TalkRepository.lessons.map { it.id }.distinct().size)
        assertTrue(TalkRepository.lessons.all { it.chunks.size == 3 })
    }

    @Test fun everyExampleContainsItsPhraseAndGapWord() {
        TalkRepository.topics.flatMap { it.chunks }.forEach {
            assertTrue(it.id, ChunkMatcher.blank(it).contains("____"))
            assertTrue(it.id, it.blankWord.isNotEmpty() && it.example.contains(it.blankWord, ignoreCase = true))
        }
    }

    @Test fun talkIdsDoNotCollideWithIeltsIds() {
        val ids = (ContentRepository.allChunks() + TalkRepository.topics.flatMap { it.chunks }).map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test fun everyLessonMakesADrill() {
        TalkRepository.lessons.forEach { assertTrue(it.id, Drill.build(it.chunks, TalkRepository.pool(it)).last() is Exercise.Write) }
    }
}
