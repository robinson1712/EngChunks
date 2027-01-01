package com.example.studyheros.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Đọc ghi dữ liệu học tập; mọi câu lệnh lọc theo owner để tài khoản này không thấy dữ liệu của tài khoản khác. */
@Dao
interface UserDao {
    // ---- lịch sử lượt học
    @Query("SELECT * FROM session_results WHERE owner = :owner ORDER BY createdAt")
    suspend fun results(owner: String): List<SessionResultEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertResults(items: List<SessionResultEntity>)

    // ---- tiến độ từ vựng
    @Query("SELECT * FROM vocab_progress WHERE owner = :owner")
    suspend fun vocabProgress(owner: String): List<VocabProgressEntity>

    @Query("SELECT * FROM vocab_progress WHERE owner = :owner")
    fun observeVocabProgress(owner: String): Flow<List<VocabProgressEntity>>

    @Query("SELECT * FROM vocab_progress WHERE owner = :owner AND vocabId = :id")
    suspend fun vocabProgressOf(owner: String, id: Int): VocabProgressEntity?

    @Upsert suspend fun upsertVocabProgress(items: List<VocabProgressEntity>)

    // ---- từ tự chọn để ôn
    @Query("SELECT vocabId FROM vocab_picks WHERE owner = :owner ORDER BY addedAt, vocabId")
    suspend fun vocabPicks(owner: String): List<Int>

    @Query("SELECT vocabId FROM vocab_picks WHERE owner = :owner ORDER BY addedAt, vocabId")
    fun observeVocabPicks(owner: String): Flow<List<Int>>

    @Upsert suspend fun upsertVocabPick(p: VocabPickEntity)

    @Query("DELETE FROM vocab_picks WHERE owner = :owner AND vocabId IN (:ids)") suspend fun deleteVocabPicks(owner: String, ids: List<Int>)

    // ---- streak, XP
    @Query("SELECT * FROM progress WHERE owner = :owner")
    suspend fun progress(owner: String): ProgressEntity?

    @Query("SELECT * FROM progress WHERE owner = :owner")
    fun observeProgress(owner: String): Flow<ProgressEntity?>

    @Upsert suspend fun upsertProgress(p: ProgressEntity)

    @Query("SELECT * FROM day_xp WHERE owner = :owner ORDER BY date")
    suspend fun dayXp(owner: String): List<DayXpEntity>

    @Query("SELECT * FROM day_xp WHERE owner = :owner ORDER BY date")
    fun observeDayXp(owner: String): Flow<List<DayXpEntity>>

    @Upsert suspend fun upsertDayXp(items: List<DayXpEntity>)

    // ---- lượt học đang dở
    @Query("SELECT * FROM lesson_session WHERE owner = :owner")
    suspend fun lessonSession(owner: String): LessonSessionEntity?

    @Query("SELECT * FROM lesson_session WHERE owner = :owner")
    fun observeLessonSession(owner: String): Flow<LessonSessionEntity?>

    @Upsert suspend fun upsertLessonSession(s: LessonSessionEntity)

    @Query("UPDATE lesson_session SET inLesson = :inLesson WHERE owner = :owner")
    suspend fun setInLesson(owner: String, inLesson: Boolean)

    @Query("DELETE FROM lesson_session WHERE owner = :owner") suspend fun clearLessonSession(owner: String)

    // ---- khách: xoá mỗi lần mở app
    @Query("DELETE FROM session_results WHERE owner = :owner") suspend fun clearResults(owner: String)
    @Query("DELETE FROM vocab_progress WHERE owner = :owner") suspend fun clearVocabProgress(owner: String)
    @Query("DELETE FROM vocab_picks WHERE owner = :owner") suspend fun clearVocabPicks(owner: String)
    @Query("DELETE FROM progress WHERE owner = :owner") suspend fun clearProgress(owner: String)
    @Query("DELETE FROM day_xp WHERE owner = :owner") suspend fun clearDayXp(owner: String)
}
