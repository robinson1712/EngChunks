package com.example.studyheros.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.data.repository.VocabPickStore
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/**
 * [due] = mọi từ đến hạn của "App gợi ý" theo thứ tự ôn, kể cả từ bị bỏ tick; [weakest] = các từ chưa thuộc có độ nhớ thấp nhất,
 * chỉ tính khi [due] rỗng; [picked] = số từ tự chọn.
 */
data class ReviewHomeUiState(val due: List<ReviewItem>, val weakest: List<ReviewItem>, val picked: Int, val lockScreenOn: Boolean)

/** Số từ hiện sẵn ở thẻ "App gợi ý". */
internal const val TOP_WORDS = 5

/** Màn Ôn tập và Từ cần ôn: số liệu của hai nhánh, tự cập nhật khi database hoặc bài tự tạo đổi. */
// PHỤC VỤ MÀN: Ôn tập (ReviewHomeScreen), Từ cần ôn (ReviewDueListScreen)
// GỌI: ReviewRepository lấy thẻ đến hạn; VocabRepository lấy bộ từ; ScheduleStore lấy lịch ôn; VocabPickStore lấy từ tự chọn;
//      SettingsStore xem thông báo màn hình khoá đang bật hay tắt. Chỉ đọc, không ghi.
// STATE: state = các từ đến hạn, các từ dễ quên nhất, số từ đã chọn, công tắc màn hình khoá; null = đang tải
class ReviewHomeViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    val state: StateFlow<ReviewHomeUiState?> = combine(
        ReviewRepository(app).observeQueue(today), ScheduleStore(app).observe(), VocabPickStore(app).observe(), SettingsStore(app).data,
        VocabRepository.observe(app),
    ) { queue, schedules, picks, settings, words ->
        val weakest = if (queue.isNotEmpty()) emptyList()
            else ReviewPlan.byRetention(words, schedules.filterValues { !it.mastered }, today).take(TOP_WORDS)
        val ids = words.mapTo(HashSet()) { it.id }
        ReviewHomeUiState(queue, weakest, picks.count { it in ids }, settings.lockVocabEnabled)
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
