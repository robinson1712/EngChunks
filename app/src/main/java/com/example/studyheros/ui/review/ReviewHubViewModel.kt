package com.example.studyheros.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.data.repository.VocabPickStore
import com.example.studyheros.data.repository.VocabProgressStore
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

/** [due] = số thẻ/từ sắp quên; [weakest] = vài từ đã học dễ quên nhất; [picked] = số từ tự chọn. */
data class ReviewHubUiState(val due: Int, val weakest: List<ReviewItem>, val picked: Int, val lockScreenOn: Boolean)

/** Màn Ôn tập: số liệu của hai nhánh, tự cập nhật khi database đổi. */
class ReviewHubViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    val state: StateFlow<ReviewHubUiState?> = combine(
        ReviewRepository(app).observeDueCount(today), VocabProgressStore(app).observe(), VocabPickStore(app).observe(), SettingsStore(app).data,
    ) { due, progress, picks, settings ->
        val words = VocabRepository.all(app).associateBy { it.id }
        val weakest = ReviewPlan.byRetention(words, progress.filterValues { !it.mastered }, today).take(WEAKEST)
        ReviewHubUiState(due, weakest, picks.count { it in words }, settings.lockVocabEnabled)
    }.flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private companion object { const val WEAKEST = 5 }
}
