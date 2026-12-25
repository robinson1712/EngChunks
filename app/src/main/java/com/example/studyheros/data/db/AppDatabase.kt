package com.example.studyheros.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Database SQLite của app (qua Room), nằm trong bộ nhớ riêng của app trên máy.
 * Bảng nội dung: chủ đề, câu hỏi, cụm, bộ từ vựng. Schema mỗi phiên bản xuất ra thư mục app/schemas.
 */
@Database(
    entities = [TopicEntity::class, QuestionEntity::class, ChunkEntity::class, VocabEntity::class, MetaEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun content(): ContentDao

    abstract fun vocab(): VocabDao

    companion object {
        const val NAME = "engchunks.db"

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).build().also { instance = it }
        }
    }
}
