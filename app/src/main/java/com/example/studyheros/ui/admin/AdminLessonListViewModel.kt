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

data class AdminLessonListUiState(
    val topics: List<Topic>,
    val all: List<Question>,
    val shown: List<Question>,
    val counts: Map<LessonStatus, Int>,
    val filter: AdminFilterState,
)

/** Màn Quản lý bài học: mọi câu hỏi (kể cả Nháp/Ẩn) đọc từ Room, bộ lọc giữ khi xoay màn hình. */
// PHỤC VỤ MÀN: AdminLessonListScreen
// GỌI: ContentRepository để lấy chủ đề và câu hỏi; AdminRepository để đổi trạng thái, xoá, đẩy bài
// STATE: state = chủ đề, mọi câu hỏi, câu hỏi sau lọc, số câu theo trạng thái, bộ lọc; serverStatus = kết quả lần gửi gần nhất;
//        uploading = đang đẩy tất cả
class AdminLessonListViewModel(app: Application) : AndroidViewModel(app) {
    private val filter = MutableStateFlow(AdminFilterState())

    val state: StateFlow<AdminLessonListUiState> = combine(ContentRepository.snapshot, filter) { s, f ->
        val topics = s.allTopics.associateBy { it.id }
        AdminLessonListUiState(s.allTopics, s.allQuestions, AdminFilter.apply(s.allQuestions, topics, f.query, f.status, f.topicId), AdminFilter.counts(s.allQuestions), f)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, run {
        val s = ContentRepository.snapshot.value
        AdminLessonListUiState(s.allTopics, s.allQuestions, s.allQuestions, AdminFilter.counts(s.allQuestions), AdminFilterState())
    })

    /** Trạng thái gửi bài lên máy chủ (đang gửi, đã gửi, lỗi). */
    val serverStatus: String? get() = AdminRepository.serverStatus
    val uploading: Boolean get() = AdminRepository.uploading

    // Gọi khi: gõ ô tìm kiếm | Đọc: không | Ghi: chỉ bộ lọc
    fun setQuery(q: String) { filter.value = filter.value.copy(query = q) }
    // Gọi khi: chọn ô trạng thái | Đọc: không | Ghi: chỉ bộ lọc
    fun setStatus(s: LessonStatus?) { filter.value = filter.value.copy(status = s) }
    // Gọi khi: chọn ô chủ đề | Đọc: không | Ghi: chỉ bộ lọc
    fun setTopic(id: String?) { filter.value = filter.value.copy(topicId = id) }

    // Gọi khi: mục đổi trạng thái trong menu "⋮" | Ghi: xem AdminRepository.setStatus
    fun setQuestionStatus(q: Question, s: LessonStatus) = viewModelScope.launch { AdminRepository.setStatus(getApplication(), q, s) }
    // Gọi khi: "Xoá" trong hộp thoại | Ghi: xem AdminRepository.deleteQuestion
    fun delete(q: Question) = viewModelScope.launch { AdminRepository.deleteQuestion(getApplication(), q) }
    // Gọi khi: "Đẩy lên" trong hộp thoại | Ghi: Firestore (xem AdminRepository.uploadAll)
    fun uploadAll() = viewModelScope.launch { AdminRepository.uploadAll(getApplication()) }
}
