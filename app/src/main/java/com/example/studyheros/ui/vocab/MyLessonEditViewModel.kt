package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.MyLessonForm
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabIds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class MyLessonDraft(val id: String, val isNew: Boolean, val title: String, val rows: List<MyLessonForm.Row>)

/** Gợi ý cụm từ đang hiện ở dòng [rowId], ứng với từ [query]. */
data class RowHint(val rowId: Int, val query: String, val hint: PhraseHint)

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

    private val _hint = MutableStateFlow<RowHint?>(null)
    val hint: StateFlow<RowHint?> = _hint.asStateFlow()
    private var asking: Job? = null
    /** Dòng và từ đang chờ hoặc đã hỏi: gõ thêm khoảng trắng hay đổi hoa/thường thì không hỏi lại. */
    private var asked: Pair<Int, String>? = null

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

    /** Người học gõ ô tiếng Anh: ngừng gõ [TYPING_PAUSE_MS] thì tìm cụm từ chứa từ đó. */
    fun setWord(row: MyLessonForm.Row, word: String) {
        setRow(row.copy(word = word))
        val query = PhraseSuggest.query(word)
        val key = query?.let { row.id to Vocab.normalize(it) }
        if (key != null && key == asked) return
        clearHint()
        if (query == null) return
        asked = key
        ask(row.id, query, if (PhraseRepository.cached(query) != null) 0 else TYPING_PAUSE_MS)
    }

    /** Chọn một cụm gợi ý: điền cả ô tiếng Anh và ô nghĩa. */
    fun pick(rowId: Int, phrase: Phrase) {
        setRow(MyLessonForm.Row(rowId, phrase.text, phrase.meaning))
        clearHint()
    }

    fun retryHint() { _hint.value?.let { ask(it.rowId, it.query, 0) } }

    private fun ask(rowId: Int, query: String, wait: Long) {
        asking?.cancel()
        asking = viewModelScope.launch {
            delay(wait)
            _hint.value = RowHint(rowId, query, PhraseHint.Loading)
            val hint = when (val r = PhraseRepository.suggest(getApplication(), query)) {
                is PhraseRepository.Result.Found ->
                    PhraseSuggest.choices(r.phrases, PhraseRepository.taught(), rowId, _draft.value?.rows.orEmpty())
                        .let { if (it.isEmpty()) PhraseHint.None else PhraseHint.Found(it) }
                PhraseRepository.Result.NoKey -> PhraseHint.NoKey
                PhraseRepository.Result.BadKeys -> PhraseHint.BadKeys
                PhraseRepository.Result.NoQuota -> PhraseHint.NoQuota
                PhraseRepository.Result.Offline -> PhraseHint.Offline
                PhraseRepository.Result.Failed -> PhraseHint.Failed
            }
            _hint.value = RowHint(rowId, query, hint)
        }
    }

    private fun clearHint() {
        asking?.cancel()
        asked = null
        _hint.value = null
    }

    fun addRow() = edit { d -> if (d.rows.size >= MyLessonForm.MAX_WORDS) d else d.copy(rows = d.rows + newRow()) }

    fun removeRow(id: Int) {
        if (asked?.first == id) clearHint()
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
        const val TYPING_PAUSE_MS = 1_000L
    }
}
