package com.example.studyheros.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.AdminRepository
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.domain.AdminFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminFilterState(val query: String = "", val status: LessonStatus? = null, val topicId: String? = null)

data class AdminUiState(
    val topics: List<Topic>,
    val all: List<Question>,
    val shown: List<Question>,
    val counts: Map<LessonStatus, Int>,
    val filter: AdminFilterState,
)

/** Màn Quản lý bài học: mọi câu hỏi (kể cả Nháp/Ẩn) đọc từ Room, bộ lọc giữ khi xoay màn hình. */
class AdminViewModel(app: Application) : AndroidViewModel(app) {
    private val filter = MutableStateFlow(AdminFilterState())

    val state: StateFlow<AdminUiState> = combine(ContentRepository.snapshot, filter) { s, f ->
        val topics = s.allTopics.associateBy { it.id }
        AdminUiState(s.allTopics, s.allQuestions, AdminFilter.apply(s.allQuestions, topics, f.query, f.status, f.topicId), AdminFilter.counts(s.allQuestions), f)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, run {
        val s = ContentRepository.snapshot.value
        AdminUiState(s.allTopics, s.allQuestions, s.allQuestions, AdminFilter.counts(s.allQuestions), AdminFilterState())
    })

    /** Trạng thái gửi bài lên máy chủ (đang gửi, đã gửi, lỗi). */
    val serverStatus: String? get() = AdminRepository.serverStatus
    val uploading: Boolean get() = AdminRepository.uploading

    fun setQuery(q: String) { filter.value = filter.value.copy(query = q) }
    fun setStatus(s: LessonStatus?) { filter.value = filter.value.copy(status = s) }
    fun setTopic(id: String?) { filter.value = filter.value.copy(topicId = id) }

    fun setQuestionStatus(q: Question, s: LessonStatus) = viewModelScope.launch { AdminRepository.setStatus(getApplication(), q, s) }
    fun delete(q: Question) = viewModelScope.launch { AdminRepository.deleteQuestion(getApplication(), q) }
    fun uploadAll() = viewModelScope.launch { AdminRepository.uploadAll(getApplication()) }
}
