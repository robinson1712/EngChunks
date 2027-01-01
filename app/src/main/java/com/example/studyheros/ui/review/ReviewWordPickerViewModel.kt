package com.example.studyheros.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.VocabPickStore
import com.example.studyheros.data.local.ScheduleStore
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

data class ReviewWordPickerUiState(val shown: List<ReviewItem>, val picked: Set<Int>, val learnedCount: Int)

/** Chọn từ vựng muốn ôn: trong từ đã học, từ mới app gợi ý, hoặc tìm trong bộ từ. */
// PHỤC VỤ MÀN: Chọn từ muốn ôn (ReviewWordPickerScreen)
// GỌI: VocabRepository lấy bộ từ; ScheduleStore lấy lịch ôn; VocabPickStore đọc, ghi từ đã chọn
// STATE: filter = mục đang xem, chữ đang tìm, seed; state = danh sách hiện ra, các từ đã chọn, số từ đã học
@OptIn(ExperimentalCoroutinesApi::class)
class ReviewWordPickerViewModel(app: Application) : AndroidViewModel(app) {
    private val picks = VocabPickStore(app)
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    private val _filter = MutableStateFlow(PickFilter(PickTab.LEARNED, "", today.toEpochDay()))
    val filter: StateFlow<PickFilter> = _filter.asStateFlow()

    val state: StateFlow<ReviewWordPickerUiState?> = combine(_filter, ScheduleStore(app).observe(), picks.observe(), ::Triple)
        .mapLatest { (f, schedules, picked) ->
            val all = VocabRepository.all(app)
            val words = all.associateBy { it.id }
            val shown = when {
                f.query.isNotBlank() -> Vocab.search(all, f.query, SEARCH_LIMIT).map { ReviewItem(it, schedules[it.id]) }
                f.tab == PickTab.LEARNED -> ReviewPlan.byRetention(all, schedules, today)
                f.tab == PickTab.NEW -> ReviewPlan.suggestNew(all, schedules.keys, f.seed).map { ReviewItem(it, null) }
                else -> picked.mapNotNull { words[it] }.map { ReviewItem(it, schedules[it.id]) }
            }
            ReviewWordPickerUiState(shown, picked.filterTo(HashSet()) { it in words }, schedules.keys.count { it in words })
        }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Gọi khi: chạm một trong ba ô mục | Đọc: không | Ghi: không (đổi filter)
    fun setTab(t: PickTab) { _filter.value = _filter.value.copy(tab = t, query = "") }
    // Gọi khi: gõ vào ô tìm | Đọc: không | Ghi: không (đổi filter)
    fun setQuery(q: String) { _filter.value = _filter.value.copy(query = q) }
    // Gọi khi: nút "Đổi gợi ý" | Đọc: không | Ghi: không (đổi seed)
    fun moreSuggestions() { _filter.value = _filter.value.copy(seed = _filter.value.seed + 1_000_003) }

    /** Chọn/bỏ chọn; [onFull] được gọi khi đã đủ số từ tối đa. */
    // Gọi khi: chạm thẻ từ hoặc ô tick | Đọc: VocabPickStore | Ghi: VocabPickStore, bảng vocab_picks
    fun toggle(id: Int, onFull: () -> Unit) = viewModelScope.launch { if (!picks.toggle(id)) onFull() }

    private companion object { const val SEARCH_LIMIT = 50 }
}
