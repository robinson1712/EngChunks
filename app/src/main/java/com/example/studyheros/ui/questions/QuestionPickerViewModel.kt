package com.example.studyheros.ui.questions

import androidx.lifecycle.ViewModel
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.domain.model.ContentSnapshot
import kotlinx.coroutines.flow.StateFlow

/** Chủ đề và câu hỏi người học thấy; tự cập nhật khi nội dung bài học đổi (tải bài mới từ máy chủ). */
class QuestionPickerViewModel : ViewModel() {
    val content: StateFlow<ContentSnapshot> = ContentRepository.snapshot
}
