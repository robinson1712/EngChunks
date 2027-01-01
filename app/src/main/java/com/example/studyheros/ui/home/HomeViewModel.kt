package com.example.studyheros.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.AuthRepository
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
import com.example.studyheros.data.repository.MyLessonRepository

data class HomeUiState(
    val stats: UserStats,
    val due: Int,
    val current: Question?,
    val topics: List<Topic>,
    val questionCount: Map<String, Int>,
)

/** Trang chủ: streak/XP, số thẻ đến hạn, bài đang học dở và danh sách chủ đề; tự cập nhật khi database hoặc bài tự tạo đổi. */
// PHỤC VỤ MÀN: HomeScreen
// GỌI: UserStatsRepository (streak, XP, câu hỏi đang dở), ReviewRepository (số thẻ đến hạn),
//      ContentRepository (chủ đề, bài), MyLessonRepository (bài tự tạo đang dở); không ghi gì
// STATE: stats = số liệu tài khoản; due = số thẻ đến hạn; current = bài đang dở (null thì ẩn thẻ tiếp tục);
//        topics = chủ đề; questionCount = số bài mỗi chủ đề
class HomeViewModel(app: Application) : AndroidViewModel(app) {
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    val account: Account get() = AuthRepository.account

    val state: StateFlow<HomeUiState?> = combine(
        UserStatsRepository.observe(app, today), ReviewRepository(app).observeDueCount(today), ContentRepository.snapshot,
        MyLessonRepository(app).observe(),
    ) { stats, due, content, lessons ->
        // bài tự tạo không nằm trong nội dung chung nên phải lấy riêng
        val current = stats.currentQuestionId?.let { id ->
            val lessonId = FullPractice.lessonId(id) ?: return@let content.question(id)
            lessons?.firstOrNull { it.id == lessonId }?.let(FullPractice::question)
        }
        HomeUiState(stats, due, current, content.topics, content.topics.associate { it.id to content.questions(it.id).size })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
