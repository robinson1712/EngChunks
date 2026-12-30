package com.example.studyheros.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    // ---- sổ tay
    @Query("SELECT * FROM cards WHERE owner = :owner AND deleted = 0 ORDER BY updatedAt DESC")
    fun observeCards(owner: String): Flow<List<CardEntity>>

    @Query("SELECT * FROM cards WHERE owner = :owner AND deleted = 0 ORDER BY updatedAt DESC")
    suspend fun cards(owner: String): List<CardEntity>

    /** Thẻ đến hạn ôn: chưa thuộc và ngày ôn không sau [today]. */
    @Query("SELECT * FROM cards WHERE owner = :owner AND deleted = 0 AND mastered = 0 AND nextReview <= :today ORDER BY nextReview, id")
    suspend fun dueCards(owner: String, today: String): List<CardEntity>

    @Query("SELECT id FROM cards WHERE owner = :owner AND deleted = 0 AND mastered = 0 AND nextReview <= :today ORDER BY nextReview, id")
    fun observeDueIds(owner: String, today: String): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM cards WHERE owner = :owner AND id = :id AND deleted = 0)")
    fun observeHasCard(owner: String, id: String): Flow<Boolean>

    /** Mọi thẻ kể cả đã xoá (để đồng bộ việc xoá). */
    @Query("SELECT * FROM cards WHERE owner = :owner")
    suspend fun cardsWithDeleted(owner: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE owner = :owner AND id = :id")
    suspend fun card(owner: String, id: String): CardEntity?

    @Upsert suspend fun upsertCards(items: List<CardEntity>)

    @Query("UPDATE cards SET deleted = 1, updatedAt = :at WHERE owner = :owner AND id = :id")
    suspend fun markCardDeleted(owner: String, id: String, at: Long)

    // ---- bộ thẻ tự tạo
    @Query("SELECT * FROM decks WHERE owner = :owner AND deleted = 0 ORDER BY name COLLATE NOCASE, id")
    fun observeDecks(owner: String): Flow<List<DeckEntity>>

    @Query("SELECT * FROM decks WHERE owner = :owner AND id = :id AND deleted = 0")
    fun observeDeck(owner: String, id: String): Flow<DeckEntity?>

    @Query("SELECT * FROM decks WHERE owner = :owner")
    suspend fun decksWithDeleted(owner: String): List<DeckEntity>

    @Upsert suspend fun upsertDecks(items: List<DeckEntity>)

    @Query("UPDATE decks SET name = :name, updatedAt = :at WHERE owner = :owner AND id = :id AND deleted = 0")
    suspend fun renameDeck(owner: String, id: String, name: String, at: Long)

    @Query("UPDATE decks SET deleted = 1, updatedAt = :at WHERE owner = :owner AND id = :id")
    suspend fun markDeckDeleted(owner: String, id: String, at: Long)

    @Query("UPDATE cards SET deleted = 1, updatedAt = :at WHERE owner = :owner AND topicId = :deckId AND deleted = 0")
    suspend fun markDeckCardsDeleted(owner: String, deckId: String, at: Long)

    @Query("SELECT * FROM cards WHERE owner = :owner AND topicId = :topicId AND deleted = 0 ORDER BY rowid")
    suspend fun cardsIn(owner: String, topicId: String): List<CardEntity>

    @Query("SELECT * FROM cards WHERE owner = :owner AND topicId = :topicId AND deleted = 0 ORDER BY rowid")
    fun observeCardsIn(owner: String, topicId: String): Flow<List<CardEntity>>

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
    @Query("DELETE FROM cards WHERE owner = :owner") suspend fun clearCards(owner: String)
    @Query("DELETE FROM session_results WHERE owner = :owner") suspend fun clearResults(owner: String)
    @Query("DELETE FROM vocab_progress WHERE owner = :owner") suspend fun clearVocabProgress(owner: String)
    @Query("DELETE FROM vocab_picks WHERE owner = :owner") suspend fun clearVocabPicks(owner: String)
    @Query("DELETE FROM my_lessons WHERE owner = :owner") suspend fun clearMyLessons(owner: String)
    @Query("DELETE FROM my_words WHERE owner = :owner") suspend fun clearMyWords(owner: String)
    @Query("DELETE FROM progress WHERE owner = :owner") suspend fun clearProgress(owner: String)
    @Query("DELETE FROM day_xp WHERE owner = :owner") suspend fun clearDayXp(owner: String)
    @Query("DELETE FROM decks WHERE owner = :owner") suspend fun clearDecks(owner: String)
}
