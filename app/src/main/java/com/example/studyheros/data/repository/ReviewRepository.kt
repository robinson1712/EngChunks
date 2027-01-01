package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlinx.coroutines.flow.combine

/** Phần Ôn tập của tài khoản hiện tại: các từ cần ôn, ghi lại lịch ôn và XP. */
// AI GỌI: ReviewHomeViewModel (observeQueue), ReviewSessionViewModel (queue, answer), HomeViewModel (observeDueCount),
//         ReminderWorker (dueCount), LockScreenNotifier (answer)
// ĐỌC/GHI: qua ScheduleStore (bảng vocab_progress), VocabPickStore (vocab_picks), ProgressStore (progress, day_xp).
//          UserSync đồng bộ vocab_progress, progress, day_xp lên Firestore; vocab_picks chỉ ở máy
// LUẬT DÙNG (domain): ReviewPlan (chọn và xếp thẻ), SpacedRepetition (có được XP không), XpStreak (số XP)
class ReviewRepository(private val context: Context) {
    private val schedules = ScheduleStore(context)
    private val picks = VocabPickStore(context)

    /** [xp] nhận được và lịch của từ có đổi không. */
    data class Answered(val xp: Int, val changed: Boolean)

    /** Các mục của một nhánh, theo thứ tự ôn. */
    suspend fun queue(mode: ReviewMode, today: LocalDate): List<ReviewItem> = withContext(Dispatchers.IO) {
        val words = VocabRepository.all(context)
        when (mode) {
            ReviewMode.SMART -> ReviewPlan.smart(words, schedules.all(), today)
            ReviewMode.PICKED -> {
                val byId = words.associateBy { it.id }
                ReviewPlan.picked(picks.all().mapNotNull { byId[it] }, schedules.all(), today)
            }
        }
    }

    suspend fun dueCount(today: LocalDate): Int = queue(ReviewMode.SMART, today).size

    /** Hàng đợi của nhánh app gợi ý, phát lại mỗi khi tiến độ hoặc bộ từ đổi; cùng thứ tự với [queue]. */
    fun observeQueue(today: LocalDate): Flow<List<ReviewItem>> =
        combine(schedules.observe(), VocabRepository.observe(context)) { all, words -> ReviewPlan.smart(words, all, today) }

    fun observeDueCount(today: LocalDate): Flow<Int> = observeQueue(today).map { it.size }

    /**
     * Ghi kết quả ôn một mục. XP theo [SpacedRepetition.earnsXp]; streak được giữ kể cả khi không có XP.
     * [again] = gặp lại mục này lần nữa trong cùng một phiên (xem [SpacedRepetition.drill]).
     */
    suspend fun answer(item: ReviewItem, remembered: Boolean, today: LocalDate, again: Boolean = false): Answered {
        val id = item.word.id
        val change = schedules.answer(mapOf(id to Recall.of(remembered)), today, drill = again).getValue(id)
        val xp = if (SpacedRepetition.earnsXp(change.before, today)) XpStreak.reviewXp(1) else 0
        ProgressStore(context).record(xp, today)
        return Answered(xp, change.before != change.after)
    }
}
