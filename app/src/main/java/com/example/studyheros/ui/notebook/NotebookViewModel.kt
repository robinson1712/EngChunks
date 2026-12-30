package com.example.studyheros.ui.notebook

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.DeckRepository
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.CardStatus
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [dueOnly] = chỉ hiện thẻ đến hạn ôn hôm nay. */
data class NotebookFilter(val query: String = "", val topicId: String? = null, val status: CardStatus? = null, val dueOnly: Boolean = false)

data class NotebookUiState(val cards: List<Flashcard>, val shown: List<Flashcard>, val filter: NotebookFilter, val today: LocalDate, val dueCount: Int)

/** Sổ tay: danh sách thẻ từ database, bộ lọc (giữ khi xoay màn hình), thêm/sửa/xoá thẻ. */
class NotebookViewModel(app: Application) : AndroidViewModel(app) {
    private val store = CardStore(app)

    /** Nội dung bài học (tên chủ đề cho thẻ và form). */
    val content: StateFlow<ContentSnapshot> = ContentRepository.snapshot
    private val filter = MutableStateFlow(NotebookFilter())

    // thẻ của bộ đang có nằm ở màn bộ thẻ; thẻ mồ côi (bộ chưa đồng bộ về hoặc đã xoá) vẫn hiện ở đây để không bị mất
    private val notebookCards = combine(store.observe(), DeckRepository(app).observeDecks()) { all, decks ->
        val ids = decks.mapTo(HashSet()) { it.id }
        all.filterNot { it.topicId in ids }
    }

    val state: StateFlow<NotebookUiState?> = combine(notebookCards, filter) { cards, f ->
        val today = LocalDate.now(XpStreak.VN)
        NotebookUiState(cards, Notebook.filter(cards, f.query, f.topicId, f.status, today.takeIf { f.dueOnly }), f, today, Notebook.due(cards, today).size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(q: String) { filter.value = filter.value.copy(query = q) }

    fun setTopic(id: String?) { filter.value = filter.value.copy(topicId = id) }

    fun setStatus(s: CardStatus?) { filter.value = filter.value.copy(status = s) }

    fun setDueOnly(on: Boolean) { filter.value = filter.value.copy(dueOnly = on) }

    fun save(card: Flashcard) = viewModelScope.launch { store.upsert(card) }

    fun delete(id: String) = viewModelScope.launch { store.delete(id) }
}
