package com.example.studyheros.ui.notebook

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.CardStore
import com.example.studyheros.domain.CardStatus
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Notebook
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotebookFilter(val query: String = "", val topicId: String? = null, val status: CardStatus? = null)

data class NotebookUiState(val cards: List<Flashcard>, val shown: List<Flashcard>, val filter: NotebookFilter)

/** Sổ tay: danh sách thẻ từ database, bộ lọc (giữ khi xoay màn hình), thêm/sửa/xoá thẻ. */
class NotebookViewModel(app: Application) : AndroidViewModel(app) {
    private val store = CardStore(app)
    private val filter = MutableStateFlow(NotebookFilter())

    val state: StateFlow<NotebookUiState?> = combine(store.observe(), filter) { cards, f ->
        NotebookUiState(cards, Notebook.filter(cards, f.query, f.topicId, f.status), f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(q: String) { filter.value = filter.value.copy(query = q) }

    fun setTopic(id: String?) { filter.value = filter.value.copy(topicId = id) }

    fun setStatus(s: CardStatus?) { filter.value = filter.value.copy(status = s) }

    fun save(card: Flashcard) = viewModelScope.launch { store.upsert(card) }

    fun delete(id: String) = viewModelScope.launch { store.delete(id) }
}
