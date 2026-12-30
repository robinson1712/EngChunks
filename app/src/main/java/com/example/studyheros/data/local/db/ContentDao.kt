package com.example.studyheros.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.studyheros.domain.model.LessonStatus

@Dao
interface ContentDao {
    @Query("SELECT * FROM topics ORDER BY sortOrder")
    suspend fun topics(): List<TopicEntity>

    @Query("SELECT * FROM questions ORDER BY topicId, sortOrder, id")
    suspend fun questions(): List<QuestionEntity>

    @Query("SELECT * FROM chunks")
    suspend fun chunks(): List<ChunkEntity>

    @Query("SELECT COUNT(*) FROM questions WHERE status = :status")
    suspend fun countByStatus(status: LessonStatus): Int

    /** Nạp dữ liệu mẫu: chỉ thêm dòng chưa có, không ghi đè bài admin đã sửa. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTopicsIfMissing(items: List<TopicEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestionsIfMissing(items: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChunksIfMissing(items: List<ChunkEntity>)

    @Query("UPDATE questions SET text = :text WHERE id = :id AND (text LIKE '%?' OR text LIKE 'Tell me about%')")
    suspend fun renameAskedQuestion(id: String, text: String)

    /** Đổi tên bài mẫu còn ở dạng câu hỏi (bản cũ) sang câu khẳng định; bài admin đã đặt tên khẳng định khác thì giữ. */
    @Transaction
    suspend fun renameAskedQuestions(items: List<QuestionEntity>) = items.forEach { renameAskedQuestion(it.id, it.text) }

    @Upsert suspend fun upsertTopics(items: List<TopicEntity>)

    @Upsert suspend fun upsertQuestions(items: List<QuestionEntity>)

    @Upsert suspend fun upsertChunks(items: List<ChunkEntity>)

    @Query("UPDATE questions SET status = :status, updatedAt = :at WHERE id = :id")
    suspend fun setQuestionStatus(id: String, status: LessonStatus, at: Long)

    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestion(id: String)

    @Query("SELECT value FROM meta WHERE `key` = :key")
    suspend fun meta(key: String): String?

    @Upsert suspend fun setMeta(m: MetaEntity)

    @Query("UPDATE topics SET status = :status WHERE id = :id")
    suspend fun setTopicStatus(id: String, status: LessonStatus)

    @Query("UPDATE questions SET status = :status WHERE id = :id")
    suspend fun setQuestionStatusOnly(id: String, status: LessonStatus)

    /** Ghi kết quả gộp nội dung từ máy chủ trong một giao dịch (không nửa vời nếu app bị tắt giữa chừng). */
    @Transaction
    suspend fun applyRemote(
        topics: List<TopicEntity>, questions: List<QuestionEntity>, chunks: List<ChunkEntity>,
        hideTopicIds: List<String>, hideQuestionIds: List<String>, meta: List<MetaEntity>,
    ) {
        upsertTopics(topics)
        upsertChunks(chunks)
        upsertQuestions(questions)
        hideTopicIds.forEach { setTopicStatus(it, LessonStatus.HIDDEN) }
        hideQuestionIds.forEach { setQuestionStatusOnly(it, LessonStatus.HIDDEN) }
        meta.forEach { setMeta(it) }
    }

    /** Lưu một câu hỏi cùng các cụm của nó trong một giao dịch. */
    @Transaction
    suspend fun saveQuestion(q: QuestionEntity, chunks: List<ChunkEntity>) {
        upsertChunks(chunks)
        upsertQuestions(listOf(q))
    }
}

@Dao
interface VocabDao {
    @Query("SELECT COUNT(*) FROM vocab")
    fun count(): Int

    @Query("SELECT * FROM vocab ORDER BY id")
    fun all(): List<VocabEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertAll(items: List<VocabEntity>)

    @Query("DELETE FROM vocab")
    fun clear()

    @Query("SELECT value FROM meta WHERE `key` = :key")
    fun meta(key: String): String?

    @Upsert fun setMeta(m: MetaEntity)

    /** Thay cả bộ từ và ghi phiên bản trong một giao dịch: hỏng giữa chừng thì không mất bộ cũ. */
    @Transaction
    fun replaceAll(items: List<VocabEntity>, versionKey: String, version: Int) {
        clear()
        insertAll(items)
        setMeta(MetaEntity(versionKey, version.toString()))
    }
}
