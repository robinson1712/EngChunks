package com.example.studyheros.data.local

import android.content.Context

import androidx.room.withTransaction
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.DayXpEntity
import com.example.studyheros.data.local.db.ProgressEntity
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.Progress
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import com.example.studyheros.data.repository.AuthRepository

/**
 * Dữ liệu học tập lưu theo tài khoản: bảng trong database có cột owner ("u_<uid>" hoặc "guest").
 * Khách bị xoá dữ liệu mỗi lần mở app, nên từ vựng của khách chỉ sống trong phiên; lịch sử bài nói, XP và streak của khách không ghi.
 */
// AI GỌI: AppStartup (xoá dữ liệu khách), các Store, VocabRepository, FlashCardViewModel, ReminderWorker
// ĐỌC/GHI: UserDao, xoá các bảng dữ liệu người học có owner = guest
// LUẬT DÙNG (domain): AccountScope (tên owner)
object AccountStorage {
    /** Chủ sở hữu dữ liệu của tài khoản hiện tại. */
    fun owner(context: Context): String {
        AuthRepository.ensureInit(context)
        return AccountScope.owner(AuthRepository.account)
    }

    /** Xoá mọi dữ liệu học tập của khách trong database. */
    suspend fun wipeGuestData(context: Context) {
        val db = AppDatabase.get(context)
        val g = AccountScope.GUEST_SUFFIX
        db.withTransaction {
            db.user().run { clearResults(g); clearVocabProgress(g); clearVocabPicks(g); clearProgress(g); clearDayXp(g); clearLessonSession(g) }
        }
    }

    /** Chỉ tài khoản đã đăng nhập mới được lưu lịch sử học tập. */
    fun canSaveHistory(context: Context): Boolean {
        AuthRepository.ensureInit(context)
        return !AuthRepository.account.isGuest
    }
}

/** Streak, XP tổng, XP tuần và XP từng ngày của tài khoản hiện tại (bảng progress và day_xp). */
// AI GỌI: ReviewRepository, LessonViewModel, FlashCardViewModel (record); UserStatsRepository (observe);
//         LeaderboardViewModel, ReminderWorker (progress); UserSync (progress, save)
// ĐỌC/GHI: UserDao, bảng progress và day_xp
// LUẬT DÙNG (domain): Progress.record (streak, XP)
//
// LUỒNG STREAK, ĐỌC TỪ ĐÂY
//   ① vào bài, học, ôn -> record()                       (file này)
//   ② lưu vào máy      -> save() ghi Room                 (file này)
//   ③ màn hình tự đổi  -> observe() -> UserStatsRepository.observe()
//   ④ khớp với server  -> UserSync.sync()                 (data/sync/UserSync.kt)
// Màn hình chỉ đọc Room, không đọc thẳng Firestore. UserSync lo cho Room và Firestore khớp nhau.
class ProgressStore(private val context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.user()
    private val owner = AccountStorage.owner(context)

    suspend fun progress(): Progress = toProgress(dao.progress(owner), dao.dayXp(owner))

    // ③ Room đổi (do ② hoặc ④) thì phát số mới. Nơi nhận: UserStatsRepository.observe().
    fun observe(): Flow<Progress> = combine(dao.observeProgress(owner), dao.observeDayXp(owner), ::toProgress)

    /** Ghi một lần học/ôn; khách thì bỏ qua để không có streak hay XP. */
    suspend fun record(xp: Int, today: LocalDate = LocalDate.now(XpStreak.VN)) {
        if (!AccountStorage.canSaveHistory(context)) return
        // ① Tính streak, XP mới từ số đang có. Gọi từ bài học, Ôn tập và Flash card.
        db.withTransaction {
            val n = progress().record(xp, today)
            save(n)
        }
    }

    /** Ghi đè toàn bộ tiến độ (dùng khi nhập dữ liệu cũ hoặc đồng bộ). */
    suspend fun save(p: Progress) {
        // ② Ghi vào Room. Bảng đổi thì màn hình tự cập nhật (③) và UserSync.watch hẹn đồng bộ (④).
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
