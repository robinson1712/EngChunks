package com.example.studyheros.ui.leaderboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.LeaderboardData
import com.example.studyheros.data.repository.LeaderboardRepository
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.sync.UserSync
import com.example.studyheros.domain.Leaderboard
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

data class LeaderboardUiState(
    val lastWeek: Boolean = false,
    val weekId: String,
    val loading: Boolean = true,
    val data: LeaderboardData? = null,
    val error: String? = null,
)

/** Màn Xếp hạng tuần: tuần này / tuần trước, giữ kết quả khi xoay màn hình. */
// PHỤC VỤ MÀN: LeaderboardScreen
// GỌI: UserSync (gửi điểm mới nhất), ProgressStore (XP trên máy), LeaderboardRepository (bảng trên Firestore)
// STATE: lastWeek = đang xem tuần trước; weekId = tuần đang xem; loading = đang tải; data = bảng đã tải;
//        error = câu báo lỗi, riêng "guest" nghĩa là khách
class LeaderboardViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    private fun week(last: Boolean) = XpStreak.weekId(if (last) today.minusWeeks(1) else today)

    private val _state = MutableStateFlow(LeaderboardUiState(weekId = week(false)))
    val state: StateFlow<LeaderboardUiState> = _state
    private var job: Job? = null

    init { load() }

    // Gọi khi: tab "Tuần này" / "Tuần trước" | Đọc: như load | Ghi: xoá bảng đang hiện rồi tải tuần mới
    fun selectLastWeek(last: Boolean) {
        if (last == _state.value.lastWeek) return
        _state.value = LeaderboardUiState(lastWeek = last, weekId = week(last))
        load()
    }

    // Gọi khi: mở màn, "Làm mới", "Thử lại", đổi tab | Đọc: progress trên máy, leaderboard/{tuần} | Ghi: đồng bộ lên máy chủ nếu xem tuần này
    fun load() {
        val app = getApplication<Application>()
        val s = _state.value
        job?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        job = viewModelScope.launch {
            val account = AuthRepository.account
            if (account.isGuest) { _state.update { it.copy(loading = false, error = "guest") }; return@launch }
            // gửi điểm mới nhất của mình lên trước để hạng hiện đúng
            // (tối đa vài giây, mạng chậm thì xem bảng trước, điểm của mình vẫn tính theo dữ liệu trên máy)
            if (!s.lastWeek) withTimeoutOrNull(6_000) { UserSync.sync(app) }
            val myXp = Leaderboard.myXp(ProgressStore(app).progress(), s.weekId)
            LeaderboardRepository.load(app, s.weekId, account, myXp)
                .onSuccess { d -> _state.update { it.copy(loading = false, data = d) } }
                .onFailure { e -> _state.update { it.copy(loading = false, error = e.message ?: "Không tải được bảng xếp hạng") } }
        }
    }
}
