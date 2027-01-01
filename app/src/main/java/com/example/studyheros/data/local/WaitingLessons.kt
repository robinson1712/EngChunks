package com.example.studyheros.data.local

import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.MetaEntity
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/**
 * Bài học tự tạo chưa có trên Firestore: bài nằm trong Room của bản cũ ([com.example.studyheros.data.local.db.MIGRATION_11_12]) và bài
 * dựng từ thẻ Sổ tay cũ ([OldCardImport]). Migration chạy khi chưa biết ai đăng nhập và có mạng hay không, nên bài phải chờ ở đây,
 * mỗi bài một dòng JSON trong bảng meta, tới khi máy chủ xác nhận đã nhận.
 *
 * Bài mới thì MyLessonRepository ghi thẳng lên Firestore, chỉ về đây khi máy chủ từ chối (ví dụ chưa đưa Security Rules mới lên).
 */
// AI GỌI: MIGRATION_11_12 (chỉ mượn key, encode), OldCardImport (thêm), MyLessonRepository (đọc, sửa, xoá, giữ bài bị từ chối), UserSync (gửi rồi xoá)
// ĐỌC/GHI: bảng meta, khoá "my_lesson_<owner>_<id bài>"
internal object WaitingLessons {
    /** Khoá của một bài; mỗi bài một dòng vì một dòng SQLite quá 2 MB thì không đọc được. */
    fun key(owner: String, lessonId: String): String = prefix(owner) + lessonId

    /** JSON của bài, đủ id, tên, updatedAt và các từ theo thứ tự. */
    fun encode(l: MyLesson): String {
        val words = JSONArray()
        l.words.forEach {
            words.put(
                JSONObject().put("id", it.id).put("word", it.word).put("meaning", it.meaning)
                    .put("example", it.example).put("exampleVi", it.exampleVi),
            )
        }
        return JSONObject().put("id", l.id).put("title", l.title).put("updatedAt", l.updatedAt).put("words", words).toString()
    }

    /** null nếu JSON hỏng. */
    fun decode(json: String): MyLesson? = runCatching {
        val o = JSONObject(json)
        val words = o.getJSONArray("words")
        MyLesson(
            o.getString("id"), o.getString("title"),
            (0 until words.length()).map { i ->
                val w = words.getJSONObject(i)
                VocabEntry(w.getInt("id"), w.getString("word"), w.getString("meaning"), example = w.getString("example"), exampleVi = w.getString("exampleVi"))
            },
            o.getLong("updatedAt"),
        )
    }.getOrNull()

    /** Các bài chờ của [owner], không theo thứ tự nào. */
    suspend fun all(db: AppDatabase, owner: String): List<MyLesson> =
        db.content().metaStartingWith(prefix(owner)).mapNotNull(::decode)

    /** Như [all], phát lại khi bảng meta đổi. Không gọi trong transaction. */
    fun observe(db: AppDatabase, owner: String): Flow<List<MyLesson>> =
        db.content().observeMetaStartingWith(prefix(owner)).map { rows -> rows.mapNotNull(::decode) }

    suspend fun add(db: AppDatabase, owner: String, lessons: List<MyLesson>): Unit =
        lessons.forEach { db.content().setMeta(MetaEntity(key(owner, it.id), encode(it))) }

    suspend fun remove(db: AppDatabase, owner: String, lessonId: String): Unit = db.content().deleteMeta(key(owner, lessonId))

    private fun prefix(owner: String) = "my_lesson_${owner}_"
}
