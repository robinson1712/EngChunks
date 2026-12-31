package com.example.studyheros.data.repository

import com.example.studyheros.data.remote.await
import android.content.Context
import com.example.studyheros.domain.Account
import com.example.studyheros.domain.LeaderEntry
import com.example.studyheros.domain.Leaderboard
import com.example.studyheros.domain.RankedEntry
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.withTimeoutOrNull
import com.example.studyheros.data.remote.Cloud

data class LeaderboardData(
    val weekId: String,
    val rows: List<RankedEntry>,
    val myXp: Int,
    val myRank: Int?,
    /** true: máy chủ chưa trả lời, đang xem bản đã lưu trên máy. */
    val fromCache: Boolean,
    /** Lần cuối lấy được từ máy chủ (millis), null nếu chưa bao giờ. */
    val loadedAt: Long?,
)

/**
 * Đọc bảng xếp hạng tuần `leaderboard/{tuần}/entries`, sắp theo `xp` giảm dần, lấy top 20 (index một trường `xp`).
 * Mất mạng thì Firestore trả bản lưu trong bộ nhớ đệm trên máy (dữ liệu gần nhất đã xem).
 */
// AI GỌI: LeaderboardViewModel
// ĐỌC/GHI: chỉ đọc Firestore leaderboard/{tuần}/entries; ghi giờ tải gần nhất vào SharedPreferences "leaderboard".
//          Điểm lên bảng do UserSync ghi.
// LUẬT DÙNG (domain): Leaderboard (xếp hạng, tính hạng của mình)
object LeaderboardRepository {
    private const val PREFS = "leaderboard"
    private const val SERVER_TIMEOUT_MS = 10_000L

    suspend fun load(context: Context, weekId: String, me: Account, myXp: Int): Result<LeaderboardData> = runCatching {
        val app = context.applicationContext
        val uid = me.uid ?: error("Đăng nhập để xem bảng xếp hạng")
        val db = Cloud.firestore(app) ?: error("Chưa kết nối được máy chủ")
        val entries = db.collection("leaderboard").document(weekId).collection("entries")
        val top = entries.orderBy("xp", Query.Direction.DESCENDING).limit(Leaderboard.TOP.toLong())

        // hỏi máy chủ trước, quá 10 giây hoặc mất mạng thì dùng bộ nhớ đệm
        val server = if (Cloud.online(app)) withTimeoutOrNull(SERVER_TIMEOUT_MS) { runCatching { top.get(Source.SERVER).await() }.getOrNull() } else null
        val snap: QuerySnapshot = server ?: top.get(Source.CACHE).await()
        val fromCache = snap.metadata.isFromCache
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!fromCache) prefs.edit().putLong("loaded_$weekId", System.currentTimeMillis()).apply()

        val list = snap.documents.mapNotNull { d ->
            val xp = d.getLong("xp")?.toInt() ?: return@mapNotNull null
            LeaderEntry(d.id, d.getString("displayName").orEmpty().ifEmpty { "Bạn học" }, d.getString("photoUrl"), xp)
        }
        val rows = Leaderboard.rank(list, LeaderEntry(uid, me.displayName, me.photoUrl, myXp))
        // mình ngoài top: đếm số người hơn điểm để biết hạng, chỉ làm được khi có máy chủ
        val higher = if (rows.none { it.isMe } && myXp > 0 && !fromCache) {
            runCatching { entries.whereGreaterThan("xp", myXp).count().get(AggregateSource.SERVER).await().count }.getOrNull()
        } else null
        LeaderboardData(weekId, rows, myXp, Leaderboard.myRank(rows, myXp, higher), fromCache, prefs.getLong("loaded_$weekId", 0).takeIf { it > 0 })
    }
}
