package com.example.studyheros.data

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import com.example.studyheros.data.db.AppDatabase
import com.example.studyheros.data.db.DayXpEntity
import com.example.studyheros.data.db.ProgressEntity
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.Progress
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

/**
 * Dữ liệu học tập lưu theo tài khoản: bảng trong database có cột owner ("u_<uid>" hoặc "guest").
 * Khách bị xoá dữ liệu mỗi lần mở app, nên thẻ/từ vựng của khách chỉ sống trong phiên; lịch sử bài nói, XP và streak của khách không ghi.
 */
object AccountStorage {
    private val guestPrefs = listOf("session")

    /** SharedPreferences nhỏ theo tài khoản (bài đang học dở). */
    fun prefs(context: Context, base: String): SharedPreferences {
        AuthRepository.ensureInit(context)
        return context.applicationContext.getSharedPreferences(AccountScope.storageName(base, AuthRepository.account), Context.MODE_PRIVATE)
    }

    /** Chủ sở hữu dữ liệu của tài khoản hiện tại. */
    fun owner(context: Context): String {
        AuthRepository.ensureInit(context)
        return AccountScope.owner(AuthRepository.account)
    }

    fun wipeGuestPrefs(context: Context) = guestPrefs.forEach { context.deleteSharedPreferences("${it}_${AccountScope.GUEST_SUFFIX}") }

    /** Xoá mọi dữ liệu học tập của khách trong database. */
    suspend fun wipeGuestData(context: Context) {
        val db = AppDatabase.get(context)
        val g = AccountScope.GUEST_SUFFIX
        db.withTransaction {
            db.user().run { clearCards(g); clearResults(g); clearVocabProgress(g); clearProgress(g); clearDayXp(g) }
        }
    }

    /** Chỉ tài khoản đã đăng nhập mới được lưu lịch sử học tập. */
    fun canSaveHistory(context: Context): Boolean {
        AuthRepository.ensureInit(context)
        return !AuthRepository.account.isGuest
    }
}

/** Streak, XP tổng, XP tuần và XP từng ngày của tài khoản hiện tại (bảng progress và day_xp). */
class ProgressStore(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.user()
    private val owner = AccountStorage.owner(context)

    suspend fun progress(): Progress = toProgress(dao.progress(owner), dao.dayXp(owner))

    fun observe(): Flow<Progress> = combine(dao.observeProgress(owner), dao.observeDayXp(owner), ::toProgress)

    /** Ghi một lần học/ôn; khách thì bỏ qua để không có streak hay XP. */
    suspend fun record(xp: Int, today: LocalDate = LocalDate.now(XpStreak.VN)) {
        if (!AccountStorage.canSaveHistory(context)) return
        db.withTransaction {
            val n = progress().record(xp, today)
            save(n)
        }
    }

    /** Ghi đè toàn bộ tiến độ (dùng khi nhập dữ liệu cũ hoặc đồng bộ). */
    suspend fun save(p: Progress) {
        dao.upsertProgress(
            ProgressEntity(owner, p.streak, p.lastStudy?.toString(), p.totalXp, p.weeklyXp, p.weekId, p.bestStreak, System.currentTimeMillis()),
        )
        dao.upsertDayXp(p.dayXp.map { (d, xp) -> DayXpEntity(owner, d.toString(), xp) })
    }

    companion object {
        fun toProgress(e: ProgressEntity?, days: List<DayXpEntity>) = Progress(
            e?.streak ?: 0, e?.lastStudy?.let(LocalDate::parse), e?.totalXp ?: 0, e?.weeklyXp ?: 0, e?.weekId, e?.bestStreak ?: 0,
            days.associate { LocalDate.parse(it.date) to it.xp },
        )
    }
}
