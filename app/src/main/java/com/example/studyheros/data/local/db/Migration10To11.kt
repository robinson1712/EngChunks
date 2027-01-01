package com.example.studyheros.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.studyheros.data.local.OldCardImport
import com.example.studyheros.data.local.ScheduleStore.Companion.saved
import com.example.studyheros.data.local.ScheduleStore.Companion.toEntity
import com.example.studyheros.domain.OldCard
import com.example.studyheros.domain.OldNotebook
import com.example.studyheros.domain.SavedSchedule
import java.util.UUID

/**
 * Bỏ Sổ tay: chuyển thẻ của từng tài khoản theo [OldNotebook] rồi xoá bảng cards. Viết tay vì id từ tính bằng CRC32, SQL không làm
 * được. Chỉ dùng SQL thuần: lúc này chưa mở được DAO.
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.strings("SELECT DISTINCT owner FROM cards").forEach { move(db, it) }
        db.execSQL("DELETE FROM lesson_session WHERE questionId = ?", arrayOf<Any?>(OldNotebook.QUESTION_ID))
        db.execSQL("DROP TABLE cards")
    }
}

private fun move(db: SupportSQLiteDatabase, owner: String) {
    val cards = db.rows(
        "SELECT id, text, meaning, example, level, nextReview, mastered, lapses, lapsedAt, levelSince, updatedAt FROM cards " +
            "WHERE owner = ? AND deleted = 0 ORDER BY updatedAt DESC",
        owner,
    ) { c ->
        val row = VocabProgressEntity(
            owner, 0, c.getInt(4), c.getString(5), c.getInt(6) != 0, c.getLong(10), c.getInt(7), c.getString(8), c.getString(9),
        )
        OldCard(c.getString(0), c.getString(1), c.getString(2), c.getString(3), schedule(row))
    }
    val progress = db.rows(
        "SELECT vocabId, level, nextReview, mastered, updatedAt, lapses, lapsedAt, levelSince FROM vocab_progress WHERE owner = ?",
        owner,
    ) { c ->
        val row = VocabProgressEntity(
            owner, c.getInt(0), c.getInt(1), c.getString(2), c.getInt(3) != 0, c.getLong(4), c.getInt(5), c.getString(6), c.getString(7),
        )
        row.vocabId to schedule(row)
    }.mapNotNull { (id, saved) -> saved?.let { id to it } }.toMap()
    val ownWords = db.rows("SELECT id FROM my_words WHERE owner = ?", owner) { it.getInt(0) }.toSet()

    val moved = OldNotebook.move(cards, progress, ownWords)
    moved.progress.forEach { (id, saved) ->
        val p = saved.toEntity(owner, id)
        db.execSQL(
            "INSERT OR REPLACE INTO vocab_progress (owner, vocabId, level, nextReview, mastered, updatedAt, lapses, lapsedAt, levelSince) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            arrayOf<Any?>(p.owner, p.vocabId, p.level, p.nextReview, if (p.mastered) 1 else 0, p.updatedAt, p.lapses, p.lapsedAt, p.levelSince),
        )
    }
    val now = System.currentTimeMillis()
    moved.lessons.forEachIndexed { i, words ->
        val lesson = UUID.randomUUID().toString()
        // danh sách bài xếp bài mới trước, nên bài đầu phải có lúc ghi lớn nhất
        db.execSQL(
            "INSERT INTO my_lessons (owner, id, title, updatedAt) VALUES (?, ?, ?, ?)",
            arrayOf<Any?>(owner, lesson, OldNotebook.title(i), now - i),
        )
        words.forEachIndexed { position, w ->
            db.execSQL(
                "INSERT OR REPLACE INTO my_words (owner, id, lessonId, position, word, meaning, example, exampleVi) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(owner, w.id, lesson, position, w.word, w.meaning, w.example, w.exampleVi),
            )
        }
    }
    moved.renamed.forEach { (old, new) ->
        // id mới đã được chọn sẵn thì giữ dòng đó, chỉ bỏ dòng cũ
        db.execSQL("UPDATE OR IGNORE vocab_picks SET vocabId = ? WHERE owner = ? AND vocabId = ?", arrayOf<Any?>(new, owner, old))
        db.execSQL("DELETE FROM vocab_picks WHERE owner = ? AND vocabId = ?", arrayOf<Any?>(owner, old))
    }
    // kể cả thẻ đã xoá: lần đọc thẻ trên máy chủ sau này không được dựng lại chúng thành từ (AC-22)
    val ids = db.strings("SELECT id FROM cards WHERE owner = ?", owner)
    db.execSQL(
        "INSERT OR REPLACE INTO meta (`key`, value) VALUES (?, ?)",
        arrayOf<Any?>(OldCardImport.metaKey(owner), ids.joinToString(",")),
    )
}

/** Lịch trong một dòng cũ; null khi thẻ chưa học lần nào hoặc ngày hỏng, để app vẫn mở được. */
private fun schedule(row: VocabProgressEntity): SavedSchedule? =
    if (row.nextReview == OldNotebook.NEVER) null else runCatching { row.saved() }.getOrNull()

internal fun <T> SupportSQLiteDatabase.rows(sql: String, vararg args: String, read: (android.database.Cursor) -> T): List<T> =
    query(sql, arrayOf<Any?>(*args)).use { c -> buildList { while (c.moveToNext()) add(read(c)) } }

private fun SupportSQLiteDatabase.strings(sql: String, vararg args: String): List<String> = rows(sql, *args) { it.getString(0) }
