package com.example.studyheros.ui.review

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.data.repository.ReviewRepository
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.ReviewGames
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewRound
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.TypingProgress
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * [items] = các từ của lượt; [round] = đang ở màn nào và kết quả từng từ; [rest] = số từ còn lại ngoài lượt này.
 * [progress], [typing] = tiến độ trong màn đang chơi (Gõ chữ dùng [typing], trò khác dùng [progress]).
 * [schedules] = lịch mới của các từ đã ghi; [xp] = XP đã nhận; [changed] = đã có từ đổi lịch; [writing] = số lần ghi chưa xong.
 */
data class ReviewGameUiState(
    val mode: ReviewMode, val items: List<ReviewItem>, val round: ReviewRound, val rest: Int,
    val sameMeaning: Map<Int, List<VocabEntry>> = emptyMap(),
    val progress: GameProgress = GameProgress(), val typing: TypingProgress = TypingProgress(),
    val schedules: Map<Int, SpacedRepetition.Schedule> = emptyMap(),
    val xp: Int = 0, val changed: Boolean = false, val writing: Int = 0,
) {
    /** Số từ còn để ôn tiếp: App gợi ý tính cả từ của lượt này vẫn đến hạn vào ngày [today] (AC-29), Từ bạn chọn chỉ tính [rest]. */
    fun remaining(today: LocalDate): Int = rest + if (mode != ReviewMode.SMART) 0 else items.count { item ->
        val s = schedules[item.word.id] ?: item.schedule
        s != null && SpacedRepetition.isDue(s, today)
    }
}

/** Một lượt Ôn tập toàn diện, Nối từ hoặc Gõ chữ: chọn từ, xếp màn chơi, giữ tiến độ và ghi lịch ôn từng từ. */
// PHỤC VỤ MÀN: lượt ôn bằng trò chơi (ReviewGameScreen)
// GỌI: ReviewRepository lấy danh sách của nhánh, ghi lịch ôn và XP; VocabRepository và ScheduleStore lấy từ đệm
// STATE: xem ReviewGameUiState ở trên; state null = đang tải
// LUẬT DÙNG (domain): ReviewGames (chọn từ, xếp màn chơi), ReviewRound (lúc nào ghi lịch)
class ReviewGameViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ReviewRepository(app)
    private var mode: ReviewMode? = null
    private var style = ReviewStyle.FULL
    /** Id các từ bị bỏ tick ở App gợi ý. */
    private var skipped = emptySet<Int>()
    /** Id các từ đã gặp từ lúc vào cách ôn này. */
    private var seen = emptySet<Int>()
    private var loading: Job? = null
    /** Lần ghi gần nhất; các lần ghi nối đuôi nhau nên đợi nó là đợi hết. */
    private var lastWrite: Job? = null
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    private val _state = MutableStateFlow<ReviewGameUiState?>(null)

    /** null = đang tải. */
    val state: StateFlow<ReviewGameUiState?> = _state.asStateFlow()

    /** Bắt đầu lượt đầu tiên; gọi lại khi xoay màn hình thì giữ lượt đang ôn. */
    // Gọi khi: màn lượt ôn mở ra | Đọc: qua restart | Ghi: không
    fun start(mode: ReviewMode, style: ReviewStyle, skipped: Set<Int> = emptySet()) {
        if (this.mode != null) return
        this.mode = mode
        this.style = style
        this.skipped = skipped
        restart()
    }

    /** Lượt kế tiếp cùng nhánh, cùng cách ôn; đợi ghi xong lượt trước rồi mới lấy từ. */
    // Gọi khi: mở màn, nút "Ôn tiếp" hoặc "Ôn lại lượt nữa" | Đọc: ReviewRepository.queue, mọi từ và lịch ôn | Ghi: không
    fun restart() {
        val m = mode ?: return
        // bấm nút hai lần thì lượt thứ hai sẽ bỏ qua luôn các từ của lượt thứ nhất
        if (loading?.isActive == true) return
        _state.value = null
        loading = viewModelScope.launch {
            // lấy danh sách trước khi ghi xong thì thiếu từ vừa trả lời sai
            lastWrite?.join()
            val queue = repo.queue(m, today, skipped)
            val batch = ReviewGames.batch(m, queue, seen, style.batchSize)
            seen = batch.seen
            val words = batch.items.map { it.word }
            _state.value = withContext(Dispatchers.IO) {
                val all = VocabRepository.all(getApplication())
                val learned = ScheduleStore(getApplication()).all().keys
                val mine = words.mapTo(HashSet()) { it.id }
                // từ đệm: ưu tiên từ đã học, rồi mới tới từ chưa học
                val (known, unknown) = all.filter { it.id !in mine }.partition { it.id in learned }
                val stages = ReviewGames.plan(style, words, known.shuffled() + unknown.shuffled())
                ReviewGameUiState(m, batch.items, ReviewRound(style, stages), batch.rest, Vocab.sameMeaning(words, all))
            }
        }
    }

    // [at] = màn chơi lúc gọi (ReviewRound.at): bấm nhanh hai lần thì lần sau tới từ màn đã qua nên bị bỏ (AC-27)
    // Gọi khi: tiến độ trong Nối từ, Điền cụm, Ghép câu, Luyện nói đổi | Ghi: không (chỉ đổi state)
    fun saveProgress(at: Int, p: GameProgress) {
        _state.update { if (it == null || it.round.at != at) it else it.copy(progress = p) }
    }

    // Gọi khi: tiến độ Gõ chữ đổi | Ghi: không (chỉ đổi state)
    fun saveTyping(at: Int, p: TypingProgress) {
        _state.update { if (it == null || it.round.at != at) it else it.copy(typing = p) }
    }

    // Gọi khi: trả lời một từ trong màn chơi | Ghi: theo ReviewRound.answered
    fun answered(at: Int, id: Int, recall: Recall) {
        val s = current(at) ?: return
        val next = s.round.answered(id, recall)
        _state.update { it?.copy(round = next.round, writing = it.writing + next.writes.size) }
        next.writes.forEach(::write)
    }

    // Gọi khi: xong hoặc bỏ qua một màn chơi | Ghi: theo ReviewRound.finishStage
    fun finishStage(at: Int) {
        val s = current(at) ?: return
        val next = s.round.finishStage()
        _state.update { it?.copy(round = next.round, writing = it.writing + next.writes.size, progress = GameProgress(), typing = TypingProgress()) }
        next.writes.forEach(::write)
    }

    private fun current(at: Int) = _state.value?.takeIf { it.round.at == at && !it.round.done }

    // Ghi: ReviewRepository.answer (vocab_progress, progress, day_xp). Ghi ở phạm vi app để rời màn ngay vẫn lưu đủ
    private fun write(w: ReviewRound.Write) {
        val previous = lastWrite
        lastWrite = AppScope.launch {
            previous?.join()
            val r = repo.answer(w.id, w.recall, today, w.drill)
            _state.update {
                it?.copy(schedules = it.schedules + (w.id to r.schedule), xp = it.xp + r.xp, changed = it.changed || r.changed, writing = it.writing - 1)
            }
        }
    }
}
