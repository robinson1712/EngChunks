package com.example.studyheros.data.local.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Dữ liệu học tập của từng tài khoản. Cột owner là "u_<uid>" khi đã đăng nhập hoặc "guest" cho khách
 * (xem AccountScope.owner); ngày lưu dạng chuỗi ISO "yyyy-MM-dd" nên so sánh chuỗi cũng đúng thứ tự ngày.
 */

/** Thẻ sổ tay kèm lịch ôn. [deleted] = đã xoá (giữ lại để đồng bộ việc xoá sang máy khác). */
@Entity(tableName = "cards", primaryKeys = ["owner", "id"], indices = [Index("owner", "nextReview")])
data class CardEntity(
    val owner: String,
    val id: String,
    val text: String,
    val meaning: String,
    val topicId: String,
    val example: String,
    val level: Int,
    val nextReview: String,
    val mastered: Boolean,
    val updatedAt: Long,
    val deleted: Boolean = false,
    /** Số lần sai chưa gỡ và lần sai gần nhất (ISO, giờ Việt Nam). Chỉ lưu trên máy này: Security Rules chưa cho gửi hai trường này. */
    @ColumnInfo(defaultValue = "0") val lapses: Int = 0,
    val lapsedAt: String? = null,
)

/** Một lượt học đã xong. [gameResults]/[scores] lưu dạng "1,0,1" và "100,-1,87" (-1 = bỏ qua). */
@Entity(tableName = "session_results", indices = [Index("owner", "date")])
data class SessionResultEntity(
    @PrimaryKey val id: String,
    val owner: String,
    val questionId: String,
    val transcript: String,
    val usedChunkIds: List<String>,
    val gameResults: String,
    val xp: Int,
    val date: String,
    val scores: String,
    val createdAt: Long,
)

/** Tiến độ ôn của một từ vựng. */
@Entity(tableName = "vocab_progress", primaryKeys = ["owner", "vocabId"])
data class VocabProgressEntity(
    val owner: String,
    val vocabId: Int,
    val level: Int,
    val nextReview: String,
    val mastered: Boolean,
    val updatedAt: Long,
    /** Như [CardEntity.lapses] và [CardEntity.lapsedAt]. */
    @ColumnInfo(defaultValue = "0") val lapses: Int = 0,
    val lapsedAt: String? = null,
)

/** Từ vựng người học tự chọn để ôn (nhánh "Từ bạn chọn" và màn hình khoá). Chỉ lưu trên máy này, không đồng bộ. */
@Entity(tableName = "vocab_picks", primaryKeys = ["owner", "vocabId"])
data class VocabPickEntity(val owner: String, val vocabId: Int, val addedAt: Long)

/** Bài học người học tự tạo trong phần Flash card. Chỉ lưu trên máy này, không đồng bộ. */
@Entity(tableName = "my_lessons", primaryKeys = ["owner", "id"])
data class MyLessonEntity(val owner: String, val id: String, val title: String, val updatedAt: Long)

/** Một từ của bài học tự tạo; [id] cũng là khoá tiến độ ôn trong vocab_progress. */
@Entity(tableName = "my_words", primaryKeys = ["owner", "id"], indices = [Index("owner", "lessonId")])
data class MyWordEntity(
    val owner: String,
    val id: Int,
    val lessonId: String,
    val position: Int,
    val word: String,
    val meaning: String,
    /** Câu ví dụ và nghĩa câu cho Ôn luyện toàn diện; trống = chưa có câu (mọi từ thêm trước v8). */
    @ColumnInfo(defaultValue = "") val example: String = "",
    @ColumnInfo(defaultValue = "") val exampleVi: String = "",
)

/** Streak và XP của một tài khoản. */
@Entity(tableName = "progress")
data class ProgressEntity(
    @PrimaryKey val owner: String,
    val streak: Int,
    val lastStudy: String?,
    val totalXp: Int,
    val weeklyXp: Int,
    val weekId: String?,
    val bestStreak: Int,
    val updatedAt: Long,
)

/** XP trong một ngày (có dòng = ngày đó có học, kể cả 0 XP), cho lịch học theo tháng. */
@Entity(tableName = "day_xp", primaryKeys = ["owner", "date"])
data class DayXpEntity(val owner: String, val date: String, val xp: Int)

/**
 * Lượt học đang dở (mỗi tài khoản một dòng): câu hỏi, các cụm đã chọn, bước đang làm, kết quả/điểm các bài đã xong
 * và tiến độ trong bài đang làm ([progress], JSON). [inLesson] = app đang ở trong bài lúc bị tắt.
 */
@Entity(tableName = "lesson_session")
data class LessonSessionEntity(
    @PrimaryKey val owner: String,
    val questionId: String,
    val chunkIds: List<String>,
    val step: String,
    val inLesson: Boolean,
    val games: String,
    val scores: String,
    val progress: String,
    val updatedAt: Long,
)
