package com.example.studyheros.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studyheros.data.repository.AdminRepository
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.domain.ChunkDraft
import com.example.studyheros.domain.LessonErrors
import com.example.studyheros.domain.LessonForm
import com.example.studyheros.domain.QuestionDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Form Thêm/sửa câu hỏi. Bản nháp nằm trong ViewModel nên xoay màn hình không mất chữ đang gõ.
 * Lỗi từng ô chỉ hiện sau lần bấm Lưu đầu tiên ([submitted]), rồi cập nhật ngay khi sửa.
 */
// PHỤC VỤ MÀN: LessonEditScreen
// GỌI: ContentRepository để lấy bài, cụm, chủ đề; AdminRepository để lưu chủ đề, lưu và xoá bài
// STATE: draft = bản đang soạn (chưa lưu); content = nội dung đang có (chọn chủ đề); submitted = đã bấm Lưu
class LessonEditViewModel(app: Application) : AndroidViewModel(app) {
    private val _draft = MutableStateFlow<QuestionDraft?>(null)
    val draft: StateFlow<QuestionDraft?> = _draft.asStateFlow()
    private var original: QuestionDraft? = null

    /** Nội dung bài học hiện có (chọn chủ đề). */
    val content: StateFlow<ContentSnapshot> = ContentRepository.snapshot

    private val _submitted = MutableStateFlow(false)
    val submitted: StateFlow<Boolean> = _submitted.asStateFlow()

    /** Nạp câu hỏi cần sửa (hoặc tạo bản nháp mới) một lần cho mỗi màn. */
    // Gọi khi: mở màn | Đọc: ContentRepository.snapshot | Ghi: không
    fun start(questionId: String?) {
        if (_draft.value != null) return
        val s = ContentRepository.snapshot.value
        val d = questionId?.let { s.anyQuestion(it) }?.let { LessonForm.fromModel(it, s.chunks(it)) }
            ?: QuestionDraft(
                id = "q-" + shortId(), topicId = s.allTopics.firstOrNull()?.id.orEmpty(),
                order = s.allQuestions.maxOfOrNull { it.order }?.plus(1) ?: 0,
                chunks = List(LessonForm.MIN_CHUNKS) { ChunkDraft("c-" + shortId()) },
            )
        original = d
        _draft.value = d
    }

    val changed get() = _draft.value != original

    // Gọi khi: vẽ màn và trước khi lưu | Đọc: chủ đề có còn không | Ghi: không
    fun errors(): LessonErrors {
        val d = _draft.value ?: return LessonErrors()
        return LessonForm.validate(d, ContentRepository.snapshot.value.topic(d.topicId) != null)
    }

    // Gọi khi: đổi chủ đề, tên bài, trạng thái | Ghi: chỉ bản nháp
    fun update(f: (QuestionDraft) -> QuestionDraft) { _draft.value = _draft.value?.let(f) }

    // Gọi khi: gõ một ô của cụm | Ghi: chỉ bản nháp
    fun updateChunk(i: Int, f: (ChunkDraft) -> ChunkDraft) = update { d -> d.copy(chunks = d.chunks.mapIndexed { j, c -> if (j == i) f(c) else c }) }

    // Gọi khi: nút "＋ Thêm cụm" | Ghi: chỉ bản nháp
    fun addChunk() = update { d -> if (d.chunks.size >= LessonForm.MAX_CHUNKS) d else d.copy(chunks = d.chunks + ChunkDraft("c-" + shortId())) }

    // Gọi khi: nút "Xoá" của cụm | Ghi: chỉ bản nháp
    fun removeChunk(i: Int) = update { d -> d.copy(chunks = d.chunks.filterIndexed { j, _ -> j != i }) }

    // Gọi khi: nút "↑", "↓" | Ghi: chỉ bản nháp
    fun moveChunk(i: Int, by: Int) = update { d ->
        val j = i + by
        if (j !in d.chunks.indices) d else d.copy(chunks = d.chunks.toMutableList().also { it.add(j, it.removeAt(i)) })
    }

    // Gọi khi: nút "Tạo" | Đọc: thứ tự chủ đề | Ghi: xem AdminRepository.saveTopic
    /** Thêm chủ đề mới (đã xuất bản; chỉ hiện với người học khi có câu hỏi đã xuất bản) và chọn nó cho câu hỏi. */
    suspend fun addTopic(name: String, emoji: String) {
        val s = ContentRepository.snapshot.value
        val t = Topic("t-" + shortId(), name.trim(), emoji.trim().ifEmpty { "📘" }, (s.allTopics.maxOfOrNull { it.order } ?: 0) + 1, LessonStatus.PUBLISHED, System.currentTimeMillis())
        AdminRepository.saveTopic(getApplication(), t)
        update { it.copy(topicId = t.id) }
    }

    // Gọi khi: "Lưu bài học" / "Lưu thay đổi" | Ghi: xem AdminRepository.saveQuestion
    /** Lưu nếu hợp lệ; trả về true khi đã lưu. */
    suspend fun save(): Boolean {
        _submitted.value = true
        val d = _draft.value ?: return false
        if (!errors().ok) return false
        val (q, chunks) = LessonForm.toModels(d, System.currentTimeMillis())
        AdminRepository.saveQuestion(getApplication(), q, chunks)
        original = d.copy(isNew = false)
        _draft.value = original
        return true
    }

    // Gọi khi: "Xoá" trong hộp thoại | Ghi: xem AdminRepository.deleteQuestion
    suspend fun delete() {
        val d = _draft.value ?: return
        ContentRepository.snapshot.value.anyQuestion(d.id)?.let { AdminRepository.deleteQuestion(getApplication(), it) }
    }

    private fun shortId() = UUID.randomUUID().toString().take(8)
}
