package com.example.studyheros.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Query("DELETE FROM vocab_picks WHERE owner = :owner AND vocabId = :id") suspend fun deleteVocabPick(owner: String, id: Int)

    // ---- bài học tự tạo
    @Query("SELECT * FROM my_lessons WHERE owner = :owner ORDER BY updatedAt DESC, id")
    suspend fun myLessons(owner: String): List<MyLessonEntity>

    @Query("SELECT * FROM my_words WHERE owner = :owner ORDER BY lessonId, position")
    suspend fun myWords(owner: String): List<MyWordEntity>

    @Upsert suspend fun upsertMyLesson(l: MyLessonEntity)

    @Upsert suspend fun upsertMyWords(items: List<MyWordEntity>)

    /** Ghi câu cho một từ chưa có câu; từ đã xoá, đã đổi hoặc đã có câu thì không ghi. */
    @Query("UPDATE my_words SET example = :example, exampleVi = :exampleVi WHERE owner = :owner AND id = :id AND word = :word AND example = ''")
    suspend fun setMyWordExample(owner: String, id: Int, word: String, example: String, exampleVi: String)

    @Query("DELETE FROM vocab_picks WHERE owner = :owner AND vocabId IN (SELECT id FROM my_words WHERE owner = :owner AND lessonId = :lessonId AND id NOT IN (:keep))")
    suspend fun deletePicksOfMyWords(owner: String, lessonId: String, keep: List<Int>)

    @Query("DELETE FROM my_words WHERE owner = :owner AND lessonId = :lessonId AND id NOT IN (:keep)")
    suspend fun deleteMyWords(owner: String, lessonId: String, keep: List<Int>)

    @Query("DELETE FROM my_lessons WHERE owner = :owner AND id = :id") suspend fun deleteMyLessonRow(owner: String, id: String)

    /** Lưu bài cùng các từ; từ không còn trong bài thì xoá, kể cả khỏi danh sách tự chọn để ôn. */
    @Transaction
    suspend fun saveMyLesson(l: MyLessonEntity, words: List<MyWordEntity>) {
        val keep = words.map { it.id }
        deletePicksOfMyWords(l.owner, l.id, keep)
        deleteMyWords(l.owner, l.id, keep)
        upsertMyLesson(l)
        upsertMyWords(words)
    }

    @Transaction
    suspend fun deleteMyLesson(owner: String, id: String) {
        deletePicksOfMyWords(owner, id, emptyList())
        deleteMyWords(owner, id, emptyList())
        deleteMyLessonRow(owner, id)
    }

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
    @Query("DELETE FROM my_lessons WHERE owner = :owner") suspend fun clearMyLessons(owner: String)
    @Query("DELETE FROM my_words WHERE owner = :owner") suspend fun clearMyWords(owner: String)
    @Query("DELETE FROM progress WHERE owner = :owner") suspend fun clearProgress(owner: String)
    @Query("DELETE FROM day_xp WHERE owner = :owner") suspend fun clearDayXp(owner: String)
}
