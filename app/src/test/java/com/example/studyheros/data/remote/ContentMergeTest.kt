package com.example.studyheros.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic

class ContentMergeTest {
    private val t1 = Topic("free", "Thời gian rảnh", "🎧", 1, updatedAt = 10)
    private val c1 = Chunk("a", "free", "chill out", "thư giãn", "I chill out.", updatedAt = 10)
    private val q1 = Question("q1", "free", "What do you do?", listOf("a", "b", "c", "d", "e"), updatedAt = 10)
    private val q2 = Question("q2", "free", "Where do you go?", listOf("a", "b", "c", "d", "e"), updatedAt = 10)
    private val local = ContentSnapshot(listOf(t1), listOf(q1, q2), listOf(c1))

    @Test fun newRemoteItemsAreAdded() {
        val q3 = q1.copy(id = "q3", text = "New question?")
        val p = ContentMerge.plan(local, RemoteContent(listOf(t1), listOf(q3), emptyList()), emptySet(), emptySet())
        assertEquals(listOf(q3), p.questions)
        assertEquals(emptyList<Topic>(), p.topics) // cùng updatedAt: không ghi lại
    }

    @Test fun newerRemoteWinsOlderRemoteIsIgnored() {
        val newer = q1.copy(text = "Edited on server", updatedAt = 20)
        val older = q2.copy(text = "Old copy", updatedAt = 5)
        val p = ContentMerge.plan(local, RemoteContent(emptyList(), listOf(newer, older), emptyList()), emptySet(), emptySet())
        assertEquals(listOf(newer), p.questions)
    }

    @Test fun questionRemovedFromServerIsHiddenLocally() {
        val p = ContentMerge.plan(local, RemoteContent(listOf(t1), listOf(q1), listOf(c1)), setOf("free"), setOf("q1", "q2"))
        assertEquals(listOf("q2"), p.hideQuestionIds)
        assertEquals(setOf("q1", "q2"), p.knownQuestionIds)
    }

    @Test fun builtInLessonsNeverSeenOnServerStay() {
        // máy chủ trống: không ẩn bài mẫu có sẵn trong app
        val p = ContentMerge.plan(local, RemoteContent(emptyList(), emptyList(), emptyList()), emptySet(), emptySet())
        assertEquals(0, p.changes)
    }

    @Test fun cachedReadNeverHides() {
        val p = ContentMerge.plan(local, RemoteContent(emptyList(), emptyList(), emptyList(), fromCache = true), setOf("free"), setOf("q1", "q2"))
        assertEquals(emptyList<String>(), p.hideQuestionIds)
        assertEquals(emptyList<String>(), p.hideTopicIds)
    }

    @Test fun emptyServerNeverHides() {
        val p = ContentMerge.plan(local, RemoteContent(emptyList(), emptyList(), emptyList(), fromCache = false), setOf("free"), setOf("q1", "q2"))
        assertEquals(emptyList<String>(), p.hideQuestionIds)
        assertEquals(emptyList<String>(), p.hideTopicIds)
    }

    @Test fun docsRoundTrip() {
        val q = q1.copy(status = LessonStatus.DRAFT, hint = "Nói về sở thích", sampleAnswer = "I chill out.", order = 3)
        assertEquals(q, ContentDocs.question(q.id, ContentDocs.toMap(q)))
        assertEquals(t1, ContentDocs.topic(t1.id, ContentDocs.toMap(t1)))
        val c = c1.copy(variants = listOf("chilled out"), exampleVi = "Tôi thư giãn.")
        assertEquals(c, ContentDocs.chunk(c.id, ContentDocs.toMap(c)))
    }

    @Test fun firestoreNumbersAreLongs() {
        // Firestore trả số nguyên dạng Long
        val d = mapOf("name" to "Gia đình", "emoji" to "👪", "order" to 4L, "status" to "PUBLISHED", "updatedAt" to 99L)
        assertEquals(Topic("fam", "Gia đình", "👪", 4, LessonStatus.PUBLISHED, 99), ContentDocs.topic("fam", d))
    }

    @Test fun brokenDocsAreSkipped() {
        assertNull(ContentDocs.question("x", mapOf("topicId" to "free", "text" to "Hi?", "chunkIds" to emptyList<String>(), "status" to "PUBLISHED")))
        assertNull(ContentDocs.topic("x", mapOf("name" to "A", "status" to "LIVE")))
        assertNull(ContentDocs.chunk("x", mapOf("text" to "a")))
        assertTrue(ContentDocs.chunk("x", mapOf("text" to "a", "meaning" to "b")) != null)
    }
}
