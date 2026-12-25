package com.example.studyheros.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class ReviewUiState(val queue: List<Flashcard>, val index: Int = 0, val revealed: Boolean = false) {
    val done get() = index >= queue.size
    val current get() = queue.getOrNull(index)
}

/** Ôn hôm nay: lấy thẻ đến hạn một lần khi mở màn, chấm nhớ/chưa nhớ rồi ghi lịch ôn mới và XP. */
class ReviewViewModel(app: Application) : AndroidViewModel(app) {
    private val cards = CardStore(app)
    private val progress = ProgressStore(app)
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    private val _state = MutableStateFlow<ReviewUiState?>(null)
    val state: StateFlow<ReviewUiState?> = _state.asStateFlow()

    init {
        viewModelScope.launch { _state.value = ReviewUiState(cards.due(today)) }
    }

    fun reveal() { _state.value = _state.value?.copy(revealed = true) }

    fun answer(remembered: Boolean) {
        val s = _state.value ?: return
        val c = s.current ?: return
        _state.value = s.copy(index = s.index + 1, revealed = false)
        // ghi ở phạm vi app để rời màn ngay sau khi bấm vẫn lưu đủ
        AppScope.launch {
            cards.upsert(c.copy(schedule = SpacedRepetition.review(c.schedule, remembered, today)))
            progress.record(XpStreak.reviewXp(1), today)
        }
    }
}
