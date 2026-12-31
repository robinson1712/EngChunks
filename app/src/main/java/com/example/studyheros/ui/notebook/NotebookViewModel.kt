package com.example.studyheros.ui.notebook

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.repository.CardStudyRepository
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.CardStatus
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.vocab.PhraseHinter
import com.example.studyheros.ui.vocab.RowHint
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [dueOnly] = chỉ hiện thẻ đến hạn ôn hôm nay. Serializable để giữ được trong saved state khi đi giữa Sổ tay và màn chọn thẻ. */
data class NotebookFilter(val query: String = "", val topicId: String? = null, val status: CardStatus? = null, val dueOnly: Boolean = false) : java.io.Serializable

data class NotebookUiState(val cards: List<Flashcard>, val shown: List<Flashcard>, val filter: NotebookFilter, val today: LocalDate, val dueCount: Int)

/** Sổ tay: danh sách thẻ từ database, bộ lọc (giữ khi xoay màn hình), thêm/sửa/xoá thẻ. */
class NotebookViewModel(app: Application) : AndroidViewModel(app) {
    private val store = CardStore(app)

    /** Nội dung bài học (tên chủ đề cho thẻ và form). */
    val content: StateFlow<ContentSnapshot> = ContentRepository.snapshot
    private val filter = MutableStateFlow(NotebookFilter())
    private var started = false

    val state: StateFlow<NotebookUiState?> = combine(store.observe(), filter) { cards, f ->
        val today = LocalDate.now(XpStreak.VN)
        NotebookUiState(cards, Notebook.filter(cards, f.query, f.topicId, f.status, today.takeIf { f.dueOnly }), f, today, Notebook.due(cards, today).size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val hinter = PhraseHinter(
        viewModelScope, PhraseRepository::cached, { PhraseRepository.suggest(getApplication(), it) },
    ) { _, found -> PhraseSuggest.choices(found, PhraseRepository.taught() + state.value?.cards.orEmpty().map { it.text }) }

    /** Gợi ý cụm từ của form Thêm thẻ; nằm ở đây để còn nguyên khi xoay màn hình. */
    val hint: StateFlow<RowHint?> = hinter.hint

    fun suggestFor(text: String) = hinter.typed(FORM_ROW, text)

    fun retryHint() = hinter.retry()

    fun clearHint() = hinter.clear()

    /** Đặt bộ lọc lúc vừa mở màn; các lần gọi sau (vẽ lại, xoay màn hình) không đè bộ lọc người học đã đổi. */
    fun start(f: NotebookFilter) {
        if (started) return
        started = true
        filter.value = f
    }

    /** Nội dung để ôn luyện toàn diện của các thẻ [ids]. */
    suspend fun studyChunks(ids: List<String>): List<Chunk> = CardStudyRepository(getApplication()).chunks(ids)

    fun setQuery(q: String) { filter.value = filter.value.copy(query = q) }

    fun setTopic(id: String?) { filter.value = filter.value.copy(topicId = id) }

    fun setStatus(s: CardStatus?) { filter.value = filter.value.copy(status = s) }

    fun setDueOnly(on: Boolean) { filter.value = filter.value.copy(dueOnly = on) }

    fun save(card: Flashcard) = viewModelScope.launch { store.upsert(card) }

    fun delete(id: String) = viewModelScope.launch { store.delete(id) }

    private companion object {
        /** Form thẻ chỉ có một ô cụm từ. */
        const val FORM_ROW = 0
    }
}
