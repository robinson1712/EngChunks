package com.example.studyheros.data.local

import android.content.Context
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.MyLessonEntity
import com.example.studyheros.data.local.db.MyWordEntity
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry

/** Bài học tự tạo của tài khoản hiện tại (bảng my_lessons, my_words). Chỉ lưu trên máy này. */
class MyLessonStore(context: Context) {
    private val dao = AppDatabase.get(context).user()
    private val owner = AccountStorage.owner(context)

    /** Mọi bài, bài mới tạo trước. */
    suspend fun all(): List<MyLesson> {
        val words = dao.myWords(owner).groupBy { it.lessonId }
        return dao.myLessons(owner).map { l -> MyLesson(l.id, l.title, words[l.id].orEmpty().map(::toEntry)) }
    }

    suspend fun words(): List<VocabEntry> = dao.myWords(owner).map(::toEntry)

    suspend fun get(id: String): MyLesson? = all().firstOrNull { it.id == id }

    suspend fun save(l: MyLesson) = dao.saveMyLesson(
        MyLessonEntity(owner, l.id, l.title, System.currentTimeMillis()),
        l.words.mapIndexed { i, w -> MyWordEntity(owner, w.id, l.id, i, w.word, w.meaning) },
    )

    suspend fun delete(id: String) = dao.deleteMyLesson(owner, id)

    private fun toEntry(w: MyWordEntity) = VocabEntry(w.id, w.word, w.meaning)
}
