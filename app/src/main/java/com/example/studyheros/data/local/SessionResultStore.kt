package com.example.studyheros.data.local

import android.content.Context
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.SessionResultEntity
import com.example.studyheros.domain.SessionResult
import java.util.UUID

/** Lịch sử lượt học của tài khoản hiện tại (bảng session_results). Khách không được lưu. */
// AI GỌI: LessonViewModel.finish (add), LegacyPrefsImport (toEntity)
// ĐỌC/GHI: bảng session_results (Room); UserSync đồng bộ lên users/{uid}/results (nó đọc thẳng DAO, không qua lớp này)
// LUẬT DÙNG (domain): SessionResult (một lượt đã học xong)
class SessionResultStore(private val context: Context) {
    private val dao = AppDatabase.get(context).user()
    private val owner = AccountStorage.owner(context)

    suspend fun all(): List<SessionResult> = dao.results(owner).map(::toResult)

    suspend fun add(r: SessionResult) {
        if (!AccountStorage.canSaveHistory(context)) return // khách không lưu lịch sử
        dao.insertResults(listOf(toEntity(owner, r, UUID.randomUUID().toString(), System.currentTimeMillis())))
    }

    companion object {
        fun toEntity(owner: String, r: SessionResult, id: String, createdAt: Long) = SessionResultEntity(
            id, owner, r.questionId, r.transcript, r.usedChunkIds, r.gameResults.joinToString(",") { if (it) "1" else "0" },
            r.xp, r.date, r.scores.joinToString(",") { (it ?: -1).toString() }, createdAt,
        )

        fun toResult(e: SessionResultEntity) = SessionResult(
            e.questionId, e.transcript, e.usedChunkIds,
            e.gameResults.split(',').filter { it.isNotEmpty() }.map { it == "1" },
            e.xp, e.date,
            e.scores.split(',').filter { it.isNotEmpty() }.map { s -> s.toInt().takeIf { it >= 0 } },
        )
    }
}
