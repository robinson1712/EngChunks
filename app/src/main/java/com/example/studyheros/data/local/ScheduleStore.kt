package com.example.studyheros.data.local

import android.content.Context
import androidx.room.withTransaction
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.SavedSchedule
import com.example.studyheros.domain.SpacedRepetition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

/** Lịch ôn của tài khoản hiện tại (bảng vocab_progress), khoá là id từ (xem [com.example.studyheros.domain.VocabIds]). */
// AI GỌI: LessonViewModel, LessonChunkPickerViewModel, FlashCardViewModel, ReviewHomeViewModel, ReviewWordPickerViewModel, ReviewRepository, LockScreenWorker
//         (OldCardImport và Migration10To11 chỉ mượn hai hàm đổi kiểu saved, toEntity)
// ĐỌC/GHI: bảng vocab_progress (Room); UserSync đồng bộ bảng này lên Firestore khi đã đăng nhập
// LUẬT DÙNG (domain): SpacedRepetition (tính lịch mới từ lịch cũ và kết quả trả lời)
class ScheduleStore(context: Context) {
    private val db = AppDatabase.get(context)
    private val dao = db.user()
    private val owner = AccountStorage.owner(context)

    /** Lịch trước và sau một lần chấm; [before] = null khi từ chưa có lịch. */
    data class Change(val before: SpacedRepetition.Schedule?, val after: SpacedRepetition.Schedule)

    /** Lịch của mọi từ đã học. */
    suspend fun all(): Map<Int, SpacedRepetition.Schedule> = schedules(dao.vocabProgress(owner))

    fun observe(): Flow<Map<Int, SpacedRepetition.Schedule>> = dao.observeVocabProgress(owner).map(::schedules)

    /**
     * Ghi kết quả từng từ trong một transaction, không đụng tới XP và streak. [drill] = luyện (Flash card, Ôn luyện toàn diện, lượt
     * "Gặp lại lần nữa", xem [SpacedRepetition.drill]); false = ôn thật ([SpacedRepetition.practice]).
     */
    suspend fun answer(answers: Map<Int, Recall>, today: LocalDate, drill: Boolean): Map<Int, Change> = db.withTransaction {
        answers.mapValues { (id, recall) ->
            update(id) { if (drill) SpacedRepetition.drill(it, recall, today) else SpacedRepetition.practice(it, recall, today) }
        }
    }

    /** Ghi kết quả sau khi xong bài chủ đề ([SpacedRepetition.learn]); giá trị null = từ không được trả lời ở trò nào. */
    suspend fun learn(words: Map<Int, Recall?>, today: LocalDate): Unit = db.withTransaction {
        words.forEach { (id, recall) -> update(id) { SpacedRepetition.learn(it, recall, today) } }
    }

    /** Lịch không đổi thì không ghi, để giữ lúc ghi và không đè bản mới hơn từ máy khác khi đồng bộ. Nơi gọi mở sẵn transaction. */
    private suspend fun update(id: Int, next: (SpacedRepetition.Schedule?) -> SpacedRepetition.Schedule): Change {
        val before = dao.vocabProgressOf(owner, id)?.saved()?.schedule
        val after = next(before)
        if (after != before) dao.upsertVocabProgress(listOf(SavedSchedule(after, System.currentTimeMillis()).toEntity(owner, id)))
        return Change(before, after)
    }

    private fun schedules(rows: List<VocabProgressEntity>) = rows.associate { it.vocabId to it.saved().schedule }

    companion object {
        fun VocabProgressEntity.saved() = SavedSchedule(
            SpacedRepetition.Schedule(
                level, LocalDate.parse(nextReview), mastered, lapses, lapsedAt?.let(LocalDateTime::parse), levelSince?.let(LocalDate::parse),
            ),
            updatedAt,
        )

        fun SavedSchedule.toEntity(owner: String, vocabId: Int) = VocabProgressEntity(
            owner, vocabId, schedule.level, schedule.nextReview.toString(), schedule.mastered, at, schedule.lapses,
            schedule.lapsedAt?.toString(), schedule.since?.toString(),
        )
    }
}
