package com.example.studyheros.ui.lesson

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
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
import com.example.studyheros.data.local.ScheduleStore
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * Lượt học đang làm của tài khoản hiện tại: câu hỏi, cụm đã chọn, bước đang làm, kết quả các bài đã xong và tiến độ trong bài.
 * Mỗi thay đổi được ghi ngay vào bảng lesson_session, nên xoay màn hình (ViewModel còn sống) hay tắt hẳn app
 * (đọc lại từ database) đều mở lại đúng câu đang làm.
 */
// PHỤC VỤ MÀN: Chọn cụm, Nối cụm, Điền cụm, Ghép câu, Luyện nói, Kết quả (AppRoot gọi hộ, các màn không gọi trực tiếp)
// GỌI: SessionStore (đọc, ghi lesson_session), ContentRepository (câu hỏi, cụm), MyLessonStore (đọc bài tự tạo),
//      ScheduleStore (ghi vocab_progress), SessionResultStore (ghi session_results), ProgressStore (ghi progress, day_xp)
// STATE: session = lượt học đang dở (null = không có), loaded = đã đọc xong database, mine = bài tự tạo đang luyện
class LessonViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app)
    private val writes = Mutex()
    private val lessons = MyLessonStore(app)

    /** Bài tự tạo đang luyện cùng các cụm của chúng; là state để màn đang hiện vẽ lại khi đổi. */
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
                val lessonId = FullPractice.lessonId(s.questionId)
                if (lessonId == null) {
                    if (ContentRepository.question(s.questionId) == null) return@takeIf false
                    // bài đổi danh sách cụm thì vẫn học tiếp được, chỉ bỏ khi cụm đã chọn không còn trong database
                    val content = ContentRepository.snapshot.value
                    return@takeIf s.chunkIds.all { content.chunk(it) != null }.also { if (!it) store.clear() }
                }
                val l = lessons.get(lessonId) ?: return@takeIf false
                mine = FullPractice.question(l) to FullPractice.chunks(l)
                playable(s, FullPractice.chunks(l))
            }
            _loaded.value = true
        }
    }

    private fun update(s: LessonSession?) {
        _session.value = s
        // ghi theo đúng thứ tự thay đổi; dùng phạm vi app để vừa bấm xong tắt app vẫn kịp lưu
        AppScope.launch { writes.withLock { if (s == null) store.clear() else store.save(s) } }
    }

    /** Câu hỏi đang mở được: của chủ đề, hoặc bài tự tạo đang luyện dở (xem [openMine]). null nếu đã ẩn hay đã xoá. */
    // Gọi khi: AppRoot cần câu hỏi của màn đang mở hoặc đang khôi phục | Đọc: ContentRepository hoặc mine | Ghi: không
    fun question(id: String): Question? =
        if (FullPractice.lessonId(id) != null) mine?.first?.takeIf { it.id == id }
        else ContentRepository.question(id)

    /** Các cụm của [question]; có [ids] thì chỉ lấy cụm đã chọn, giữ thứ tự trong câu hỏi (xem ContentSnapshot.picked). */
    // Gọi khi: AppRoot mở màn Chọn cụm và các trò chơi | Đọc: ContentRepository hoặc mine | Ghi: không
    fun chunks(question: Question, ids: List<String>? = null): List<Chunk> {
        val own = mine?.takeIf { it.first.id == question.id }
        if (own == null && ids != null) return ContentRepository.snapshot.value.picked(question, ids)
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
    // Gọi khi: nút "Ôn luyện toàn diện" (AppRoot, onPractice) | Đọc: MyLessonStore | Ghi: lượt mới vào lesson_session
    suspend fun openMine(lessonId: String): Boolean {
        val l = lessons.get(lessonId) ?: return false
        val chunks = FullPractice.chunks(l)
        if (chunks.size < FullPractice.MIN_WORDS) return false
        mine = FullPractice.question(l) to chunks
        openQuestion(FullPractice.questionId(lessonId))
        return true
    }

    /** Bài tự tạo [lessonId] vừa được sửa hoặc xoá: bỏ lượt dở của bài đó nếu không học tiếp được (xem [com.example.studyheros.domain.FullPractice.keeps]). */
    // Gọi khi: lưu bài tự tạo (onSaved) hoặc xoá bài (onDeleted) | Đọc: MyLessonStore | Ghi: xoá lesson_session nếu không học tiếp được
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
    // Gọi khi: nút "Tiếp tục chọn cụm", hoặc từ openMine | Ghi: lượt mới ở bước CHUNKS vào lesson_session
    fun openQuestion(questionId: String) = update(LessonSession(questionId, emptyList(), LessonStep.CHUNKS))

    /** Đã chọn cụm: bắt đầu trò 1 với kết quả trống. */
    // Gọi khi: nút "Bắt đầu luyện" | Ghi: lượt mới ở bước MATCH vào lesson_session
    fun startGames(questionId: String, chunkIds: List<String>) = update(LessonSession(questionId, chunkIds, LessonStep.MATCH))

    /** Quay lại một bước trước (trong cùng lượt): làm lại bước đó từ đầu, kết quả các bài khác vẫn giữ. */
    // Gọi khi: mũi tên quay lại ở các trò chơi và màn Luyện nói | Ghi: bước mới, tiến độ trong bài để trống
    fun goTo(step: LessonStep) { _session.value?.let { update(it.moveTo(step)) } }

    /** Lưu tiến độ trong bài đang làm (câu thứ mấy, cặp đã nối...). */
    // Gọi khi: màn trò chơi báo onProgress (nối cặp, xem gợi ý...) | Ghi: bảng lesson_session, chỉ khi đúng bước và có thay đổi
    fun saveProgress(step: LessonStep, p: GameProgress) {
        val s = _session.value ?: return
        if (s.step == step && s.progress != p) update(s.copy(progress = p))
    }

    // Gọi khi: làm xong một trò (onFinish) | Ghi: điểm của trò thứ index và bước kế tiếp vào lesson_session
    fun finishGame(index: Int, clean: Boolean, score: Int, next: LessonStep) { _session.value?.let { update(it.finishGame(index, clean, score, next)) } }

    // Gọi khi: bấm "Bỏ qua ›" (onSkip) ở ba trò chơi; bài Luyện nói bỏ qua thì gọi finish | Ghi: đánh dấu bỏ trò thứ index và bước kế tiếp vào lesson_session
    fun skip(index: Int, next: LessonStep) { _session.value?.let { update(it.skip(index, next)) } }

    /** Ghi một lần trả lời trong trò chơi; chỉ vào lịch ôn khi xong cả lượt ([finish]). */
    // Gọi khi: mỗi lần trả lời trong ba trò chơi (onAnswer) | Ghi: recalls trong lesson_session
    fun answered(chunkId: String, recall: Recall) { _session.value?.let { update(it.copy(run = it.run.answered(chunkId, recall))) } }

    /** Vào học là tính streak: bỏ dở giữa chừng vẫn giữ chuỗi ngày. */
    // Gọi khi: AppRoot vào một trong các màn Nối cụm, Điền cụm, Ghép câu, Luyện nói | Ghi: bảng progress, day_xp (khách thì không)
    fun markStudiedToday() {
        val app = getApplication<Application>()
        AppScope.launch { ProgressStore(app).record(0) }
    }

    /** App đang ở trong bài hay đã rời ra màn khác. */
    // Gọi khi: AppRoot đổi màn | Ghi: cờ inLesson trong lesson_session, để biết mở lại app thì vào thẳng bài hay Trang chủ
    fun setInLesson(inLesson: Boolean) {
        val s = _session.value ?: return
        if (s.inLesson != inLesson) update(s.copy(inLesson = inLesson))
    }

    /**
     * Xong bài nói ([readings] là lời đọc từng câu mẫu, trống nếu bỏ qua): lưu lịch sử, cộng XP, ghi kết quả từng cụm vào lịch ôn
     * rồi xoá lượt dở. Trả về điểm 4 bài cho màn kết quả.
     * Bài tự tạo thì chỉ cập nhật lịch ôn của các từ đã trả lời, và lịch sử không giữ lời đọc.
     */
    // Gọi khi: "Xem kết quả" (onDone) hoặc "Bỏ qua ›" (onSkip) ở màn Luyện nói | Ghi: session_results, vocab_progress, progress, day_xp; xoá lesson_session
    // Khách không được lưu lịch sử và XP, lịch ôn thì vẫn ghi trên máy
    fun finish(readings: List<String>, speakScore: Int?, picked: List<Chunk>): List<Int?> {
        val s = _session.value ?: return emptyList()
        val run = s.run.finishSpeaking(speakScore)
        val today = LocalDate.now(XpStreak.VN)
        val result = SessionRules.result(s.questionId, readings.joinToString(" "), picked, run.gameResults, today.toString(), run.scores)
        val app = getApplication<Application>()
        val own = FullPractice.lessonId(s.questionId) != null
        AppScope.launch {
            if (own) {
                // lịch sử được đồng bộ lên máy chủ còn bài tự tạo chỉ ở trên máy
                SessionResultStore(app).add(result.copy(transcript = ""))
                val answers = picked.mapNotNull { c ->
                    val id = VocabIds.ownOf(c.id) ?: return@mapNotNull null
                    run.recalls[c.id]?.let { id to it }
                }.toMap()
                ScheduleStore(app).answer(answers, today, drill = true)
                ProgressStore(app).record(result.xp, today)
            } else {
                ScheduleStore(app).learn(picked.associate { VocabIds.ofChunk(it.id) to run.recalls[it.id] }, today)
                SessionResultStore(app).add(result)
                ProgressStore(app).record(result.xp, today)
            }
        }
        update(null)
        return run.scores
    }
}
