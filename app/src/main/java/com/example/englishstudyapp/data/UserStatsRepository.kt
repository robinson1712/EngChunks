package com.example.englishstudyapp.data

import android.content.Context
import com.example.englishstudyapp.domain.StudyStats
import com.example.englishstudyapp.domain.XpStreak
import java.time.LocalDate

/** XP của các lượt ôn thẻ, ôn từ và bài giao tiếp, cộng dồn theo ngày (lượt nói đã có trong SessionResultStore). */
class ReviewLog(context: Context) {
    private val prefs = context.getSharedPreferences("review_log", Context.MODE_PRIVATE)

    fun add(date: LocalDate, cards: Int) = addXp(date, XpStreak.reviewXp(cards))

    fun addXp(date: LocalDate, xp: Int) {
        val key = date.toString()
        prefs.edit().putInt(key, prefs.getInt(key, 0) + xp).apply()
    }

    fun all(): List<Pair<LocalDate, Int>> = prefs.all.map { (date, xp) -> LocalDate.parse(date) to (xp as Int) }
}

// shortcut: chưa có đăng nhập nên tên hiển thị cố định và số liệu chỉ nằm trên máy.
object UserStatsRepository {
    const val DISPLAY_NAME = "Bạn"

    fun stats(context: Context, today: LocalDate = LocalDate.now(XpStreak.VN)): StudyStats {
        val spoken = SessionResultStore(context).all().map { LocalDate.parse(it.date) to it.xp }
        return StudyStats.of(spoken + ReviewLog(context).all(), today)
    }
}
