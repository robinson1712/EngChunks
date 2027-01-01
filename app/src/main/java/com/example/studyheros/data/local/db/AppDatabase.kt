package com.example.studyheros.data.local.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.studyheros.domain.VocabIds

/**
 * Database SQLite của app (qua Room), nằm trong bộ nhớ riêng của app trên máy.
 * - Nội dung: chủ đề, câu hỏi, cụm (v1).
 * - Dữ liệu người học theo tài khoản: thẻ từ, lịch sử lượt học, tiến độ từ vựng, streak/XP, XP từng ngày (v2).
 * - Lượt học đang dở theo tài khoản (v3).
 * - Từ vựng tự chọn để ôn theo tài khoản (v4).
 * - Bộ thẻ tự tạo theo tài khoản (v5).
 * - Bài học tự tạo theo tài khoản, bỏ bộ từ vựng riêng (v6): Flash card dùng cụm của các chủ đề.
 * - Bỏ bộ thẻ tự tạo (v7), chỉ còn bài học tự tạo; thẻ của các bộ cũ khi đó nằm chung bảng cards.
 * - Câu ví dụ cho từ của bài học tự tạo (v8).
 * - Số lần sai và lúc sai gần nhất của thẻ Sổ tay và tiến độ từ vựng (v9).
 * - Ngày bắt đầu mức của lịch ôn và kết quả từng cụm của lượt học đang dở (v10).
 * - Bỏ Sổ tay (v11): lịch ôn chuyển vào tiến độ từ vựng, thẻ tự thêm thành bài học tự tạo ([MIGRATION_10_11]).
 * - Bài học tự tạo chuyển lên Firestore (v12): bỏ bảng của chúng, bài chưa gửi chờ trong meta ([MIGRATION_11_12]).
 * Schema mỗi phiên bản xuất ra thư mục app/schemas; nâng phiên bản bằng migration để không mất dữ liệu.
 */
@Database(
    entities = [
        TopicEntity::class, QuestionEntity::class, ChunkEntity::class, MetaEntity::class,
        SessionResultEntity::class, VocabProgressEntity::class, ProgressEntity::class, DayXpEntity::class,
        LessonSessionEntity::class, VocabPickEntity::class,
    ],
    version = 12,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5),
        AutoMigration(from = 6, to = 7, spec = AppDatabase.DropDecks::class), AutoMigration(from = 7, to = 8),
        AutoMigration(from = 8, to = 9), AutoMigration(from = 9, to = 10),
    ],
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun content(): ContentDao

    abstract fun user(): UserDao

    @DeleteTable(tableName = "decks")
    class DropDecks : AutoMigrationSpec

    companion object {
        const val NAME = "engchunks.db"

        /**
         * Bỏ bộ từ vựng cũ và thêm bài học tự tạo. Từng có hai bản v5 khác nhau: một bản thêm bộ thẻ, một bản thêm bài học và đã
         * bỏ bộ từ, nên mỗi bước phải chạy được cả khi bảng đã có hoặc đã mất. Từ tự chọn thuộc bộ từ cũ (id dưới 2^30) xoá theo.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS vocab")
                db.execSQL("DELETE FROM vocab_picks WHERE vocabId < ${VocabIds.FIRST}")
                db.execSQL("DELETE FROM meta WHERE `key` = 'vocab_version'")
                db.execSQL("CREATE TABLE IF NOT EXISTS `decks` (`owner` TEXT NOT NULL, `id` TEXT NOT NULL, `name` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `deleted` INTEGER NOT NULL, PRIMARY KEY(`owner`, `id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `my_lessons` (`owner` TEXT NOT NULL, `id` TEXT NOT NULL, `title` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`owner`, `id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `my_words` (`owner` TEXT NOT NULL, `id` INTEGER NOT NULL, `lessonId` TEXT NOT NULL, `position` INTEGER NOT NULL, `word` TEXT NOT NULL, `meaning` TEXT NOT NULL, PRIMARY KEY(`owner`, `id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_my_words_owner_lessonId` ON `my_words` (`owner`, `lessonId`)")
            }
        }

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, NAME).addMigrations(MIGRATION_5_6, MIGRATION_10_11, MIGRATION_11_12).build().also { instance = it }
        }
    }
}
