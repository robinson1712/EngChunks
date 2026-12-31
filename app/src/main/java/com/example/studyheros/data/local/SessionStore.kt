package com.example.studyheros.data.local

import android.content.Context
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.LessonSessionEntity
import com.example.studyheros.domain.LessonSession
import com.example.studyheros.domain.LessonStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Lượt học đang dở của tài khoản hiện tại (bảng lesson_session, mỗi tài khoản một dòng). Rời bài về Trang chủ thì vẫn giữ
 * để hiện thẻ "Tiếp tục bài đang học"; học xong (màn kết quả) thì xoá.
 */
// AI GỌI: LessonViewModel (load, save, clear), UserStatsRepository (observe, cho thẻ học tiếp ở Trang chủ), LegacyPrefsImport (toEntity)
// ĐỌC/GHI: bảng lesson_session (Room), chỉ ở trên máy, không lên Firestore
// LUẬT DÙNG (domain): LessonSession (dữ liệu của một lượt đang dở)
class SessionStore(context: Context) {
    private val dao = AppDatabase.get(context).user()
    private val owner = AccountStorage.owner(context)

    suspend fun load(): LessonSession? = dao.lessonSession(owner)?.let(::toModel)

    fun observe(): Flow<LessonSession?> = dao.observeLessonSession(owner).map { it?.let(::toModel) }

    suspend fun save(s: LessonSession) = dao.upsertLessonSession(toEntity(owner, s, System.currentTimeMillis()))

    suspend fun setInLesson(inLesson: Boolean) = dao.setInLesson(owner, inLesson)

    suspend fun clear() = dao.clearLessonSession(owner)

    companion object {
        fun toEntity(owner: String, s: LessonSession, at: Long): LessonSessionEntity {
            val (games, scores) = LessonSessionCodec.encodeRun(s.run)
            return LessonSessionEntity(
                owner, s.questionId, s.chunkIds, s.step.name, s.inLesson, games, scores, LessonSessionCodec.encodeProgress(s.progress), at,
                LessonSessionCodec.encodeRecalls(s.run.recalls),
            )
        }

        /** null nếu dòng hỏng (bước không còn tồn tại). */
        fun toModel(e: LessonSessionEntity): LessonSession? {
            val step = LessonStep.entries.firstOrNull { it.name == e.step } ?: return null
            val run = LessonSessionCodec.decodeRun(e.games, e.scores).copy(recalls = LessonSessionCodec.decodeRecalls(e.recalls))
            return LessonSession(e.questionId, e.chunkIds, step, run, LessonSessionCodec.decodeProgress(e.progress), e.inLesson)
                .takeIf { it.step == LessonStep.CHUNKS || it.chunkIds.isNotEmpty() }
        }
    }
}
