package com.example.studyheros.data.local.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.studyheros.data.local.WaitingLessons
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry

/**
 * Bài học tự tạo chuyển lên Firestore (việc 102): mỗi bài của tài khoản đã đăng nhập (owner khác "guest") thành một bài chờ trong meta
 * ([com.example.studyheros.data.local.WaitingLessons]), từ theo position, rồi bỏ bảng my_words và my_lessons. Bài của khách bỏ luôn vì
 * vốn bị xoá mỗi lần mở app. Chỉ dùng SQL thuần: lúc này chưa mở được DAO.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val words = db.rows("SELECT owner, lessonId, id, word, meaning, example, exampleVi FROM my_words ORDER BY position") { c ->
            (c.getString(0) to c.getString(1)) to
                VocabEntry(c.getInt(2), c.getString(3), c.getString(4), example = c.getString(5), exampleVi = c.getString(6))
        }.groupBy({ it.first }, { it.second })
        db.rows("SELECT owner, id, title, updatedAt FROM my_lessons WHERE owner != ?", AccountScope.GUEST_SUFFIX) { c ->
            val owner = c.getString(0)
            val id = c.getString(1)
            owner to MyLesson(id, c.getString(2), words[owner to id].orEmpty(), c.getLong(3))
        }.forEach { (owner, l) ->
            db.execSQL(
                "INSERT OR REPLACE INTO meta (`key`, value) VALUES (?, ?)",
                arrayOf<Any?>(WaitingLessons.key(owner, l.id), WaitingLessons.encode(l)),
            )
        }
        db.execSQL("DROP TABLE my_words")
        db.execSQL("DROP TABLE my_lessons")
    }
}
