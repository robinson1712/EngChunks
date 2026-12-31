package com.example.studyheros.data.repository

import android.content.Context
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Phần Ôn tập của tài khoản hiện tại: gộp thẻ sổ tay với từ vựng đã học/tự chọn, ghi lại lịch ôn và XP. */
class ReviewRepository(private val context: Context) {
    private val cards = CardStore(context)
    private val progress = VocabProgressStore(context)
    private val picks = VocabPickStore(context)

    /** Các mục của một nhánh, theo thứ tự ôn. */
    suspend fun queue(mode: ReviewMode, today: LocalDate): List<ReviewItem> = withContext(Dispatchers.IO) {
        val words = VocabRepository.all(context).associateBy { it.id }
        when (mode) {
            ReviewMode.SMART -> ReviewPlan.smart(cards.due(today), words, progress.all(), today)
            ReviewMode.PICKED -> ReviewPlan.picked(picks.all().mapNotNull { words[it] }, progress.all(), today)
        }
    }

    suspend fun dueCount(today: LocalDate): Int = ReviewPlan.smartCount(cards.due(today).map { it.id }.toSet(), VocabRepository.all(context), progress.all(), today)

    /** Hàng đợi của nhánh app gợi ý, phát lại mỗi khi thẻ hoặc tiến độ đổi; cùng thứ tự với [queue]. */
    fun observeQueue(today: LocalDate): Flow<List<ReviewItem>> =
        combine(cards.observeDueIds(today), progress.observe()) { _, p ->
            // đọc lại thẻ bằng đúng truy vấn của queue để hai bên cùng thứ tự khi các mục ngang nhau
            ReviewPlan.smart(cards.due(today), VocabRepository.all(context).associateBy { it.id }, p, today)
        }

    fun observeDueCount(today: LocalDate): Flow<Int> =
        combine(cards.observeDueIds(today), progress.observe()) { ids, p -> ReviewPlan.smartCount(ids, VocabRepository.all(context), p, today) }

    /**
     * Ghi kết quả ôn một mục, trả về XP nhận được: chỉ thẻ/từ đến hạn hoặc từ mới học có XP, ôn thêm nhiều lần không cộng dồn
     * (thẻ mới không có XP để tạo thẻ hàng loạt không cày được điểm). Thẻ đã bị xoá thì không ghi gì.
     * [again] = gặp lại mục này lần nữa trong cùng một phiên (xem [SpacedRepetition.drill]).
     * Thẻ hoặc từ đã sai trong hôm nay thì không có XP, để không cố ý làm sai rồi ôn lại lấy điểm.
     */
    suspend fun answer(item: ReviewItem, remembered: Boolean, today: LocalDate, again: Boolean = false): Int {
        val recall = Recall.of(remembered)
        val old = item.vocab?.let { progress.schedule(it.id) }
        val before = item.card?.let { cards.review(it.id, recall, today, again) }
        if (item.vocab == null && before == null) return 0
        // mục "Từ bạn chọn" và màn hình khoá không kèm thẻ, nhưng thẻ của từ đó có thể vừa sai hôm nay
        val card = before ?: item.vocab?.let { cards.schedule(Notebook.vocabId(it)) }
        val lapsedToday = card?.lapsedOn(today) == true || old?.lapsedOn(today) == true
        val earns = !lapsedToday && (before != null && SpacedRepetition.isDue(before, today) ||
            item.vocab != null && (old == null || SpacedRepetition.isDue(old, today)))
        val xp = if (earns) XpStreak.reviewXp(1) else 0
        if (item.vocab != null) progress.review(listOf(item.vocab.id), recall, today, drill = again, xp = xp)
        else ProgressStore(context).record(xp, today)
        return xp
    }
}
