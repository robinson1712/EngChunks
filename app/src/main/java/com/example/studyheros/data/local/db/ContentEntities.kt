package com.example.studyheros.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.domain.VocabEntry

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val name: String,
    val emoji: String,
    val sortOrder: Int,
    val status: LessonStatus,
    val updatedAt: Long,
) {
    fun toModel() = Topic(id, name, emoji, sortOrder, status, updatedAt)

    companion object {
        fun of(t: Topic) = TopicEntity(t.id, t.name, t.emoji, t.order, t.status, t.updatedAt)
    }
}

@Entity(tableName = "questions", indices = [Index("topicId"), Index("status")])
data class QuestionEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val text: String,
    val chunkIds: List<String>,
    val status: LessonStatus,
    val sortOrder: Int,
    val hint: String,
    val sampleAnswer: String,
    val updatedAt: Long,
) {
    fun toModel() = Question(id, topicId, text, chunkIds, status, sortOrder, hint, sampleAnswer, updatedAt)

    companion object {
        fun of(q: Question) = QuestionEntity(q.id, q.topicId, q.text, q.chunkIds, q.status, q.order, q.hint, q.sampleAnswer, q.updatedAt)
    }
}

@Entity(tableName = "chunks", indices = [Index("topicId")])
data class ChunkEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val text: String,
    val meaning: String,
    val example: String,
    val variants: List<String>,
    val exampleVi: String,
    val updatedAt: Long,
) {
    fun toModel() = Chunk(id, topicId, text, meaning, example, variants, exampleVi, updatedAt)

    companion object {
        fun of(c: Chunk) = ChunkEntity(c.id, c.topicId, c.text, c.meaning, c.example, c.variants, c.exampleVi, c.updatedAt)
    }
}

/** Một từ trong bộ từ vựng TDict; [id] là số dòng trong vocab.tsv. */
@Entity(tableName = "vocab", indices = [Index("word")])
data class VocabEntity(
    @PrimaryKey val id: Int,
    val word: String,
    val pos: String,
    val ipa: String,
    val meaning: String,
) {
    fun toModel() = VocabEntry(id, word, pos, ipa, meaning)

    companion object {
        fun of(e: VocabEntry) = VocabEntity(e.id, e.word, e.pos, e.ipa, e.meaning)
    }
}

/** Cặp khoá/giá trị của database, ví dụ phiên bản dữ liệu mẫu đã nạp. */
@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val key: String, val value: String)
