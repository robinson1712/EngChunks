package com.example.studyheros.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** [remaining] = số thẻ đến hạn chưa vào phiên này; [xp] = XP đã nhận trong phiên. */
data class ReviewUiState(
    val queue: List<ReviewItem>, val index: Int = 0, val revealed: Boolean = false, val remaining: Int = 0, val xp: Int = 0,
) {
    val done get() = index >= queue.size
    val current get() = queue.getOrNull(index)
}

/** Một phiên ôn: lấy danh sách của nhánh một lần khi mở màn, chấm nhớ/chưa nhớ rồi ghi lịch ôn mới và XP. */
class ReviewViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ReviewRepository(app)
    private var mode: ReviewMode? = null
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    private val _state = MutableStateFlow<ReviewUiState?>(null)
    val state: StateFlow<ReviewUiState?> = _state.asStateFlow()

    /** Bắt đầu phiên; gọi lại khi xoay màn hình thì giữ phiên đang ôn. */
    fun start(m: ReviewMode) { if (mode == null) { mode = m; restart() } }

    /** Lấy danh sách mới: các thẻ đến hạn còn lại, hoặc ôn lại các từ đã chọn. */
    fun restart() {
        val m = mode ?: return
        _state.value = null
        viewModelScope.launch {
            val all = repo.queue(m, today)
            val session = if (m == ReviewMode.SMART) all.take(ReviewPlan.SESSION_SIZE) else all
            _state.value = ReviewUiState(session, remaining = all.size - session.size)
        }
    }

    fun reveal() { _state.update { it?.copy(revealed = true) } }

    fun answer(remembered: Boolean) {
        val s = _state.value ?: return
        val item = s.current ?: return
        // từ tự chọn mà chưa nhớ thì gặp lại một lần nữa ở cuối phiên
        val again = mode == ReviewMode.PICKED && !remembered && s.queue.drop(s.index + 1).none { it.text == item.text }
            && s.queue.take(s.index).none { it.text == item.text }
        _state.value = s.copy(queue = if (again) s.queue + item else s.queue, index = s.index + 1, revealed = false)
        // ghi ở phạm vi app để rời màn ngay sau khi bấm vẫn lưu đủ
        AppScope.launch {
            val xp = repo.answer(item, remembered, today)
            _state.update { it?.copy(xp = it.xp + xp) }
        }
    }
}
