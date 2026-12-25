package com.example.studyheros.ui.lesson

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.data.local.LastAnswer
import com.example.studyheros.data.local.LastAnswerStore
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.SessionResultStore
import com.example.studyheros.data.local.SessionStore
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonSession
import com.example.studyheros.domain.LessonStep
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
class LessonViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app)
    private val writes = Mutex()

    private val _session = MutableStateFlow<LessonSession?>(null)
    val session: StateFlow<LessonSession?> = _session.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    /** Đã đọc lượt học dở từ database. */
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    init {
        viewModelScope.launch {
            // bài đã bị ẩn/xoá thì bỏ lượt dở
            _session.value = store.load()?.takeIf { ContentRepository.question(it.questionId) != null }
            _loaded.value = true
        }
    }

    private fun update(s: LessonSession?) {
        _session.value = s
        // ghi theo đúng thứ tự thay đổi; dùng phạm vi app để vừa bấm xong tắt app vẫn kịp lưu
        AppScope.launch { writes.withLock { if (s == null) store.clear() else store.save(s) } }
    }

    /** Mở màn chọn cụm cho một câu hỏi (bắt đầu lượt mới). */
    fun openQuestion(questionId: String) = update(LessonSession(questionId, emptyList(), LessonStep.CHUNKS))

    /** Đã chọn cụm: bắt đầu trò 1 với kết quả trống. */
    fun startGames(questionId: String, chunkIds: List<String>) = update(LessonSession(questionId, chunkIds, LessonStep.MATCH))

    /** Quay lại một bước trước (trong cùng lượt): làm lại bước đó từ đầu, kết quả các bài khác vẫn giữ. */
    fun goTo(step: LessonStep) { _session.value?.let { update(it.moveTo(step)) } }

    /** Lưu tiến độ trong bài đang làm (câu thứ mấy, cặp đã nối...). */
    fun saveProgress(step: LessonStep, p: GameProgress) {
        val s = _session.value ?: return
        if (s.step == step && s.progress != p) update(s.copy(progress = p))
    }

    fun finishGame(index: Int, clean: Boolean, score: Int, next: LessonStep) { _session.value?.let { update(it.finishGame(index, clean, score, next)) } }

    fun skip(index: Int, next: LessonStep) { _session.value?.let { update(it.skip(index, next)) } }

    /** Vào học là tính streak: bỏ dở giữa chừng vẫn giữ chuỗi ngày. */
    fun markStudiedToday() {
        val app = getApplication<Application>()
        AppScope.launch { ProgressStore(app).record(0) }
    }

    /** Lưu câu tự trả lời để màn kết quả gửi AI nhận xét. */
    fun saveAnswer(questionId: String, text: String, chunkIds: List<String>) =
        LastAnswerStore.save(getApplication(), LastAnswer(questionId, text, chunkIds))

    /** App đang ở trong bài hay đã rời ra màn khác. */
    fun setInLesson(inLesson: Boolean) {
        val s = _session.value ?: return
        if (s.inLesson != inLesson) update(s.copy(inLesson = inLesson))
    }

    /**
     * Xong bài nói: lưu lịch sử, cộng XP, thêm cụm vào sổ tay rồi xoá lượt dở. Trả về điểm 4 bài cho màn kết quả.
     */
    fun finish(transcript: String, speakScore: Int?, picked: List<Chunk>): List<Int?> {
        val s = _session.value ?: return emptyList()
        val run = s.run.finishSpeaking(speakScore)
        val today = LocalDate.now(XpStreak.VN)
        val result = SessionRules.result(s.questionId, transcript, picked, run.gameResults, today.toString(), run.scores)
        val app = getApplication<Application>()
        AppScope.launch {
            CardStore(app).addChunks(picked, today)
            SessionResultStore(app).add(result)
            ProgressStore(app).record(result.xp, today)
        }
        update(null)
        return run.scores
    }
}
