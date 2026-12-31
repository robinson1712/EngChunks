package com.example.studyheros.data.sync

import com.example.studyheros.data.local.db.CardEntity
import com.example.studyheros.data.local.db.SessionResultEntity
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.domain.Progress
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate

/** Tiến độ đọc từ hồ sơ `users/{uid}` trên Firestore. */
data class RemoteProgress(
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val totalXp: Int = 0,
    val weeklyXp: Int = 0,
    val weekId: String? = null,
    val lastStudy: LocalDate? = null,
)

/** Kết quả gộp một loại dữ liệu: [toLocal] ghi vào Room, [toRemote] gửi lên Firestore. */
data class Diff<T>(val toLocal: List<T>, val toRemote: List<T>)

/**
 * Luật gộp dữ liệu học tập giữa máy và Firestore (dùng khi đăng nhập trên máy mới, học trên nhiều máy, học lúc mất mạng):
 * - thẻ sổ tay, tiến độ từ vựng: bản có updatedAt lớn hơn thắng; thẻ đã xoá cũng là một bản (deleted) nên việc xoá được đồng bộ;
 * - số lần sai không có trên máy chủ: nhận bản từ máy chủ mà vẫn ở mức 0 và chưa thuộc thì giữ số đang có trên máy, lên mức rồi thì về 0;
 * - lịch sử lượt học: chỉ thêm, hợp hai phía theo id;
 * - XP theo ngày: lấy số lớn hơn mỗi ngày;
 * - streak: theo phía học gần nhất; XP tổng và kỷ lục: lấy số lớn hơn; XP tuần: cùng tuần lấy lớn hơn, khác tuần lấy tuần mới hơn.
 */
object UserSyncMerge {
    fun cards(local: List<CardEntity>, remote: List<CardEntity>): Diff<CardEntity> {
        val diff = byUpdatedAt(local, remote, CardEntity::id, CardEntity::updatedAt)
        val mine = local.associateBy { it.id }
        return diff.copy(toLocal = diff.toLocal.map { r ->
            val kept = mine[r.id]?.takeIf { r.level == 0 && !r.mastered }
            r.copy(lapses = kept?.lapses ?: 0, lapsedAt = kept?.lapsedAt)
        })
    }

    fun vocab(local: List<VocabProgressEntity>, remote: List<VocabProgressEntity>): Diff<VocabProgressEntity> {
        val diff = byUpdatedAt(local, remote, { it.vocabId.toString() }, VocabProgressEntity::updatedAt)
        val mine = local.associateBy { it.vocabId }
        return diff.copy(toLocal = diff.toLocal.map { r ->
            val kept = mine[r.vocabId]?.takeIf { r.level == 0 && !r.mastered }
            r.copy(lapses = kept?.lapses ?: 0, lapsedAt = kept?.lapsedAt)
        })
    }

    fun results(local: List<SessionResultEntity>, remote: List<SessionResultEntity>): Diff<SessionResultEntity> {
        val l = local.map { it.id }.toSet()
        val r = remote.map { it.id }.toSet()
        return Diff(remote.filter { it.id !in l }, local.filter { it.id !in r })
    }

    fun days(local: Map<LocalDate, Int>, remote: Map<LocalDate, Int>): Diff<Pair<LocalDate, Int>> = Diff(
        remote.filter { (d, xp) -> (local[d] ?: -1) < xp }.toList(),
        local.filter { (d, xp) -> (remote[d] ?: -1) < xp }.toList(),
    )

    /** Tiến độ sau khi gộp (chưa gồm dayXp, gộp riêng bằng [days]). */
    fun progress(local: Progress, remote: RemoteProgress?): Progress {
        if (remote == null) return local
        val streakFromRemote = when {
            remote.lastStudy == null -> false
            local.lastStudy == null -> true
            remote.lastStudy.isAfter(local.lastStudy) -> true
            remote.lastStudy == local.lastStudy -> remote.streak > local.streak
            else -> false
        }
        val (weekId, weekly) = when {
            remote.weekId == null -> local.weekId to local.weeklyXp
            local.weekId == null -> remote.weekId to remote.weeklyXp
            remote.weekId == local.weekId -> local.weekId to maxOf(local.weeklyXp, remote.weeklyXp)
            remote.weekId > local.weekId -> remote.weekId to remote.weeklyXp
            else -> local.weekId to local.weeklyXp
        }
        return local.copy(
            streak = if (streakFromRemote) remote.streak else local.streak,
            lastStudy = if (streakFromRemote) remote.lastStudy else local.lastStudy,
            totalXp = maxOf(local.totalXp, remote.totalXp),
            bestStreak = maxOf(local.bestStreak, remote.bestStreak),
            weeklyXp = weekly,
            weekId = weekId,
        )
    }

    /**
     * Các giá trị XP tuần cần ghi lần lượt để đi từ [from] lên [to], mỗi lần tăng ≤ [XpStreak.MAX_WEEKLY_WRITE]
     * (Security Rules chặn lần ghi tăng quá 100). Rỗng nếu không cần ghi.
     */
    fun weeklySteps(from: Int, to: Int, max: Int = XpStreak.MAX_WEEKLY_WRITE): List<Int> {
        if (to <= from) return emptyList()
        return generateSequence(from) { it + max }.drop(1).takeWhile { it < to }.toList() + to
    }

    private fun <T> byUpdatedAt(local: List<T>, remote: List<T>, id: (T) -> String, at: (T) -> Long): Diff<T> {
        val l = local.associateBy(id)
        val r = remote.associateBy(id)
        return Diff(
            remote.filter { x -> l[id(x)]?.let { at(it) < at(x) } ?: true },
            local.filter { x -> r[id(x)]?.let { at(it) < at(x) } ?: true },
        )
    }
}
