package com.example.studyheros.data

import android.content.Context
import android.content.SharedPreferences
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.Progress
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate

/**
 * Nơi lưu dữ liệu học tập theo tài khoản: mỗi tài khoản một tệp riêng. Khách dùng tệp "_guest" và bị xoá
 * mỗi lần mở app, nên thẻ/từ vựng của khách chỉ sống trong phiên; lịch sử bài nói, XP và streak của khách không ghi.
 */
object AccountStorage {
    private val bases = listOf("cards", "session_results", "vocab_progress", "progress", "session")

    fun prefs(context: Context, base: String): SharedPreferences {
        AuthRepository.ensureInit(context)
        return context.applicationContext.getSharedPreferences(AccountScope.storageName(base, AuthRepository.account), Context.MODE_PRIVATE)
    }

    fun wipeGuest(context: Context) = bases.forEach { context.deleteSharedPreferences("${it}_${AccountScope.GUEST_SUFFIX}") }

    /** Chỉ tài khoản đã đăng nhập mới được lưu lịch sử học tập. */
    fun canSaveHistory(context: Context): Boolean {
        AuthRepository.ensureInit(context)
        return !AuthRepository.account.isGuest
    }
}

// shortcut: SharedPreferences theo tài khoản, chưa đồng bộ lên Firestore; thêm khi làm việc 19 (users/{uid}).
class ProgressStore(private val context: Context) {
    fun progress(): Progress {
        val p = AccountStorage.prefs(context, "progress")
        return Progress(
            p.getInt("streak", 0), p.getString("last", null)?.let(LocalDate::parse),
            p.getInt("total", 0), p.getInt("weekly", 0), p.getString("week", null), p.getInt("best", 0),
            Progress.decodeDays(p.getString("days", null)),
        )
    }

    /** Ghi một lần học/ôn; khách thì bỏ qua để không có streak hay XP. */
    fun record(xp: Int, today: LocalDate = LocalDate.now(XpStreak.VN)) {
        if (!AccountStorage.canSaveHistory(context)) return
        val n = progress().record(xp, today)
        AccountStorage.prefs(context, "progress").edit().putInt("streak", n.streak).putString("last", n.lastStudy.toString())
            .putInt("total", n.totalXp).putInt("weekly", n.weeklyXp).putString("week", n.weekId).putInt("best", n.bestStreak)
            .putString("days", Progress.encodeDays(n.dayXp)).apply()
    }
}
