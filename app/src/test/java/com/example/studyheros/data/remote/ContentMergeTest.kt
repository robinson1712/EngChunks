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

    // Tài liệu dựng tay theo tên trường Firestore; số nguyên là Long
    private fun topicDoc(status: String) = mapOf<String, Any?>(
        "name" to "Thời gian rảnh", "emoji" to "🎧", "order" to 1L, "status" to status, "updatedAt" to 10L,
    )

    private fun questionDoc(status: String) = mapOf<String, Any?>(
        "topicId" to "free", "text" to "What do you do?", "chunkIds" to listOf("a", "b", "c", "d", "e"), "status" to status,
        "order" to 3L, "hint" to "Nói về sở thích", "sampleAnswer" to "I chill out.", "updatedAt" to 10L,
    )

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

    // việc 91, AC-12: bài xuất bản chỉ có trên máy (chưa từng thấy trên máy chủ) không bị ẩn
    @Test fun aPublishedLessonThatOnlyExistsLocallyIsNotHidden() {
        val own = q1.copy(id = "own-1", text = "My own lesson?")
        val withOwn = ContentSnapshot(listOf(t1), listOf(q1, own), listOf(c1))
        val p = ContentMerge.plan(withOwn, RemoteContent(listOf(t1), listOf(q1), listOf(c1)), setOf("free"), setOf("q1"))
        assertEquals(emptyList<String>(), p.hideQuestionIds)
        assertEquals(emptyList<String>(), p.hideTopicIds)
    }

    // việc 91, AC-12
    @Test fun builtInLessonsNeverSeenOnServerStay() {
        // máy chủ trống: không ẩn bài mẫu có sẵn trong app
        val p = ContentMerge.plan(local, RemoteContent(emptyList(), emptyList(), emptyList()), emptySet(), emptySet())
        assertEquals(0, p.changes)
    }

    // việc 91, AC-12: mất mạng
    @Test fun cachedReadNeverHides() {
        val p = ContentMerge.plan(local, RemoteContent(emptyList(), emptyList(), emptyList(), fromCache = true), setOf("free"), setOf("q1", "q2"))
        assertEquals(emptyList<String>(), p.hideQuestionIds)
        assertEquals(emptyList<String>(), p.hideTopicIds)
    }

    // việc 91, AC-12: máy chủ trống
    @Test fun emptyServerNeverHides() {
        val p = ContentMerge.plan(local, RemoteContent(emptyList(), emptyList(), emptyList(), fromCache = false), setOf("free"), setOf("q1", "q2"))
        assertEquals(emptyList<String>(), p.hideQuestionIds)
        assertEquals(emptyList<String>(), p.hideTopicIds)
    }

    @Test fun docsRoundTrip() {
        val q = q1.copy(status = LessonStatus.DRAFT, hint = "Nói về sở thích", sampleAnswer = "I chill out.", order = 3)
        assertEquals(q, ContentDocs.question(q.id, ContentDocs.toMap(q)))
        assertEquals(t1, ContentDocs.topic(t1.id, ContentDocs.toMap(t1)))
        val c = c1.copy(exampleVi = "Tôi thư giãn.", variants = listOf("chilled out"))
        assertEquals(c, ContentDocs.chunk(c.id, ContentDocs.toMap(c)))
    }

    @Test fun everyFieldOfTheDocsIsRead() {
        val q = q1.copy(status = LessonStatus.HIDDEN, hint = "Nói về sở thích", sampleAnswer = "I chill out.", order = 3)
        assertEquals(q, ContentDocs.question(q.id, questionDoc("HIDDEN")))
        assertEquals(t1, ContentDocs.topic(t1.id, topicDoc("PUBLISHED")))
        val c = c1.copy(variants = listOf("chilled out"), exampleVi = "Tôi thư giãn.")
        val chunkDoc = mapOf<String, Any?>(
            "topicId" to "free", "text" to "chill out", "meaning" to "thư giãn", "example" to "I chill out.",
            "exampleVi" to "Tôi thư giãn.", "variants" to listOf("chilled out"), "updatedAt" to 10L,
        )
        assertEquals(c, ContentDocs.chunk(c.id, chunkDoc))
    }

    // việc 99, AC-9: đọc đủ ba trạng thái (admin tải cả Nháp và Ẩn)
    @Test fun everyKnownStatusIsRead() {
        for (status in LessonStatus.entries) {
            assertEquals(status, ContentDocs.topic("free", topicDoc(status.name))?.status)
            assertEquals(status, ContentDocs.question("q1", questionDoc(status.name))?.status)
        }
    }

    // việc 99, AC-9: trạng thái lạ thì bỏ qua cả tài liệu
    @Test fun docsWithUnknownStatusAreSkipped() {
        for (status in listOf("LIVE", "draft", "")) {
            assertNull(status, ContentDocs.topic("free", topicDoc(status)))
            assertNull(status, ContentDocs.question("q1", questionDoc(status)))
        }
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
