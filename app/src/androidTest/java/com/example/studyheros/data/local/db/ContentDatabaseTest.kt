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
import com.example.studyheros.data.local.seed.SeedUpgrade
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

    @Test fun seedDoesNotOverwriteAdminEdits() = runTest {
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

    /** Máy đang ở bản mẫu 2: chỉ có 200 cụm cũ, bài mẫu dùng danh sách cũ. */
    private suspend fun installVersion2() {
        val dao = db.content()
        ContentRepository.seedIfNeeded(dao)
        dao.upsertQuestions(dao.questions().map { q -> q.copy(chunkIds = SeedUpgrade.oldChunkIds(q.id)!!) })
        deleteNewChunks()
        dao.setMeta(MetaEntity("seed_version", "2"))
    }

    /** Xoá 800 cụm số 21–100 bằng SQL, vì bản mẫu 2 chưa có chúng. */
    private fun deleteNewChunks() {
        val sql = db.openHelper.writableDatabase
        val table = sql.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name LIKE '%chunk%'").use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0)) }.single()
        }
        SeedData.chunks.filter { it.id.dropWhile(Char::isLetter).toInt() > 20 }
            .forEach { sql.execSQL("DELETE FROM `$table` WHERE id = ?", arrayOf<Any>(it.id)) }
    }

    // AC-14
    @Test fun upgradeFromVersion2AddsTheChunksAndMovesUntouchedLessonsToTheNewLists() = runTest {
        val dao = db.content()
        installVersion2()
        assertEquals(200, dao.chunks().size)
        val edited = dao.questions().first { it.id == "w-2" }.copy(text = "My own title.", status = LessonStatus.HIDDEN, updatedAt = 1234)
        dao.upsertQuestions(listOf(edited))

        ContentRepository.seedIfNeeded(dao)

        assertEquals(1000, dao.chunks().size)
        val after = dao.questions().associateBy { it.id }
        SeedData.questions.forEach { assertEquals(it.id, it.chunkIds, after[it.id]!!.chunkIds) }
        assertEquals(edited.copy(chunkIds = SeedData.questions.first { it.id == "w-2" }.chunkIds), after["w-2"])
    }

    // AC-15
    @Test fun upgradeKeepsChangedLists() = runTest {
        val dao = db.content()
        installVersion2()
        val questions = dao.questions().associateBy { it.id }
        val chosen = listOf(
            questions["w-1"]!!.let { it.copy(chunkIds = it.chunkIds.reversed()) },
            questions["h-1"]!!.let { it.copy(chunkIds = it.chunkIds.dropLast(1), updatedAt = 99) },
            // updatedAt = 0 nhưng danh sách đã khác mẫu cũ
            questions["f-1"]!!.let { it.copy(chunkIds = it.chunkIds.take(5), updatedAt = 0) },
        )
        dao.upsertQuestions(chosen)

        ContentRepository.seedIfNeeded(dao)

        val after = dao.questions().associateBy { it.id }
        chosen.forEach { assertEquals(it.id, it, after[it.id]) }
    }

    // AC-14: chạy lại lần nữa không đổi gì
    @Test fun runningTheUpgradeAgainChangesNothing() = runTest {
        val dao = db.content()
        installVersion2()
        ContentRepository.seedIfNeeded(dao)
        val questions = dao.questions().associateBy { it.id }
        val chunks = dao.chunks().associateBy { it.id }

        ContentRepository.seedIfNeeded(dao)
        assertEquals(questions, dao.questions().associateBy { it.id })
        assertEquals(chunks, dao.chunks().associateBy { it.id })

        dao.setMeta(MetaEntity("seed_version", "2"))
        ContentRepository.seedIfNeeded(dao)
        assertEquals(questions, dao.questions().associateBy { it.id })
        assertEquals(chunks, dao.chunks().associateBy { it.id })
    }

    // việc 99: admin đổi trạng thái (ghi cả updatedAt) rồi xoá một bài
    @Test fun changingTheStatusAndDeletingALessonUpdatesTheTable() = runTest {
        val dao = db.content()
        dao.upsertQuestions(listOf(QuestionEntity.of(Question("n-1", "work", "New?", listOf("w1"), LessonStatus.DRAFT))))
        assertEquals(1, dao.countByStatus(LessonStatus.DRAFT))
        dao.setQuestionStatus("n-1", LessonStatus.PUBLISHED, 5)
        assertEquals(0, dao.countByStatus(LessonStatus.DRAFT))
        assertEquals(5, dao.questions().single().updatedAt)
        dao.deleteQuestion("n-1")
        assertEquals(0, dao.questions().size)
    }

    // việc 99, AC-9: dòng DRAFT lưu trong Room đọc lại vẫn là DRAFT
    @Test fun aStoredDraftRowIsReadBackAsDraft() = runTest {
        val dao = db.content()
        dao.upsertQuestions(listOf(QuestionEntity.of(Question("n-1", "work", "New?", listOf("w1"), LessonStatus.DRAFT))))
        assertEquals(LessonStatus.DRAFT, dao.questions().single().status)
    }

    // việc 99, AC-11: bài xuất bản tự soạn (không thuộc dữ liệu mẫu) vẫn còn sau khi nạp lại dữ liệu mẫu
    @Test fun aPublishedLessonWrittenByTheAdminSurvivesReseeding() = runTest {
        val dao = db.content()
        ContentRepository.seedIfNeeded(dao)
        dao.upsertQuestions(listOf(QuestionEntity.of(Question("n-1", "work", "New?", listOf("w1"), LessonStatus.PUBLISHED))))
        dao.setMeta(MetaEntity("seed_version", "0"))

        ContentRepository.seedIfNeeded(dao)

        val mine = dao.questions().single { it.id == "n-1" }
        assertEquals("New?", mine.text)
        assertEquals(listOf("w1"), mine.chunkIds)
        assertEquals(LessonStatus.PUBLISHED, mine.status)
        assertEquals(SeedData.questions.size + 1, dao.questions().size)
    }
}
