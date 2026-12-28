package com.example.studyheros.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.CardEntity
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import com.example.studyheros.domain.model.Chunk

/** Thẻ sổ tay của tài khoản hiện tại (bảng cards). Xoá là đánh dấu [CardEntity.deleted] để đồng bộ được việc xoá. */
class CardStore(context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.user()
    private val owner = AccountStorage.owner(context)

    fun observe(): Flow<List<Flashcard>> = dao.observeCards(owner).map { l -> l.map(::toCard) }

    suspend fun all(): List<Flashcard> = dao.cards(owner).map(::toCard)

    /** Thẻ đến hạn ôn hôm nay, truy vấn thẳng trong database. */
    suspend fun due(today: LocalDate): List<Flashcard> = dao.dueCards(owner, today.toString()).map(::toCard)

    fun observeDueIds(today: LocalDate): Flow<Set<String>> = dao.observeDueIds(owner, today.toString()).map { it.toSet() }

    fun observeHas(id: String): Flow<Boolean> = dao.observeHasCard(owner, id)

    suspend fun upsert(card: Flashcard) = dao.upsertCards(listOf(toEntity(card)))

    suspend fun delete(id: String) = dao.markCardDeleted(owner, id, System.currentTimeMillis())

    /** Ghi nhiều thẻ một lần (nhập danh sách). */
    suspend fun upsertAll(cards: List<Flashcard>) = dao.upsertCards(cards.map(::toEntity))

    /**
     * Chấm một thẻ theo lịch đang lưu (không theo bản chụp của phiên học), trả về lịch trước khi chấm;
     * null = thẻ không còn, không ghi để thẻ đã xoá không sống lại.
     */
    suspend fun review(id: String, remembered: Boolean, today: LocalDate): SpacedRepetition.Schedule? = db.withTransaction {
        val card = dao.card(owner, id)?.takeUnless { it.deleted }?.let(::toCard) ?: return@withTransaction null
        val next = SpacedRepetition.practice(card.schedule, remembered, today)
        // lịch không đổi thì không tăng updatedAt, tránh đè bản sửa mới hơn từ máy khác khi đồng bộ
        if (next != card.schedule) upsert(card.copy(schedule = next))
        card.schedule
    }

    /** Thêm cụm vừa học vào sổ tay nếu chưa có (thẻ đã xoá thì thêm lại). */
    suspend fun addChunks(chunks: List<Chunk>, today: LocalDate) = db.withTransaction {
        val fresh = chunks.map { Notebook.fromChunk(it, today) }.filter { c -> dao.card(owner, c.id)?.deleted != false }
        dao.upsertCards(fresh.map(::toEntity))
    }

    /** Lưu từ vựng vào sổ tay nếu chưa có, có rồi thì bỏ ra; trả về true nếu sau đó từ đang có trong sổ tay. */
    suspend fun toggleVocab(e: VocabEntry, today: LocalDate): Boolean = db.withTransaction {
        val id = Notebook.vocabId(e)
        if (dao.card(owner, id)?.deleted == false) { delete(id); false } else { upsert(Notebook.fromVocab(e, today)); true }
    }

    private fun toEntity(c: Flashcard) = CardEntity(
        owner, c.id, c.text, c.meaning, c.topicId, c.example, c.schedule.level, c.schedule.nextReview.toString(), c.schedule.mastered,
        System.currentTimeMillis(),
    )

    companion object {
        fun toCard(e: CardEntity) = Flashcard(
            e.id, e.text, e.meaning, e.topicId, SpacedRepetition.Schedule(e.level, LocalDate.parse(e.nextReview), e.mastered), e.example,
        )
    }
}
