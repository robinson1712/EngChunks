package com.example.studyheros.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PickedChunksTest {
    private fun c(id: String) = Chunk(id, "work", "text $id", "nghĩa $id", "Say text $id now.")
    private val question = Question("q", "work", "Title.", listOf("c1", "c2", "c3"))
    private val snapshot = ContentSnapshot(
        listOf(Topic("work", "Work", "w", 0)),
        listOf(question),
        listOf("c1", "c2", "c3", "c4", "c5", "c6").map(::c),
    )

    private fun picked(vararg ids: String, q: Question = question) = snapshot.picked(q, ids.toList()).map { it.id }

    // AC-18
    @Test fun chunksStillInTheLessonFollowTheLessonOrder() {
        assertEquals(listOf("c1", "c3"), picked("c3", "c1"))
    }

    // AC-18
    @Test fun chunksNoLongerInTheLessonComeAfterInTheChosenOrder() {
        assertEquals(listOf("c1", "c3", "c5", "c4"), picked("c5", "c3", "c4", "c1"))
    }

    // AC-18
    @Test fun allChosenChunksOutsideTheLessonKeepTheChosenOrder() {
        assertEquals(listOf("c6", "c4", "c5"), picked("c6", "c4", "c5"))
    }

    // AC-18: cả danh sách của bài vừa đổi khi lượt đang dở
    @Test fun aRunSurvivesTheLessonGettingAnEntirelyNewList() {
        val changed = question.copy(chunkIds = listOf("c4", "c5", "c6"))
        assertEquals(listOf("c3", "c1", "c2"), picked("c3", "c1", "c2", q = changed))
    }

    // AC-18
    @Test fun lessonChunksThatWereNotChosenAreNotAdded() {
        assertEquals(listOf("c2"), picked("c2"))
    }

    // AC-18: cụm không còn trong database thì không trả về
    @Test fun aChunkMissingFromTheDatabaseIsLeftOut() {
        assertEquals(listOf("c2", "c5"), picked("gone", "c5", "c2"))
    }

    // AC-18
    @Test fun aLessonChunkMissingFromTheDatabaseIsLeftOut() {
        val stale = question.copy(chunkIds = listOf("gone", "c1"))
        assertEquals(listOf("c1"), picked("gone", "c1", q = stale))
    }

    // AC-18
    @Test fun nothingChosenGivesNothing() {
        assertEquals(emptyList<String>(), picked())
    }
}
