package com.example.studyheros.data.local.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.room.withTransaction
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

    // việc 88, AC-34
    @Test fun migrateFrom9KeepsSchedulesAndLessonInProgress() {
        helper.createDatabase("migrate-test-9", 9).use {
            it.execSQL("INSERT INTO vocab_progress (owner, vocabId, level, nextReview, mastered, updatedAt, lapses, lapsedAt) VALUES ('u_a', 7, 0, '2026-12-25', 0, 5, 2, '2026-12-25T09:30')")
            it.execSQL("INSERT INTO cards (owner, id, text, meaning, topicId, example, level, nextReview, mastered, updatedAt, deleted) VALUES ('u_a', 'c1', 'take off', 'cất cánh', '', '', 3, '2026-12-20', 1, 6, 0)")
            it.execSQL("INSERT INTO lesson_session (owner, questionId, chunkIds, step, inLesson, games, scores, progress, updatedAt) VALUES ('u_a', 'w-1', '[\"w1\"]', 'BUILD', 1, '1,0,', '100,73,,', '{}', 7)")
        }
        val v10 = helper.runMigrationsAndValidate("migrate-test-9", 10, true)
        assertEquals(1, v10.count("SELECT COUNT(*) FROM vocab_progress WHERE vocabId = 7 AND level = 0 AND nextReview = '2026-12-25' AND updatedAt = 5 AND lapses = 2 AND lapsedAt = '2026-12-25T09:30' AND levelSince IS NULL"))
        assertEquals(1, v10.count("SELECT COUNT(*) FROM cards WHERE id = 'c1' AND level = 3 AND mastered = 1 AND updatedAt = 6 AND levelSince IS NULL"))
        assertEquals(1, v10.count("SELECT COUNT(*) FROM lesson_session WHERE step = 'BUILD' AND games = '1,0,' AND scores = '100,73,,' AND recalls = ''"))
    }

    private fun migrate10To11(name: String) = helper.runMigrationsAndValidate(name, 11, true, MIGRATION_10_11)

    private fun androidx.sqlite.db.SupportSQLiteDatabase.card(
        id: String, text: String, level: Int = 0, next: String = "2026-12-25", mastered: Int = 0, at: Long = 1, deleted: Int = 0,
        example: String = "", lapses: Int = 0, lapsedAt: String? = null, since: String? = null, owner: String = "u_a",
    ) = execSQL(
        "INSERT INTO cards (owner, id, text, meaning, topicId, example, level, nextReview, mastered, updatedAt, deleted, lapses, lapsedAt, levelSince) VALUES (?, ?, ?, 'nghĩa', '', ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        arrayOf<Any?>(owner, id, text, example, level, next, mastered, at, deleted, lapses, lapsedAt, since),
    )

    private fun androidx.sqlite.db.SupportSQLiteDatabase.progress(id: Int, level: Int, next: String, at: Long, owner: String = "u_a") =
        execSQL("INSERT INTO vocab_progress (owner, vocabId, level, nextReview, mastered, updatedAt) VALUES (?, ?, ?, ?, 0, ?)", arrayOf<Any?>(owner, id, level, next, at))

    // việc 90, AC-9, AC-10, AC-11, AC-12, AC-19
    @Test fun migrateFrom10MovesCardSchedulesToProgress() {
        fun id(chunk: String) = com.example.studyheros.domain.VocabIds.ofChunk(chunk)
        helper.createDatabase("migrate-test-10a", 10).use {
            it.card("chunk-w1", "only card", level = 2, next = "2026-12-30", at = 5, lapses = 2, lapsedAt = "2026-12-24T09:30", since = "2026-12-20")
            it.card("chunk-w2", "card wins", level = 2, next = "2026-12-30", at = 5)
            it.progress(id("w2"), 0, "2026-12-25", at = 9)
            it.card("chunk-w3", "progress wins", at = 9)
            it.progress(id("w3"), 2, "2026-12-30", at = 5)
            it.card("chunk-w4", "deleted", level = 2, deleted = 1)
            it.card("chunk-w1", "other account", level = 1, next = "2026-12-28", at = 7, owner = "u_b")
            it.execSQL("INSERT INTO vocab_picks (owner, vocabId, addedAt) VALUES ('u_a', ${id("w1")}, 1)")
        }
        val v11 = migrate10To11("migrate-test-10a")
        fun row(owner: String, chunk: String, where: String) = v11.count("SELECT COUNT(*) FROM vocab_progress WHERE owner = '$owner' AND vocabId = ${id(chunk)} AND $where")
        assertEquals(1, row("u_a", "w1", "level = 2 AND nextReview = '2026-12-30' AND mastered = 0 AND updatedAt = 5 AND lapses = 2 AND lapsedAt = '2026-12-24T09:30' AND levelSince = '2026-12-20'"))
        assertEquals(1, row("u_a", "w2", "level = 2 AND nextReview = '2026-12-30' AND updatedAt = 10"))
        assertEquals(1, row("u_a", "w3", "level = 2 AND nextReview = '2026-12-30' AND updatedAt = 5"))
        assertEquals(0, row("u_a", "w4", "1"))
        assertEquals(1, row("u_b", "w1", "level = 1 AND nextReview = '2026-12-28' AND updatedAt = 7"))
        assertEquals(4, v11.count("SELECT COUNT(*) FROM vocab_progress"))
        assertEquals(0, v11.count("SELECT COUNT(*) FROM my_lessons"))
        assertEquals(1, v11.count("SELECT COUNT(*) FROM vocab_picks WHERE vocabId = ${id("w1")}"))
        assertEquals(0, v11.count("SELECT COUNT(*) FROM sqlite_master WHERE name = 'cards'"))
    }

    // việc 90, AC-13 tới AC-18
    @Test fun migrateFrom10TurnsOwnCardsIntoALesson() {
        val word = com.example.studyheros.domain.VocabIds.newOwn()
        val own = com.example.studyheros.domain.OldNotebook.wordId("own-a")
        val oldNumber = com.example.studyheros.domain.VocabIds.ofCard("own-a")
        helper.createDatabase("migrate-test-10b", 10).use {
            it.execSQL("INSERT INTO my_lessons (owner, id, title, updatedAt) VALUES ('u_a', 'l1', 'Bài 1', 1)")
            it.execSQL("INSERT INTO my_words (owner, id, lessonId, position, word, meaning) VALUES ('u_a', $word, 'l1', 0, 'hot dog', 'xúc xích')")
            it.card("vocab-$word", "hot dog", level = 1, next = "2026-12-28", at = 3)
            it.card("own-a", "it's fine", level = 1, next = "2026-12-28", at = 5, example = "It's fine by me.")
            it.card("deck-card", "never studied", next = "9999-12-31", at = 4)
            it.card("own-gone", "deleted", deleted = 1)
            it.execSQL("INSERT INTO vocab_picks (owner, vocabId, addedAt) VALUES ('u_a', $oldNumber, 1)")
            it.execSQL("INSERT INTO vocab_picks (owner, vocabId, addedAt) VALUES ('u_a', $word, 2)")
            it.execSQL("INSERT INTO lesson_session (owner, questionId, chunkIds, step, inLesson, games, scores, progress, updatedAt) VALUES ('u_a', 'notebook', '[\"own-a\"]', 'MATCH', 1, ',,', ',,,', '{}', 7)")
            it.execSQL("INSERT INTO lesson_session (owner, questionId, chunkIds, step, inLesson, games, scores, progress, updatedAt) VALUES ('u_b', 'w-1', '[\"w1\"]', 'MATCH', 1, ',,', ',,,', '{}', 7)")
        }
        val v11 = migrate10To11("migrate-test-10b")
        assertEquals(1, v11.count("SELECT COUNT(*) FROM my_lessons WHERE title = 'Từ trong Sổ tay cũ'"))
        assertEquals(2, v11.count("SELECT COUNT(*) FROM my_lessons"))
        v11.query("SELECT w.id, w.word, w.meaning, w.example FROM my_words w JOIN my_lessons l ON l.owner = w.owner AND l.id = w.lessonId WHERE l.id <> 'l1' ORDER BY w.position").use { c ->
            assertEquals(2, c.count)
            c.moveToNext()
            assertEquals(listOf("$own", "it's fine", "nghĩa", "It's fine by me."), (0..3).map(c::getString))
            c.moveToNext()
            assertEquals("never studied", c.getString(1))
        }
        assertEquals(1, v11.count("SELECT COUNT(*) FROM my_words WHERE lessonId = 'l1'"))
        assertEquals(1, v11.count("SELECT COUNT(*) FROM vocab_progress WHERE vocabId = $own AND level = 1 AND updatedAt = 5"))
        assertEquals(1, v11.count("SELECT COUNT(*) FROM vocab_progress WHERE vocabId = $word AND level = 1 AND updatedAt = 3"))
        assertEquals(2, v11.count("SELECT COUNT(*) FROM vocab_progress"))
        v11.query("SELECT vocabId FROM vocab_picks ORDER BY addedAt").use { c -> assertEquals(listOf(own, word), List(c.count) { c.moveToNext(); c.getInt(0) }) }
        assertEquals(0, v11.count("SELECT COUNT(*) FROM lesson_session WHERE owner = 'u_a'"))
        assertEquals(1, v11.count("SELECT COUNT(*) FROM lesson_session WHERE owner = 'u_b'"))
    }

    // việc 90, AC-22: thẻ đọc về từ máy chủ sau khi máy này đã chuyển
    @Test fun cardsFromTheServerDoNotBringBackDeletedWords() = runTest {
        val dao = db.user()
        val schedule = com.example.studyheros.domain.SavedSchedule(com.example.studyheros.domain.SpacedRepetition.Schedule(1, java.time.LocalDate.of(2026, 12, 28)), 5)
        fun card(id: String) = com.example.studyheros.domain.OldCard(id, id, "nghĩa", "", schedule)
        db.content().setMeta(MetaEntity("old_cards_u_a", "own-a,chunk-w1"))
        db.withTransaction { com.example.studyheros.data.local.OldCardImport.import(db, "u_a", listOf(card("own-a"), card("own-new"), card("chunk-w1"), card("chunk-w2"))) }
        assertEquals(listOf("own-new"), dao.myWords("u_a").map { it.word })
        assertEquals("Từ trong Sổ tay cũ", dao.myLessons("u_a").single().title)
        assertEquals(
            listOf("own-a", "own-new", "chunk-w1", "chunk-w2").map(com.example.studyheros.domain.OldNotebook::wordId).toSet(),
            dao.vocabProgress("u_a").map { it.vocabId }.toSet(),
        )
        assertTrue(dao.vocabProgress("u_a").all { it.level == 1 && it.updatedAt == 5L })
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
            com.example.studyheros.domain.LessonRun().finishGame(0, true, 100).finishGame(1, false, 73)
                .answered("w1", com.example.studyheros.domain.Recall.FORGOT).answered("w2", com.example.studyheros.domain.Recall.SHAKY),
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
