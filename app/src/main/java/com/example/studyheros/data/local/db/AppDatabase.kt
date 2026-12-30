package com.example.studyheros.data.local.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Database SQLite của app (qua Room), nằm trong bộ nhớ riêng của app trên máy.
 * - Nội dung: chủ đề, câu hỏi, cụm (v1).
 * - Dữ liệu người học theo tài khoản: sổ tay, lịch sử lượt học, tiến độ từ vựng, streak/XP, XP từng ngày (v2).
 * - Lượt học đang dở theo tài khoản (v3).
 * - Từ vựng tự chọn để ôn theo tài khoản (v4).
 * - Bài học tự tạo theo tài khoản, bỏ bộ từ vựng riêng (v5): Flash card dùng cụm của các chủ đề.
 * Schema mỗi phiên bản xuất ra thư mục app/schemas; nâng phiên bản bằng migration để không mất dữ liệu.
 */
@Database(
    entities = [
        TopicEntity::class, QuestionEntity::class, ChunkEntity::class, MetaEntity::class,
        CardEntity::class, SessionResultEntity::class, VocabProgressEntity::class, ProgressEntity::class, DayXpEntity::class,
        LessonSessionEntity::class, VocabPickEntity::class, MyLessonEntity::class, MyWordEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = AppDatabase.DropVocab::class),
    ],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun content(): ContentDao

    abstract fun user(): UserDao

    /** Bỏ bộ từ vựng cũ; các từ tự chọn để ôn đều thuộc bộ từ đó nên xoá theo. */
    @DeleteTable(tableName = "vocab")
    class DropVocab : AutoMigrationSpec {
        override fun onPostMigrate(db: SupportSQLiteDatabase) {
            db.execSQL("DELETE FROM vocab_picks")
            db.execSQL("DELETE FROM meta WHERE `key` = 'vocab_version'")
        }
    }

    companion object {
        const val NAME = "engchunks.db"

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).build().also { instance = it }
        }
    }
}
