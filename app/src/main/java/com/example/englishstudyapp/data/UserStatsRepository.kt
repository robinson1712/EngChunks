package com.example.englishstudyapp.data

import com.example.englishstudyapp.domain.XpStreak
import java.time.LocalDate

data class UserStats(
    val displayName: String,
    val streak: Int,
    val lastStudy: LocalDate?,
    val weeklyXp: Int,
    val totalXp: Int,
    val dueCards: Int,
    val currentQuestionId: String?,
)

// shortcut: dữ liệu mẫu cứng, chưa có đăng nhập/Firestore; thay phần thân khi nối backend.
object UserStatsRepository {
    fun stats(today: LocalDate = LocalDate.now(XpStreak.VN)) = UserStats(
        displayName = "Bạn",
        streak = 5,
        lastStudy = today.minusDays(1),
        weeklyXp = 135,
        totalXp = 1280,
        dueCards = 8,
        currentQuestionId = "work-1",
    )
}
