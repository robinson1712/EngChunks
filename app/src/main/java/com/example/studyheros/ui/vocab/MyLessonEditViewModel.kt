package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.MyLessonForm
import com.example.studyheros.domain.VocabIds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MyLessonDraft(val id: String, val isNew: Boolean, val title: String, val rows: List<MyLessonForm.Row>)

/** Thêm/sửa một bài học tự tạo; giữ nội dung đang nhập khi xoay màn hình. */
class MyLessonEditViewModel(app: Application) : AndroidViewModel(app) {
    private val store = MyLessonStore(app)
    private var original: MyLessonDraft? = null
    private var started = false
    private var saving = false

    private val _draft = MutableStateFlow<MyLessonDraft?>(null)
    val draft: StateFlow<MyLessonDraft?> = _draft.asStateFlow()

    /** Đã bấm Lưu ít nhất một lần: từ lúc này mới tô đỏ các ô lỗi. */
    private val _submitted = MutableStateFlow(false)
    val submitted: StateFlow<Boolean> = _submitted.asStateFlow()

    val changed get() = _draft.value != original

    fun start(lessonId: String?) {
        if (started) return
        started = true
        viewModelScope.launch {
            val l = lessonId?.let { store.get(it) }
            val d = if (l == null) MyLessonDraft(UUID.randomUUID().toString(), true, "", List(FIRST_ROWS) { newRow() })
            else MyLessonDraft(l.id, false, l.title, l.words.map { MyLessonForm.Row(it.id, it.word, it.meaning) })
            original = d
            _draft.value = d
        }
    }

    fun setTitle(v: String) = edit { it.copy(title = v) }

    fun setRow(row: MyLessonForm.Row) = edit { d -> d.copy(rows = d.rows.map { if (it.id == row.id) row else it }) }

    fun addRow() = edit { d -> if (d.rows.size >= MyLessonForm.MAX_WORDS) d else d.copy(rows = d.rows + newRow()) }

    fun removeRow(id: Int) {
        edit { d -> d.copy(rows = d.rows.filterNot { it.id == id }) }
    }

    /** Lưu bài; trả về id bài, hoặc null nếu còn lỗi. */
    suspend fun save(): String? {
        val d = _draft.value ?: return null
        _submitted.value = true
        if (saving || !MyLessonForm.validate(d.title, d.rows).ok) return null
        saving = true
        try {
            store.save(MyLesson(d.id, MyLessonForm.clean(d.title), MyLessonForm.words(d.rows)))
        } finally { saving = false }
        return d.id
    }

    private fun newRow() = MyLessonForm.Row(VocabIds.newOwn())

    private fun edit(f: (MyLessonDraft) -> MyLessonDraft) = _draft.update { it?.let(f) }

    private companion object {
        const val FIRST_ROWS = 3
    }
}
