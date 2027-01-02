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
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * [remaining] = số thẻ đến hạn chưa vào phiên này; [xp] = XP đã nhận trong phiên; [changed] = đã có từ đổi lịch;
 * [writing] = số lần chấm chưa ghi xong.
 */
data class ReviewSessionUiState(
    val queue: List<ReviewItem>, val index: Int = 0, val revealed: Boolean = false, val remaining: Int = 0, val xp: Int = 0,
    val changed: Boolean = false, val writing: Int = 0,
) {
    val done get() = index >= queue.size
    val current get() = queue.getOrNull(index)
}

/** Một phiên ôn: lấy danh sách của nhánh một lần khi mở màn, chấm nhớ/chưa nhớ rồi ghi lịch ôn mới và XP. */
// PHỤC VỤ MÀN: phiên ôn (ReviewSessionScreen)
// GỌI: ReviewRepository để lấy danh sách thẻ, ghi lịch ôn và XP
// STATE: queue = các thẻ của phiên, index = thẻ đang xem, revealed = đã lật nghĩa chưa,
//        remaining, xp, changed, writing: xem ReviewSessionUiState ở trên; state null = đang tải
class ReviewSessionViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ReviewRepository(app)
    private var mode: ReviewMode? = null
    /** Id các từ bị bỏ tick ở App gợi ý. */
    private var skipped = emptySet<Int>()
    /** Lần ghi gần nhất; các lần ghi nối đuôi nhau nên đợi nó là đợi hết. */
    private var lastWrite: Job? = null
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    private val _state = MutableStateFlow<ReviewSessionUiState?>(null)
    val state: StateFlow<ReviewSessionUiState?> = _state.asStateFlow()

    /** Bắt đầu phiên; gọi lại khi xoay màn hình thì giữ phiên đang ôn. */
    // Gọi khi: màn phiên ôn mở ra | Đọc: qua restart | Ghi: không
    fun start(m: ReviewMode, skipped: Set<Int> = emptySet()) { if (mode == null) { mode = m; this.skipped = skipped; restart() } }

    /** Lấy danh sách mới: các thẻ đến hạn còn lại, hoặc ôn lại các từ đã chọn. */
    // Gọi khi: mở phiên, nút "Ôn tiếp" hoặc "Ôn lại lượt nữa" | Đọc: ReviewRepository.queue | Ghi: không
    fun restart() {
        val m = mode ?: return
        _state.value = null
        viewModelScope.launch {
            // lấy danh sách trước khi ghi xong thì thiếu từ vừa bấm "Chưa nhớ"
            lastWrite?.join()
            val all = repo.queue(m, today, skipped)
            val session = if (m == ReviewMode.SMART) all.take(ReviewPlan.SESSION_SIZE) else all
            _state.value = ReviewSessionUiState(session, remaining = all.size - session.size)
        }
    }

    // Gọi khi: nút "Hiện nghĩa" | Đọc: không | Ghi: không (chỉ đổi state)
    fun reveal() { _state.update { it?.copy(revealed = true) } }

    // Gọi khi: nút "Chưa nhớ" hoặc "Đã nhớ" | Đọc: state | Ghi: ReviewRepository.answer (vocab_progress, progress, day_xp)
    // Màn sang thẻ sau ngay, việc ghi chạy nền phía sau
    fun answer(remembered: Boolean) {
        val s = _state.value ?: return
        val item = s.current ?: return
        // từ tự chọn mà chưa nhớ thì gặp lại một lần nữa ở cuối phiên
        val again = mode == ReviewMode.PICKED && !remembered && s.queue.drop(s.index + 1).none { it.text == item.text }
            && s.queue.take(s.index).none { it.text == item.text }
        val repeated = s.queue.take(s.index).any { it.word.id == item.word.id }
        // app gợi ý: từ chưa nhớ vẫn đến hạn nên tính vào số còn lại
        val left = if (mode == ReviewMode.SMART && !remembered) s.remaining + 1 else s.remaining
        _state.value = s.copy(
            queue = if (again) s.queue + item else s.queue, index = s.index + 1, revealed = false, remaining = left, writing = s.writing + 1,
        )
        // ghi ở phạm vi app để rời màn ngay sau khi bấm vẫn lưu đủ
        val previous = lastWrite
        lastWrite = AppScope.launch {
            previous?.join()
            val result = repo.answer(item, remembered, today, again = repeated)
            _state.update { it?.copy(xp = it.xp + result.xp, changed = it.changed || result.changed, writing = it.writing - 1) }
        }
    }
}
