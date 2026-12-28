package com.example.studyheros.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.DeckEntity
import com.example.studyheros.domain.CardDraft
import com.example.studyheros.domain.Deck
import com.example.studyheros.domain.DeckImport
import com.example.studyheros.domain.Decks
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.ImportPreview
import com.example.studyheros.domain.SpacedRepetition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

/**
 * Bộ thẻ tự tạo của tài khoản hiện tại (bảng `decks`; thẻ nằm trong bảng `cards` với topicId = id của bộ).
 *
 * Luồng học một thẻ:
 * 1. Tạo hoặc nhập thẻ → lịch [com.example.studyheros.domain.SpacedRepetition.NEW], chưa vào "Ôn hôm nay".
 * 2. Mở một chế độ học → [com.example.studyheros.domain.Decks.session] chọn thẻ đến hạn → mới → còn nhớ.
 * 3. Chấm nhớ/chưa nhớ → [ReviewRepository.answer] đọc lịch mới nhất trong database rồi ghi lịch sau.
 * 4. Tới ngày ôn → thẻ tự hiện trong nhánh "App gợi ý" cùng thẻ sổ tay, xếp theo đường cong lãng quên.
 * 5. Bảng `decks`/`cards` đổi → UserSync tự hẹn đồng bộ lên Firestore.
 */
class DeckRepository(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.user()
    private val store = CardStore(context)
    private val owner = AccountStorage.owner(context)

    fun observeDecks(): Flow<List<Deck>> = dao.observeDecks(owner).map { l -> l.map(::toDeck) }

    /** Phát null khi bộ không còn (bị xoá ở đây hoặc do đồng bộ). */
    fun observeDeck(id: String): Flow<Deck?> = dao.observeDeck(owner, id).map { it?.let(::toDeck) }

    fun observeCards(deckId: String): Flow<List<Flashcard>> = dao.observeCardsIn(owner, deckId).map { l -> l.map(CardStore::toCard) }

    /** Mọi thẻ thuộc các bộ, gom theo id bộ (để tính số liệu ở màn danh sách mà không truy vấn từng bộ). */
    fun observeAllCards(): Flow<Map<String, List<Flashcard>>> =
        store.observe().map { l -> l.filter { it.topicId.startsWith(Decks.ID_PREFIX) }.groupBy { it.topicId } }

    suspend fun cards(deckId: String): List<Flashcard> = dao.cardsIn(owner, deckId).map(CardStore::toCard)

    /** Tạo bộ mới, trả về id. */
    suspend fun create(name: String): String {
        val id = Decks.ID_PREFIX + UUID.randomUUID()
        dao.upsertDecks(listOf(DeckEntity(owner, id, name.trim(), System.currentTimeMillis())))
        return id
    }

    suspend fun rename(id: String, name: String): Unit = dao.renameDeck(owner, id, name.trim(), System.currentTimeMillis())

    /** Đánh dấu xoá bộ và mọi thẻ của nó trong một transaction (AC-4). */
    suspend fun delete(id: String): Unit = db.withTransaction {
        val now = System.currentTimeMillis()
        dao.markDeckDeleted(owner, id, now)
        dao.markDeckCardsDeleted(owner, id, now)
    }

    suspend fun addCard(deckId: String, draft: CardDraft): Unit = db.withTransaction {
        if (dao.cardsIn(owner, deckId).size < Decks.MAX_CARDS) store.upsert(newCard(deckId, draft))
    }

    /** Sửa nội dung thẻ, giữ lịch ôn đang lưu (AC-8). */
    suspend fun editCard(cardId: String, draft: CardDraft): Unit = db.withTransaction {
        // thẻ đã xoá (ở đây hoặc do đồng bộ) thì bỏ qua, không làm sống lại
        val e = dao.card(owner, cardId)?.takeUnless { it.deleted } ?: return@withTransaction
        val d = clean(draft)
        dao.upsertCards(listOf(e.copy(text = d.text, meaning = d.meaning, example = d.example, updatedAt = System.currentTimeMillis())))
    }

    suspend fun deleteCard(cardId: String): Unit = store.delete(cardId)

    /**
     * Nhập danh sách trong một transaction. Đọc lại thẻ đang có ngay trong transaction rồi mới lọc trùng,
     * nên bấm nhập hai lần liên tiếp không tạo thẻ đôi (AC-17).
     */
    suspend fun import(deckId: String, input: String): ImportPreview = db.withTransaction {
        DeckImport.parse(input, cards(deckId)).also { p -> store.upsertAll(p.cards.map { newCard(deckId, it) }) }
    }

    private fun toDeck(e: DeckEntity) = Deck(e.id, e.name)

    private fun clean(d: CardDraft) = CardDraft(d.text.trim().replace(Regex("\\s+"), " "), d.meaning.trim(), d.example.trim())

    private fun newCard(deckId: String, draft: CardDraft) = clean(draft).let {
        Flashcard("card-" + UUID.randomUUID(), it.text, it.meaning, deckId, SpacedRepetition.NEW, it.example)
    }
}
