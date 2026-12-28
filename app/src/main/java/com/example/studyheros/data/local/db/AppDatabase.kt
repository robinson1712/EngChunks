package com.example.studyheros.data.local.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Database SQLite của app (qua Room), nằm trong bộ nhớ riêng của app trên máy.
 * - Nội dung: chủ đề, câu hỏi, cụm, bộ từ vựng (v1).
 * - Dữ liệu người học theo tài khoản: sổ tay, lịch sử lượt học, tiến độ từ vựng, streak/XP, XP từng ngày (v2).
 * - Lượt học đang dở theo tài khoản (v3).
 * - Từ vựng tự chọn để ôn theo tài khoản (v4).
 * - Bộ thẻ tự tạo theo tài khoản (v5).
 * Schema mỗi phiên bản xuất ra thư mục app/schemas; nâng phiên bản bằng migration để không mất dữ liệu.
 */
@Database(
    entities = [
        TopicEntity::class, QuestionEntity::class, ChunkEntity::class, VocabEntity::class, MetaEntity::class,
        CardEntity::class, SessionResultEntity::class, VocabProgressEntity::class, ProgressEntity::class, DayXpEntity::class,
        LessonSessionEntity::class, VocabPickEntity::class, DeckEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun content(): ContentDao

    abstract fun vocab(): VocabDao

    abstract fun user(): UserDao

    companion object {
        const val NAME = "engchunks.db"

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).build().also { instance = it }
        }
    }
}
