package com.example.studyheros.ui.result

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.remote.AiCoach
import com.example.studyheros.data.remote.AiReviewResult
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.local.LastAnswerStore
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.domain.AiFeedback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiReviewUi(
    val answer: String = "",
    val review: AiReviewResult? = null,
    val loading: Boolean = false,
    val consent: Boolean = false,
    val aiAvailable: Boolean = false,
)

/** Nhận xét câu tự trả lời trên màn Kết quả; giữ kết quả khi xoay màn hình để không gọi AI lại. */
class AiReviewViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = SettingsStore(app)
    private val _state = MutableStateFlow(AiReviewUi(aiAvailable = AiCoach.available(app)))
    val state: StateFlow<AiReviewUi> = _state
    private var questionId: String? = null

    fun start(questionId: String) {
        if (this.questionId == questionId) return
        this.questionId = questionId
        val app = getApplication<Application>()
        val last = LastAnswerStore.get(app, questionId)
        val answer = last?.answer.orEmpty()
        val chunks = chunksOf(questionId, last?.chunkIds.orEmpty())
        _state.update { it.copy(answer = answer, review = AiReviewResult(AiFeedback.local(answer, chunks), null)) }
        viewModelScope.launch {
            val consent = settings.current().aiConsent
            _state.update { it.copy(consent = consent) }
            // đã đồng ý từ trước thì tự xin nhận xét AI
            if (consent && answer.isNotBlank() && _state.value.aiAvailable) ask()
        }
    }

    private fun chunksOf(questionId: String, ids: List<String>) =
        ContentRepository.question(questionId)?.let { q -> ContentRepository.chunks(q).filter { it.id in ids } }.orEmpty()

    fun giveConsent() = viewModelScope.launch {
        settings.setAiConsent(true)
        _state.update { it.copy(consent = true) }
        ask()
    }

    fun ask() {
        val app = getApplication<Application>()
        val id = questionId ?: return
        if (_state.value.loading) return
        val last = LastAnswerStore.get(app, id) ?: return
        val question = ContentRepository.question(id)?.text.orEmpty()
        val chunks = chunksOf(id, last.chunkIds)
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val r = AiCoach.review(app, question, last.answer, chunks, consent = true)
            _state.update { it.copy(loading = false, review = r) }
        }
    }
}
