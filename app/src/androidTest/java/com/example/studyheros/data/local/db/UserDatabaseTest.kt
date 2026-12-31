package com.example.studyheros.data.local.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.domain.SessionResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.SessionResultStore
import com.example.studyheros.data.local.SessionStore

@RunWith(AndroidJUnit4::class)
class UserDatabaseTest {
    @get:Rule val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    private lateinit var db: AppDatabase

    @Before fun open() {
        db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java).build()
    }

    @After fun close() = db.close()

    @Test fun migrateFrom1KeepsContent() {
        helper.createDatabase("migrate-test", 1).use { it.execSQL("INSERT INTO meta (`key`, value) VALUES ('seed_version', '1')") }
        val v2 = helper.runMigrationsAndValidate("migrate-test", 2, true)
        v2.query("SELECT value FROM meta WHERE `key` = 'seed_version'").use { c -> assertTrue(c.moveToFirst()); assertEquals("1", c.getString(0)) }
        v2.query("SELECT COUNT(*) FROM cards").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }

    @Test fun migrateFrom2AddsLessonSession() {
        helper.createDatabase("migrate-test-2", 2).use { it.execSQL("INSERT INTO progress (owner, streak, lastStudy, totalXp, weeklyXp, weekId, bestStreak, updatedAt) VALUES ('u_a', 2, '2026-12-25', 50, 10, '2026-W52', 2, 1)") }
        val v3 = helper.runMigrationsAndValidate("migrate-test-2", 3, true)
        v3.query("SELECT totalXp FROM progress WHERE owner = 'u_a'").use { c -> assertTrue(c.moveToFirst()); assertEquals(50, c.getInt(0)) }
        v3.query("SELECT COUNT(*) FROM lesson_session").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }

    @Test fun migrateFrom3AddsVocabPicks() {
        helper.createDatabase("migrate-test-3", 3).use { it.execSQL("INSERT INTO vocab_progress (owner, vocabId, level, nextReview, mastered, updatedAt) VALUES ('u_a', 7, 2, '2026-12-25', 0, 1)") }
        val v4 = helper.runMigrationsAndValidate("migrate-test-3", 4, true)
        v4.query("SELECT level FROM vocab_progress WHERE vocabId = 7").use { c -> assertTrue(c.moveToFirst()); assertEquals(2, c.getInt(0)) }
        v4.query("SELECT COUNT(*) FROM vocab_picks").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
    }

    private fun migrate5To6(name: String) = helper.runMigrationsAndValidate(name, 6, true, AppDatabase.MIGRATION_5_6)

    private fun androidx.sqlite.db.SupportSQLiteDatabase.count(sql: String) = query(sql).use { c -> c.moveToFirst(); c.getInt(0) }

    @Test fun migrateFrom5WithDecksDropsVocabAndKeepsDecks() {
        helper.createDatabase("migrate-test-5a", 5).use {
            it.execSQL("INSERT INTO vocab (id, word, pos, ipa, meaning) VALUES (0, 'a', '', '', 'một')")
            it.execSQL("INSERT INTO vocab_picks (owner, vocabId, addedAt) VALUES ('u_a', 0, 1)")
            it.execSQL("INSERT INTO decks (owner, id, name, updatedAt, deleted) VALUES ('u_a', 'deck-1', 'Bộ 1', 1, 0)")
            it.execSQL("INSERT INTO cards (owner, id, text, meaning, topicId, example, level, nextReview, mastered, updatedAt, deleted) VALUES ('u_a', 'c1', 'a', 'một', 'deck-1', '', 0, '2026-12-25', 0, 1, 0)")
        }
        val v6 = migrate5To6("migrate-test-5a")
        assertEquals(0, v6.count("SELECT COUNT(*) FROM sqlite_master WHERE name = 'vocab'"))
        assertEquals(0, v6.count("SELECT COUNT(*) FROM vocab_picks"))
        assertEquals(1, v6.count("SELECT COUNT(*) FROM decks"))
        assertEquals(1, v6.count("SELECT COUNT(*) FROM cards"))
        assertEquals(0, v6.count("SELECT COUNT(*) FROM my_lessons"))
    }

    /** Bản v5 của nhánh Flash card: đã có bài học tự tạo, không còn bảng vocab, chưa có bộ thẻ. */
    @Test fun migrateFrom5WithMyLessonsKeepsLessonsAndAddsDecks() {
        val pick = com.example.studyheros.domain.VocabIds.newOwn()
        helper.createDatabase("migrate-test-5b", 5).use {
            it.execSQL("DROP TABLE vocab")
            it.execSQL("DROP TABLE decks")
            it.execSQL("CREATE TABLE `my_lessons` (`owner` TEXT NOT NULL, `id` TEXT NOT NULL, `title` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`owner`, `id`))")
            it.execSQL("CREATE TABLE `my_words` (`owner` TEXT NOT NULL, `id` INTEGER NOT NULL, `lessonId` TEXT NOT NULL, `position` INTEGER NOT NULL, `word` TEXT NOT NULL, `meaning` TEXT NOT NULL, PRIMARY KEY(`owner`, `id`))")
            it.execSQL("CREATE INDEX `index_my_words_owner_lessonId` ON `my_words` (`owner`, `lessonId`)")
            it.execSQL("INSERT INTO my_lessons (owner, id, title, updatedAt) VALUES ('u_a', 'l1', 'Bài 1', 1)")
            it.execSQL("INSERT INTO my_words (owner, id, lessonId, position, word, meaning) VALUES ('u_a', $pick, 'l1', 0, 'one', 'một')")
            it.execSQL("INSERT INTO vocab_picks (owner, vocabId, addedAt) VALUES ('u_a', $pick, 1)")
        }
        val v6 = migrate5To6("migrate-test-5b")
        assertEquals(1, v6.count("SELECT COUNT(*) FROM my_lessons"))
        assertEquals(1, v6.count("SELECT COUNT(*) FROM my_words"))
        assertEquals(1, v6.count("SELECT COUNT(*) FROM vocab_picks"))
        assertEquals(0, v6.count("SELECT COUNT(*) FROM decks"))
    }

    @Test fun migrateFrom6DropsDecksAndKeepsTheirCards() {
        helper.createDatabase("migrate-test-6", 6).use {
            it.execSQL("INSERT INTO decks (owner, id, name, updatedAt, deleted) VALUES ('u_a', 'deck-1', 'Bộ 1', 1, 0)")
            it.execSQL("INSERT INTO cards (owner, id, text, meaning, topicId, example, level, nextReview, mastered, updatedAt, deleted) VALUES ('u_a', 'c1', 'a', 'một', 'deck-1', '', 2, '2026-12-25', 0, 1, 0)")
            it.execSQL("INSERT INTO my_lessons (owner, id, title, updatedAt) VALUES ('u_a', 'l1', 'Bài 1', 1)")
        }
        val v7 = helper.runMigrationsAndValidate("migrate-test-6", 7, true)
        assertEquals(0, v7.count("SELECT COUNT(*) FROM sqlite_master WHERE name = 'decks'"))
        assertEquals(1, v7.count("SELECT COUNT(*) FROM cards WHERE id = 'c1' AND level = 2 AND nextReview = '2026-12-25' AND deleted = 0"))
        assertEquals(1, v7.count("SELECT COUNT(*) FROM my_lessons"))
    }

    // việc 84, AC-20
    @Test fun migrateFrom7KeepsLessonsWithBlankExamples() {
        val id = com.example.studyheros.domain.VocabIds.newOwn()
        helper.createDatabase("migrate-test-7", 7).use {
            it.execSQL("INSERT INTO my_lessons (owner, id, title, updatedAt) VALUES ('u_a', 'l1', 'Bài 1', 1)")
            it.execSQL("INSERT INTO my_words (owner, id, lessonId, position, word, meaning) VALUES ('u_a', $id, 'l1', 0, 'hot dog', 'xúc xích')")
            it.execSQL("INSERT INTO vocab_progress (owner, vocabId, level, nextReview, mastered, updatedAt) VALUES ('u_a', $id, 2, '2026-12-25', 0, 1)")
            it.execSQL("INSERT INTO vocab_picks (owner, vocabId, addedAt) VALUES ('u_a', $id, 1)")
        }
        val v8 = helper.runMigrationsAndValidate("migrate-test-7", 8, true)
        assertEquals(1, v8.count("SELECT COUNT(*) FROM my_words WHERE id = $id AND word = 'hot dog' AND example = '' AND exampleVi = ''"))
        assertEquals(1, v8.count("SELECT COUNT(*) FROM vocab_progress WHERE vocabId = $id AND level = 2"))
        assertEquals(1, v8.count("SELECT COUNT(*) FROM vocab_picks"))
        assertEquals(1, v8.count("SELECT COUNT(*) FROM my_lessons"))
    }

    // việc 86, AC-24
    @Test fun migrateFrom8KeepsSchedulesWithNoLapses() {
        helper.createDatabase("migrate-test-8", 8).use {
            it.execSQL("INSERT INTO vocab_progress (owner, vocabId, level, nextReview, mastered, updatedAt) VALUES ('u_a', 7, 2, '2026-12-25', 0, 5)")
            it.execSQL("INSERT INTO cards (owner, id, text, meaning, topicId, example, level, nextReview, mastered, updatedAt, deleted) VALUES ('u_a', 'c1', 'take off', 'cất cánh', '', '', 3, '2026-12-20', 1, 6, 0)")
        }
        val v9 = helper.runMigrationsAndValidate("migrate-test-8", 9, true)
        assertEquals(1, v9.count("SELECT COUNT(*) FROM vocab_progress WHERE vocabId = 7 AND level = 2 AND nextReview = '2026-12-25' AND updatedAt = 5 AND lapses = 0 AND lapsedAt IS NULL"))
        assertEquals(1, v9.count("SELECT COUNT(*) FROM cards WHERE id = 'c1' AND level = 3 AND mastered = 1 AND updatedAt = 6 AND lapses = 0 AND lapsedAt IS NULL"))
    }

    // việc 84, AC-11
    @Test fun exampleIsWrittenOnlyToTheSameWordWithoutOne() = runTest {
        val dao = db.user()
        val words = listOf(MyWordEntity("u_a", 1, "l1", 0, "one", "một"), MyWordEntity("u_a", 2, "l1", 1, "two", "hai", "I have two cats.", "Tôi có hai con mèo."))
        dao.saveMyLesson(MyLessonEntity("u_a", "l1", "Bài 1", 1), words)
        dao.setMyWordExample("u_a", 1, "one", "I have one dog.", "Tôi có một con chó.")
        dao.setMyWordExample("u_a", 2, "two", "Two is a number.", "Hai là một con số.") // đã có câu
        dao.setMyWordExample("u_a", 3, "three", "I see three birds.", "Tôi thấy ba con chim.") // đã xoá
        dao.setMyWordExample("u_b", 1, "one", "Khác tài khoản one.", "")
        assertEquals(listOf("I have one dog.", "I have two cats."), dao.myWords("u_a").map { it.example })
        dao.saveMyLesson(MyLessonEntity("u_a", "l1", "Bài 1", 2), listOf(MyWordEntity("u_a", 1, "l1", 0, "won", "thắng")))
        dao.setMyWordExample("u_a", 1, "one", "I have one dog.", "") // từ đã đổi
        assertEquals("", dao.myWords("u_a").single().example)
    }

    @Test fun myLessonSaveEditDelete() = runTest {
        val dao = db.user()
        fun word(owner: String, id: Int, pos: Int, w: String) = MyWordEntity(owner, id, "l1", pos, w, "nghĩa")
        dao.saveMyLesson(MyLessonEntity("u_a", "l1", "Bài 1", 1), listOf(word("u_a", 1, 0, "one"), word("u_a", 2, 1, "two")))
        dao.saveMyLesson(MyLessonEntity("u_b", "l1", "Bài B", 1), listOf(word("u_b", 9, 0, "nine")))
        dao.upsertVocabPick(VocabPickEntity("u_a", 1, 1))
        dao.upsertVocabPick(VocabPickEntity("u_a", 2, 2))
        // bỏ từ 1, thêm từ 3, đổi thứ tự
        dao.saveMyLesson(MyLessonEntity("u_a", "l1", "Bài 1 mới", 2), listOf(word("u_a", 3, 0, "three"), word("u_a", 2, 1, "two")))
        assertEquals("Bài 1 mới", dao.myLessons("u_a").single().title)
        assertEquals(listOf("three", "two"), dao.myWords("u_a").map { it.word })
        assertEquals(listOf(2), dao.vocabPicks("u_a"))
        dao.deleteMyLesson("u_a", "l1")
        assertTrue(dao.myLessons("u_a").isEmpty() && dao.myWords("u_a").isEmpty() && dao.vocabPicks("u_a").isEmpty())
        assertEquals(listOf("nine"), dao.myWords("u_b").map { it.word })
    }

    @Test fun vocabPicksPerOwnerInOrder() = runTest {
        val dao = db.user()
        dao.upsertVocabPick(VocabPickEntity("u_a", 9, 1))
        dao.upsertVocabPick(VocabPickEntity("u_a", 3, 2))
        dao.upsertVocabPick(VocabPickEntity("u_b", 5, 3))
        assertEquals(listOf(9, 3), dao.vocabPicks("u_a"))
        dao.deleteVocabPick("u_a", 9)
        assertEquals(listOf(3), dao.observeVocabPicks("u_a").first())
        dao.clearVocabPicks("u_a")
        assertTrue(dao.vocabPicks("u_a").isEmpty())
        assertEquals(listOf(5), dao.vocabPicks("u_b"))
    }

    @Test fun lessonSessionRoundTripPerOwner() = runTest {
        val dao = db.user()
        val s = com.example.studyheros.domain.LessonSession(
            "w-1", listOf("w1", "w2", "w3"), com.example.studyheros.domain.LessonStep.BUILD,
            com.example.studyheros.domain.LessonRun().finishGame(0, true, 100).finishGame(1, false, 73),
            com.example.studyheros.domain.GameProgress(index = 1, mistakes = 2, placed = listOf(0, 2)),
        )
        dao.upsertLessonSession(SessionStore.toEntity("u_a", s, 1))
        assertEquals(s, dao.lessonSession("u_a")?.let(SessionStore::toModel))
        assertEquals(null, dao.lessonSession("u_b"))
        dao.setInLesson("u_a", false)
        assertFalse(dao.lessonSession("u_a")!!.inLesson)
        dao.clearLessonSession("u_a")
        assertEquals(null, dao.observeLessonSession("u_a").first())
    }

    private fun card(owner: String, id: String, next: String, mastered: Boolean = false) =
        CardEntity(owner, id, id, "nghĩa", "work", "", 0, next, mastered, 1)

    @Test fun dueCardsAreQueriedPerOwnerAndDate() = runTest {
        val dao = db.user()
        dao.upsertCards(listOf(card("u_a", "c1", "2026-12-24"), card("u_a", "c2", "2026-12-26"), card("u_a", "c3", "2026-12-20", mastered = true), card("u_b", "c4", "2026-12-01")))
        assertEquals(listOf("c1"), dao.dueCards("u_a", "2026-12-25").map { it.id })
        assertEquals(listOf("c1"), dao.observeDueIds("u_a", "2026-12-25").first())
        assertEquals(listOf("c4"), dao.dueCards("u_b", "2026-12-25").map { it.id })
    }

    @Test fun deletedCardsAreHiddenButKept() = runTest {
        val dao = db.user()
        dao.upsertCards(listOf(card("u_a", "c1", "2026-12-24")))
        dao.markCardDeleted("u_a", "c1", 9)
        assertTrue(dao.cards("u_a").isEmpty())
        assertFalse(dao.observeHasCard("u_a", "c1").first())
        assertTrue(dao.card("u_a", "c1")!!.deleted)
    }

    @Test fun resultsRoundTripThroughEntity() = runTest {
        val r = SessionResult("w-1", "I take a break", listOf("w4"), listOf(true, false), 25, "2026-12-25", listOf(100, null, 87, 60))
        db.user().insertResults(listOf(SessionResultStore.toEntity("u_a", r, "id1", 1)))
        assertEquals(r, SessionResultStore.toResult(db.user().results("u_a").single()))
    }

    @Test fun progressCombinesDays() = runTest {
        val dao = db.user()
        dao.upsertProgress(ProgressEntity("u_a", 3, "2026-12-25", 120, 40, "2026-W52", 5, 1))
        dao.upsertDayXp(listOf(DayXpEntity("u_a", "2026-12-24", 10), DayXpEntity("u_a", "2026-12-25", 30)))
        val p = ProgressStore.toProgress(dao.progress("u_a"), dao.dayXp("u_a"))
        assertEquals(3, p.streak)
        assertEquals(120, p.totalXp)
        assertEquals(2, p.dayXp.size)
        assertEquals(30, p.dayXp[java.time.LocalDate.parse("2026-12-25")])
    }
}
