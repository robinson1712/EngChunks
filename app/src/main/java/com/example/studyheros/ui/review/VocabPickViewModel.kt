package com.example.studyheros.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.VocabPickStore
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class PickTab { LEARNED, NEW, PICKED }

/** [seed] cố định danh sách từ mới gợi ý; bấm "Đổi gợi ý" thì tăng. */
data class PickFilter(val tab: PickTab, val query: String, val seed: Long)

data class VocabPickUiState(val shown: List<ReviewItem>, val picked: Set<Int>, val learnedCount: Int)

/** Chọn từ vựng muốn ôn: trong từ đã học, từ mới app gợi ý, hoặc tìm trong cả bộ từ. */
@OptIn(ExperimentalCoroutinesApi::class)
class VocabPickViewModel(app: Application) : AndroidViewModel(app) {
    private val picks = VocabPickStore(app)
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    private val _filter = MutableStateFlow(PickFilter(PickTab.LEARNED, "", today.toEpochDay()))
    val filter: StateFlow<PickFilter> = _filter.asStateFlow()

    val state: StateFlow<VocabPickUiState?> = combine(_filter, VocabProgressStore(app).observe(), picks.observe(), ::Triple)
        .mapLatest { (f, progress, picked) ->
            val all = VocabRepository.all(app)
            val words = all.associateBy { it.id }
            val shown = when {
                f.query.isNotBlank() -> Vocab.search(all, f.query, SEARCH_LIMIT).map { ReviewItem(null, it, progress[it.id]) }
                f.tab == PickTab.LEARNED -> ReviewPlan.byRetention(words, progress, today)
                f.tab == PickTab.NEW -> ReviewPlan.suggestNew(all, progress.keys, f.seed).map { ReviewItem(null, it, null) }
                else -> picked.mapNotNull { words[it] }.map { ReviewItem(null, it, progress[it.id]) }
            }
            VocabPickUiState(shown, picked.toSet(), progress.keys.count { it in words })
        }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setTab(t: PickTab) { _filter.value = _filter.value.copy(tab = t, query = "") }
    fun setQuery(q: String) { _filter.value = _filter.value.copy(query = q) }
    fun moreSuggestions() { _filter.value = _filter.value.copy(seed = _filter.value.seed + 1_000_003) }

    /** Chọn/bỏ chọn; [onFull] được gọi khi đã đủ số từ tối đa. */
    fun toggle(id: Int, onFull: () -> Unit) = viewModelScope.launch { if (!picks.toggle(id)) onFull() }

    private companion object { const val SEARCH_LIMIT = 50 }
}
