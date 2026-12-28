package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.domain.CardDraft
import com.example.studyheros.domain.Deck
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.ImportPreview
import kotlinx.coroutines.flow.Flow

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
    fun observeDecks(): Flow<List<Deck>> = TODO()

    /** Phát null khi bộ không còn (bị xoá ở đây hoặc do đồng bộ). */
    fun observeDeck(id: String): Flow<Deck?> = TODO()

    fun observeCards(deckId: String): Flow<List<Flashcard>> = TODO()

    /** Mọi thẻ thuộc các bộ, gom theo id bộ (để tính số liệu ở màn danh sách mà không truy vấn từng bộ). */
    fun observeAllCards(): Flow<Map<String, List<Flashcard>>> = TODO()

    suspend fun cards(deckId: String): List<Flashcard> = TODO()

    /** Tạo bộ mới, trả về id. */
    suspend fun create(name: String): String = TODO()

    suspend fun rename(id: String, name: String): Unit = TODO()

    /** Đánh dấu xoá bộ và mọi thẻ của nó trong một transaction (AC-4). */
    suspend fun delete(id: String): Unit = TODO()

    suspend fun addCard(deckId: String, draft: CardDraft): Unit = TODO()

    /** Sửa nội dung thẻ, giữ lịch ôn đang lưu (AC-8). */
    suspend fun editCard(cardId: String, draft: CardDraft): Unit = TODO()

    suspend fun deleteCard(cardId: String): Unit = TODO()

    /**
     * Nhập danh sách trong một transaction. Đọc lại thẻ đang có ngay trong transaction rồi mới lọc trùng,
     * nên bấm nhập hai lần liên tiếp không tạo thẻ đôi (AC-17).
     */
    suspend fun import(deckId: String, input: String): ImportPreview = TODO()
}
