package com.example.studyheros.data

import android.content.Context
import com.example.studyheros.domain.StudyCalendar
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate

data class UserStats(
    val displayName: String,
    val isGuest: Boolean,
    val streak: Int,
    val bestStreak: Int,
    val lastStudy: LocalDate?,
    val weeklyXp: Int,
    val totalXp: Int,
    val currentQuestionId: String?,
    /** Ngày đã học kèm XP, cho lịch học theo tháng. */
    val studyDays: Map<LocalDate, Int> = emptyMap(),
)

/** Số liệu của tài khoản hiện tại; khách luôn là 0 vì không được lưu streak/XP. */
object UserStatsRepository {
    fun stats(context: Context, today: LocalDate = LocalDate.now(XpStreak.VN)): UserStats {
        val account = AuthRepository.account
        val p = ProgressStore(context).progress()
        return UserStats(account.displayName, account.isGuest, p.streakOn(today), p.bestStreakOn(today), p.lastStudy, p.weeklyXpOn(today), p.totalXp, currentQuestionId = null, studyDays = StudyCalendar.studyDays(p))
    }
}
