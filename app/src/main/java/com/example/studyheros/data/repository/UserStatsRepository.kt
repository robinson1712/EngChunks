package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.domain.FullPractice
import com.example.studyheros.domain.Progress
import com.example.studyheros.domain.StudyCalendar
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.SessionStore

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
// AI GỌI: HomeViewModel, ProfileViewModel
// ĐỌC/GHI: chỉ đọc, qua ProgressStore (bảng progress, day_xp) và SessionStore (bảng lesson_session)
// LUẬT DÙNG (domain): Progress và XpStreak (streak, XP tuần), StudyCalendar (ngày đã học)
object UserStatsRepository {
    // LUỒNG STREAK ③ (bắt đầu ở ProgressStore, data/local/AccountStorage.kt):
    // Room -> ProgressStore.observe() -> hàm này -> HomeViewModel, ProfileViewModel -> màn hình.
    // Không đọc Firestore. Số từ server về được là nhờ ④ UserSync.sync() ghi vào Room trước.
    fun observe(context: Context, today: LocalDate = LocalDate.now(XpStreak.VN)): Flow<UserStats> =
        combine(ProgressStore(context).observe(), SessionStore(context).observe()) { p, s -> stats(p, today, s?.questionId) }

    /** [lessonQuestionId]: câu hỏi của lượt học đang dở (bỏ qua nếu câu đã bị ẩn/xoá; bài tự tạo thì nơi hiển thị tự đọc từ database). */
    fun stats(p: Progress, today: LocalDate, lessonQuestionId: String? = null): UserStats {
        val account = AuthRepository.account
        val current = lessonQuestionId?.takeIf { FullPractice.lessonId(it) != null || ContentRepository.question(it) != null }
        return UserStats(account.displayName, account.isGuest, p.streakOn(today), p.bestStreakOn(today), p.lastStudy, p.weeklyXpOn(today), p.totalXp, currentQuestionId = current, studyDays = StudyCalendar.studyDays(p))
    }
}
