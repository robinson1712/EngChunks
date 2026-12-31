package com.example.studyheros.data.local.db

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.data.local.SeedData
import com.example.studyheros.data.repository.ContentRepository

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

    @Test fun seedDoesNotOverwriteLocalEdits() = runTest {
        val dao = db.content()
        ContentRepository.seedIfNeeded(dao)
        val q = dao.questions().first()
        dao.upsertQuestions(listOf(q.copy(text = "Edited", status = LessonStatus.HIDDEN)))
        dao.setMeta(com.example.studyheros.data.local.db.MetaEntity("seed_version", "0")) // giả lập bản cập nhật có dữ liệu mẫu mới
        ContentRepository.seedIfNeeded(dao)
        val after = dao.questions().first { it.id == q.id }
        assertEquals("Edited", after.text)
        assertEquals(LessonStatus.HIDDEN, after.status)
    }

    @Test fun upgradeRenamesOldQuestionsToStatements() = runTest {
        val dao = db.content()
        ContentRepository.seedIfNeeded(dao)
        val old = mapOf("w-2" to "How do you handle a tight deadline?", "w-8" to "Tell me about a mistake you made at school or work.", "w-3" to "My own title.")
        dao.upsertQuestions(dao.questions().mapNotNull { q -> old[q.id]?.let { q.copy(text = it, status = LessonStatus.HIDDEN) } })
        dao.setMeta(MetaEntity("seed_version", "1"))
        ContentRepository.seedIfNeeded(dao)
        val after = dao.questions().associateBy { it.id }
        assertEquals(SeedData.questions.first { it.id == "w-2" }.text, after["w-2"]!!.text)
        assertEquals(SeedData.questions.first { it.id == "w-8" }.text, after["w-8"]!!.text)
        assertEquals("My own title.", after["w-3"]!!.text)
        assertEquals(LessonStatus.HIDDEN, after["w-2"]!!.status)
    }

    // việc 91, AC-10: dòng còn status DRAFT của bản cũ đọc thành HIDDEN, không crash
    @Test fun aStoredDraftRowIsReadAsHidden() = runTest {
        val dao = db.content()
        dao.upsertQuestions(listOf("n-1", "n-2").map { QuestionEntity.of(Question(it, "work", "New?", listOf("w1"), LessonStatus.PUBLISHED)) })
        db.openHelper.writableDatabase.execSQL("UPDATE questions SET status = 'DRAFT' WHERE id = ?", arrayOf<Any>("n-1"))

        val after = dao.questions().associateBy { it.id }

        assertEquals(LessonStatus.HIDDEN, after["n-1"]!!.status)
        assertEquals(LessonStatus.PUBLISHED, after["n-2"]!!.status)
    }

    // việc 91, AC-12: bài xuất bản tự soạn vẫn còn trên máy sau khi nạp lại dữ liệu mẫu
    @Test fun aSelfWrittenPublishedLessonStaysAfterSeeding() = runTest {
        val dao = db.content()
        ContentRepository.seedIfNeeded(dao)
        dao.upsertQuestions(listOf(QuestionEntity.of(Question("n-1", "work", "My own lesson.", listOf("w1"), LessonStatus.PUBLISHED))))
        dao.setMeta(MetaEntity("seed_version", "0"))

        ContentRepository.seedIfNeeded(dao)

        val own = dao.questions().first { it.id == "n-1" }
        assertEquals("My own lesson.", own.text)
        assertEquals(LessonStatus.PUBLISHED, own.status)
    }
}
