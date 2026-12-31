package com.example.studyheros.ui.lesson

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.SessionResultStore
import com.example.studyheros.data.local.SessionStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.repository.CardStudyRepository
import com.example.studyheros.domain.CardStudy
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.domain.FullPractice
import com.example.studyheros.domain.VocabIds
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonSession
import com.example.studyheros.domain.LessonStep
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.SessionRules
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Lượt học đang làm của tài khoản hiện tại: câu hỏi, cụm đã chọn, bước đang làm, kết quả các bài đã xong và tiến độ trong bài.
 * Mỗi thay đổi được ghi ngay vào bảng lesson_session, nên xoay màn hình (ViewModel còn sống) hay tắt hẳn app
 * (đọc lại từ database) đều mở lại đúng câu đang làm.
 */
class LessonViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app)
    private val writes = Mutex()
    private val lessons = MyLessonStore(app)
    private val cards = CardStore(app)
    private val study = CardStudyRepository(app)

    /** Bài tự tạo hoặc các thẻ Sổ tay đang luyện cùng các cụm của chúng; là state để màn đang hiện vẽ lại khi đổi. */
    private var mine by mutableStateOf<Pair<Question, List<Chunk>>?>(null)

    private val _session = MutableStateFlow<LessonSession?>(null)
    val session: StateFlow<LessonSession?> = _session.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    /** Đã đọc lượt học dở từ database. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    init {
        viewModelScope.launch {
            // bài đã bị ẩn/xoá thì bỏ lượt dở
            _session.value = store.load()?.takeIf { s ->
                if (s.questionId == CardStudy.QUESTION_ID) {
                    val found = study.chunks(s.chunkIds)
                    // xoá hẳn dòng đã lưu, không thì Trang chủ vẫn hiện thẻ "Tiếp tục"
                    if (!CardStudy.playable(s.chunkIds, found)) return@takeIf false.also { store.clear() }
                    mine = CardStudy.question(s.chunkIds) to found
                    return@takeIf true
                }
                val lessonId = FullPractice.lessonId(s.questionId) ?: return@takeIf ContentRepository.question(s.questionId) != null
                val l = lessons.get(lessonId) ?: return@takeIf false
                mine = FullPractice.question(l) to FullPractice.chunks(l)
                playable(s, FullPractice.chunks(l))
            }
            _loaded.value = true
            // thẻ của lượt dở bị xoá hoặc đổi nội dung (từ bất kỳ đâu) khi đang ở ngoài bài thì bỏ lượt
            combine(cards.observe(), _session) { now, s ->
                s != null && s.questionId == CardStudy.QUESTION_ID && !s.inLesson && !CardStudy.keeps(s.chunkIds, mine?.second.orEmpty(), now)
            }.collect { if (it) update(null) }
        }
    }

    private fun update(s: LessonSession?) {
        _session.value = s
        // ghi theo đúng thứ tự thay đổi; dùng phạm vi app để vừa bấm xong tắt app vẫn kịp lưu
        AppScope.launch { writes.withLock { if (s == null) store.clear() else store.save(s) } }
    }

    /** Câu hỏi đang mở được: của chủ đề, hoặc bài tự tạo/thẻ Sổ tay đang luyện dở (xem [openMine], [openCards]). null nếu đã ẩn hay đã xoá. */
    fun question(id: String): Question? =
        if (id == CardStudy.QUESTION_ID || FullPractice.lessonId(id) != null) mine?.first?.takeIf { it.id == id }
        else ContentRepository.question(id)

    /** Các cụm của [question]; có [ids] thì chỉ lấy cụm đã chọn, giữ thứ tự trong câu hỏi. */
    fun chunks(question: Question, ids: List<String>? = null): List<Chunk> {
        val own = mine?.takeIf { it.first.id == question.id }
        val all = own?.second ?: ContentRepository.chunks(question)
        return if (ids == null) all else all.filter { it.id in ids }
    }

    /** Lượt dở của bài tự tạo còn chơi được với [chunks] hiện có. */
    private fun playable(s: LessonSession, chunks: List<Chunk>) =
        if (s.chunkIds.isEmpty()) chunks.size >= FullPractice.MIN_WORDS else s.chunkIds.all { id -> chunks.any { it.id == id } }

    /**
     * Vào Ôn luyện toàn diện của bài tự tạo [lessonId]: đọc bài từ database rồi bắt đầu lượt mới ở màn chọn từ.
     * false (và giữ nguyên lượt dở cũ) nếu bài không còn hoặc chưa đủ [com.example.studyheros.domain.FullPractice.MIN_WORDS] từ luyện được.
     */
    suspend fun openMine(lessonId: String): Boolean {
        val l = lessons.get(lessonId) ?: return false
        val chunks = FullPractice.chunks(l)
        if (chunks.size < FullPractice.MIN_WORDS) return false
        mine = FullPractice.question(l) to chunks
        openQuestion(FullPractice.questionId(lessonId))
        return true
    }

    /**
     * Vào Ôn luyện toàn diện với các thẻ Sổ tay [ids]: bắt đầu lượt mới ở trò 1 luôn vì thẻ đã được chọn sẵn.
     * false (và giữ nguyên lượt dở cũ) nếu có thẻ không còn hoặc không có câu dùng được (xem [com.example.studyheros.domain.CardStudy.playable]).
     */
    suspend fun openCards(ids: List<String>): Boolean {
        val found = study.chunks(ids)
        if (!CardStudy.playable(ids, found)) return false
        mine = CardStudy.question(ids) to found
        startGames(CardStudy.QUESTION_ID, ids)
        return true
    }

    /** Bài tự tạo [lessonId] vừa được sửa hoặc xoá: bỏ lượt dở của bài đó nếu không học tiếp được (xem [com.example.studyheros.domain.FullPractice.keeps]). */
    fun myLessonChanged(lessonId: String) {
        val questionId = FullPractice.questionId(lessonId)
        if (_session.value?.questionId != questionId) return
        viewModelScope.launch {
            val l = lessons.get(lessonId)
            val s = _session.value?.takeIf { it.questionId == questionId } ?: return@launch
            val after = l?.let(FullPractice::chunks).orEmpty()
            val before = mine?.second.orEmpty()
            if (l != null && FullPractice.keeps(s.chunkIds, before, after) && playable(s, after)) mine = FullPractice.question(l) to after
            else update(null)
        }
    }

    /** Mở màn chọn cụm cho một câu hỏi (bắt đầu lượt mới). */
    fun openQuestion(questionId: String) = update(LessonSession(questionId, emptyList(), LessonStep.CHUNKS))

    /** Đã chọn cụm: bắt đầu trò 1 với kết quả trống. */
    fun startGames(questionId: String, chunkIds: List<String>) = update(LessonSession(questionId, chunkIds, LessonStep.MATCH))

    /** Quay lại một bước trước (trong cùng lượt): làm lại bước đó từ đầu, kết quả các bài khác vẫn giữ. */
    fun goTo(step: LessonStep) { _session.value?.let { update(it.moveTo(step)) } }

    /** Lưu tiến độ trong bài đang làm (câu thứ mấy, cặp đã nối...). */
    // Gọi khi: màn trò chơi báo onProgress (nối cặp, xem gợi ý...) | Ghi: bảng lesson_session, chỉ khi đúng bước và có thay đổi
    fun saveProgress(step: LessonStep, p: GameProgress) {
        val s = _session.value ?: return
        if (s.step == step && s.progress != p) update(s.copy(progress = p))
    }

    // Gọi khi: làm xong một trò (onFinish) | Ghi: điểm của trò thứ index và bước kế tiếp vào lesson_session
    fun finishGame(index: Int, clean: Boolean, score: Int, next: LessonStep) { _session.value?.let { update(it.finishGame(index, clean, score, next)) } }

    // Gọi khi: bấm "Bỏ qua ›" (onSkip) | Ghi: đánh dấu bỏ trò thứ index và bước kế tiếp vào lesson_session
    fun skip(index: Int, next: LessonStep) { _session.value?.let { update(it.skip(index, next)) } }

    /** Vào học là tính streak: bỏ dở giữa chừng vẫn giữ chuỗi ngày. */
    fun markStudiedToday() {
        val app = getApplication<Application>()
        AppScope.launch { ProgressStore(app).record(0) }
    }

    /** App đang ở trong bài hay đã rời ra màn khác. */
    fun setInLesson(inLesson: Boolean) {
        val s = _session.value ?: return
        if (s.inLesson != inLesson) update(s.copy(inLesson = inLesson))
    }

    /**
     * Xong bài nói ([readings] là lời đọc từng câu mẫu, trống nếu bỏ qua): lưu lịch sử, cộng XP, thêm cụm vào sổ tay rồi xoá lượt dở. Trả về điểm 4 bài cho màn kết quả.
     * Bài tự tạo thì không thêm vào sổ tay mà cập nhật lịch ôn của các từ đã chọn, và lịch sử không giữ lời đọc.
     * Lượt học thẻ Sổ tay cũng vậy, nhưng ghi vào lịch của chính các thẻ.
     */
    fun finish(readings: List<String>, speakScore: Int?, picked: List<Chunk>): List<Int?> {
        val s = _session.value ?: return emptyList()
        val run = s.run.finishSpeaking(speakScore)
        val today = LocalDate.now(XpStreak.VN)
        val result = SessionRules.result(s.questionId, readings.joinToString(" "), picked, run.gameResults, today.toString(), run.scores)
        val app = getApplication<Application>()
        val own = FullPractice.lessonId(s.questionId) != null
        AppScope.launch {
            if (s.questionId == CardStudy.QUESTION_ID) {
                SessionResultStore(app).add(result.copy(transcript = ""))
                val remembered = FullPractice.remembered(run.scores)
                // review tự ghi XP và streak
                if (remembered != null) study.review(picked.map { it.id }, if (remembered) Recall.REMEMBERED else Recall.SHAKY, today, xp = result.xp)
                else ProgressStore(app).record(result.xp, today)
            } else if (own) {
                // lịch sử được đồng bộ lên máy chủ còn bài tự tạo chỉ ở trên máy
                SessionResultStore(app).add(result.copy(transcript = ""))
                val remembered = FullPractice.remembered(run.scores)
                // review tự ghi XP và streak
                if (remembered != null) VocabProgressStore(app).review(picked.mapNotNull { VocabIds.ownOf(it.id) }, if (remembered) Recall.REMEMBERED else Recall.SHAKY, today, drill = true, xp = result.xp)
                else ProgressStore(app).record(result.xp, today)
            } else {
                CardStore(app).addChunks(picked, today)
                SessionResultStore(app).add(result)
                ProgressStore(app).record(result.xp, today)
            }
        }
        update(null)
        return run.scores
    }
}
