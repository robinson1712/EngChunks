package com.example.studyheros.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.db.AppDatabase
import com.example.studyheros.data.db.QuestionEntity
import com.example.studyheros.data.db.VocabEntity
import com.example.studyheros.domain.VocabEntry
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question

@RunWith(AndroidJUnit4::class)
class ContentDatabaseTest {
    private lateinit var db: AppDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java).build()
    }

    @After fun close() = db.close()

    @Test fun seedFillsEveryTable() = runTest {
        ContentRepository.seedIfNeeded(db.content())
        assertEquals(SeedData.topics.size, db.content().topics().size)
        assertEquals(SeedData.questions.size, db.content().questions().size)
        assertEquals(SeedData.chunks.size, db.content().chunks().size)
        assertEquals(SeedData.questions.first().chunkIds, db.content().questions().first { it.id == SeedData.questions.first().id }.chunkIds)
    }

    @Test fun seedDoesNotOverwriteAdminEdits() = runTest {
        val dao = db.content()
        ContentRepository.seedIfNeeded(dao)
        val q = dao.questions().first()
        dao.upsertQuestions(listOf(q.copy(text = "Edited", status = LessonStatus.HIDDEN)))
        dao.setMeta(com.example.studyheros.data.db.MetaEntity("seed_version", "0")) // giả lập bản cập nhật có dữ liệu mẫu mới
        ContentRepository.seedIfNeeded(dao)
        val after = dao.questions().first { it.id == q.id }
        assertEquals("Edited", after.text)
        assertEquals(LessonStatus.HIDDEN, after.status)
    }

    @Test fun statusUpdateAndDelete() = runTest {
        val dao = db.content()
        dao.upsertQuestions(listOf(QuestionEntity.of(Question("n-1", "work", "New?", listOf("w1"), LessonStatus.DRAFT))))
        assertEquals(1, dao.countByStatus(LessonStatus.DRAFT))
        dao.setQuestionStatus("n-1", LessonStatus.PUBLISHED, 5)
        assertEquals(0, dao.countByStatus(LessonStatus.DRAFT))
        assertEquals(5, dao.questions().single().updatedAt)
        dao.deleteQuestion("n-1")
        assertEquals(0, dao.questions().size)
    }

    @Test fun vocabReplaceKeepsVersion() {
        val dao = db.vocab()
        dao.replaceAll(listOf(VocabEntity.of(VocabEntry(0, "a", "n", "/a/", "một"))), "vocab_version", 1)
        dao.replaceAll(listOf(VocabEntity.of(VocabEntry(0, "b", "n", "/b/", "hai")), VocabEntity.of(VocabEntry(1, "c", "n", "/c/", "ba"))), "vocab_version", 2)
        assertEquals(2, dao.count())
        assertEquals("2", dao.meta("vocab_version"))
        assertEquals("b", dao.all().first().word)
    }
}
