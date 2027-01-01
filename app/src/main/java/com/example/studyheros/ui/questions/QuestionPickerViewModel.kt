package com.example.studyheros.ui.questions

import androidx.lifecycle.ViewModel
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.domain.model.ContentSnapshot
import kotlinx.coroutines.flow.StateFlow

/** Chủ đề và câu hỏi người học thấy; tự cập nhật khi nội dung bài học đổi (admin xuất bản/ẩn bài, tải bài mới từ máy chủ). */
// PHỤC VỤ MÀN: QuestionPickerScreen
// GỌI: ContentRepository để lấy chủ đề và câu hỏi; không ghi gì
// STATE: content = toàn bộ nội dung bài học đang dùng
class QuestionPickerViewModel : ViewModel() {
    val content: StateFlow<ContentSnapshot> = ContentRepository.snapshot
}
