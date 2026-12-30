package com.example.studyheros.ui.deck

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.repository.DeckRepository
import com.example.studyheros.domain.CardDraft
import com.example.studyheros.domain.Deck
import com.example.studyheros.domain.DeckImport
import com.example.studyheros.domain.DeckStats
import com.example.studyheros.domain.Decks
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.ImportPreview
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** [items] đã xếp để hiện danh sách; [cards] để kiểm tra form; [otherDecks] để kiểm tra trùng tên. */
data class DeckUiState(val deck: Deck, val stats: DeckStats, val items: List<ReviewItem>, val cards: List<Flashcard>, val otherDecks: List<Deck>)

/** Một bộ thẻ: danh sách thẻ, thêm/sửa/xoá, đổi tên, nhập danh sách. */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class DeckViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private val repo = DeckRepository(app)
    private val deckId = MutableStateFlow<String?>(null)

    /** null = đang tải. */
    val state: StateFlow<DeckUiState?> = deckId.filterNotNull().flatMapLatest { id ->
        combine(repo.observeDeck(id), repo.observeCards(id), repo.observeDecks()) { deck, cards, decks ->
            deck?.let { DeckUiState(it, Decks.stats(cards, today), Decks.items(cards, today), cards, decks.filter { d -> d.id != id }) }
        }
    }.filterNotNull().flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** true khi bộ không còn (đã xoá ở máy này hoặc máy khác): màn hình quay về danh sách. */
    val gone: StateFlow<Boolean> = deckId.filterNotNull().flatMapLatest { repo.observeDeck(it) }.map { it == null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val text = MutableStateFlow("")

    /** Văn bản đang dán; để ở ViewModel vì có thể dài hơn mức cho phép của saved state. */
    val importText: StateFlow<String> = text.asStateFlow()

    /** Xem trước kết quả nhập của [importText]; tính ở luồng nền. */
    val importPreview: StateFlow<ImportPreview> = combine(text.debounce(200), state.filterNotNull()) { t, s -> DeckImport.parse(t, s.cards) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EMPTY)

    private val busy = MutableStateFlow(false)

    /** Đang ghi danh sách: khoá nút xác nhận để bấm hai lần không nhập hai lượt. */
    val importing: StateFlow<Boolean> = busy.asStateFlow()

    /** Gọi khi mở màn; gọi lại lúc xoay màn hình thì không làm gì. */
    fun open(deckId: String) { this.deckId.value = deckId }

    fun rename(name: String) = write { repo.rename(it, name) }

    fun delete() = write { repo.delete(it) }

    /** [cardId] = null: thêm thẻ mới. */
    fun saveCard(cardId: String?, draft: CardDraft) = write { if (cardId == null) repo.addCard(it, draft) else repo.editCard(cardId, draft) }

    fun deleteCard(cardId: String) = write { repo.deleteCard(cardId) }

    fun setImportText(text: String) { this.text.value = text }

    /** Nhập xong thì xoá văn bản và gọi [onDone] với kết quả thật sự đã ghi. */
    fun import(onDone: (ImportPreview) -> Unit) {
        val id = deckId.value ?: return
        if (busy.value) return
        busy.value = true
        val input = text.value
        val job = AppScope.async { repo.import(id, input) }
        viewModelScope.launch {
            val result = job.await()
            text.value = ""
            busy.value = false
            onDone(result)
        }
    }

    // ghi ở phạm vi app để rời màn ngay vẫn kịp lưu
    private fun write(block: suspend (deckId: String) -> Unit) {
        val id = deckId.value ?: return
        AppScope.launch { block(id) }
    }

    private companion object { val EMPTY = ImportPreview(emptyList(), emptyList(), 0) }
}
