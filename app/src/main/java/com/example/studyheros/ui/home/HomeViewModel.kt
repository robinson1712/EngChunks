package com.example.studyheros.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.domain.CardStudy
import com.example.studyheros.domain.FullPractice
import com.example.studyheros.domain.Account
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.data.repository.UserStats
import com.example.studyheros.data.repository.UserStatsRepository
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class HomeUiState(
    val stats: UserStats,
    val due: Int,
    val current: Question?,
    val topics: List<Topic>,
    val questionCount: Map<String, Int>,
)

/** Trang chủ: streak/XP, số thẻ đến hạn, bài đang học dở và danh sách chủ đề; tự cập nhật khi database đổi. */
class HomeViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    val account: Account get() = AuthRepository.account

    val state: StateFlow<HomeUiState?> = combine(
        UserStatsRepository.observe(app, today), ReviewRepository(app).observeDueCount(today), ContentRepository.snapshot,
    ) { stats, due, content ->
        val current = stats.currentQuestionId?.let { id ->
            if (id == CardStudy.QUESTION_ID) return@let CardStudy.question(emptyList())
            val lessonId = FullPractice.lessonId(id) ?: return@let content.question(id)
            MyLessonStore(app).get(lessonId)?.let(FullPractice::question)
        }
        HomeUiState(stats, due, current, content.topics, content.topics.associate { it.id to content.questions(it.id).size })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
