package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.AiStore
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.MyLessonForm
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.VocabIds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import com.example.studyheros.data.repository.MyLessonRepository

data class MyLessonDraft(val id: String, val isNew: Boolean, val title: String, val rows: List<MyLessonForm.Row>)

/** Thêm/sửa một bài học tự tạo; giữ nội dung đang nhập khi xoay màn hình. */
// PHỤC VỤ MÀN: MyLessonEditScreen
// GỌI: MyLessonRepository để đọc và lưu bài; PhraseRepository (qua PhraseHinter, ExampleAsker) để hỏi Gemini; AiStore để biết đã đồng ý chưa
// STATE: draft = bản đang nhập (chưa lưu); submitted = đã bấm Lưu; hint = gợi ý cụm của một dòng; asking = trạng thái viết câu theo dòng
class MyLessonEditViewModel(app: Application) : AndroidViewModel(app) {
    private val store = MyLessonRepository(app)
    private var original: MyLessonDraft? = null
    private var started = false
    private var saving = false

    private val _draft = MutableStateFlow<MyLessonDraft?>(null)
    val draft: StateFlow<MyLessonDraft?> = _draft.asStateFlow()

    /** Đã bấm Lưu ít nhất một lần: từ lúc này mới tô đỏ các ô lỗi. */
    private val _submitted = MutableStateFlow(false)
    val submitted: StateFlow<Boolean> = _submitted.asStateFlow()

    private val consent = AiStore(app).consent.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val hinter = PhraseHinter(
        viewModelScope, PhraseRepository::cached, { PhraseRepository.suggest(getApplication(), it) }, auto = consent::value,
    ) { rowId, found -> PhraseSuggest.choices(found, PhraseRepository.taught(), rowId, _draft.value?.rows.orEmpty()) }
    val hint: StateFlow<RowHint?> = hinter.hint

    private val asker = ExampleAsker(viewModelScope, { PhraseRepository.examples(getApplication(), it) }, ::fillExample)
    /** Trạng thái "Gợi ý câu" theo id dòng. */
    val asking: StateFlow<Map<Int, PhraseHint>> = asker.state

    /** Không có cấu hình Firebase thì ẩn các nút hỏi Gemini. */
    val canAsk = PhraseRepository.available(app)

    init {
        viewModelScope.launch { PhraseRepository.load(getApplication()) }
    }

    val changed get() = _draft.value != original

    // Gọi khi: mở màn (chỉ lần đầu) | Đọc: MyLessonRepository.get | Ghi: không
    fun start(lessonId: String?) {
        if (started) return
        started = true
        viewModelScope.launch {
            val l = lessonId?.let { store.get(it) }
            val d = if (l == null) MyLessonDraft(UUID.randomUUID().toString(), true, "", List(FIRST_ROWS) { newRow() })
            else MyLessonDraft(l.id, false, l.title, l.words.map { MyLessonForm.Row(it.id, it.word, it.meaning, it.example, it.exampleVi) })
            original = d
            _draft.value = d
        }
    }

    // Gọi khi: gõ tên bài | Ghi: chỉ bản nháp
    fun setTitle(v: String) = edit { it.copy(title = v) }

    // Gọi khi: sửa một ô của dòng | Ghi: chỉ bản nháp
    fun setRow(row: MyLessonForm.Row) {
        val old = _draft.value?.rows?.firstOrNull { it.id == row.id }
        // câu đang hỏi là của từ cũ, hoặc người học đã tự viết: bỏ lượt hỏi
        if (old != null && (old.word != row.word || old.example != row.example || old.exampleVi != row.exampleVi)) asker.clear(row.id)
        edit { d -> d.copy(rows = d.rows.map { if (it.id == row.id) row else it }) }
    }

    /** Người học gõ ô tiếng Anh: ngừng gõ thì gợi ý cụm từ chứa từ đó (xem [PhraseHinter]). */
    // Gọi khi: gõ ô "Tiếng Anh" | Ghi: chỉ bản nháp; từ đang gõ có thể được gửi cho Gemini
    fun setWord(row: MyLessonForm.Row, word: String) {
        setRow(row.copy(word = word))
        if (canAsk) hinter.typed(row.id, word)
    }

    /** Chọn một cụm gợi ý: điền cả từ, nghĩa, câu và nghĩa câu. */
    // Gọi khi: bấm một cụm gợi ý | Ghi: chỉ bản nháp
    fun pick(rowId: Int, phrase: Phrase) {
        asker.clear(rowId)
        setRow(MyLessonForm.Row(rowId, phrase.text, phrase.meaning, phrase.example, phrase.exampleVi))
        hinter.clear()
    }

    // Gọi khi: bấm "✨ Gợi ý câu" hoặc thử lại | Gửi: từ và nghĩa của dòng | Ghi: chỉ bản nháp
    fun suggestExample(row: MyLessonForm.Row) = asker.ask(row.id, Phrase(MyLessonForm.clean(row.word), MyLessonForm.clean(row.meaning)))

    private fun fillExample(rowId: Int, found: Phrase) = edit { d ->
        d.copy(rows = d.rows.map { if (it.id == rowId) it.copy(example = found.example, exampleVi = found.exampleVi) else it })
    }

    // Gọi khi: bấm "✨ Gợi ý cụm", "Thử lại" hoặc vừa đồng ý | Gửi: từ đang gõ
    fun askHint() = hinter.ask()

    // Gọi khi: bấm "Để sau" ở hộp thoại hỏi từ gợi ý cụm | Ghi: không
    fun declineHint() = hinter.decline()

    // Gọi khi: bấm "Để sau" ở hộp thoại hỏi từ nút viết câu | Ghi: không
    fun declineExample(rowId: Int) = asker.clear(rowId)

    // Gọi khi: bấm "＋  Thêm từ" | Ghi: chỉ bản nháp
    fun addRow() = edit { d -> if (d.rows.size >= MyLessonForm.MAX_WORDS) d else d.copy(rows = d.rows + newRow()) }

    // Gọi khi: bấm "Xoá" ở một từ | Ghi: chỉ bản nháp
    fun removeRow(id: Int) {
        hinter.clear(id)
        asker.clear(id)
        edit { d -> d.copy(rows = d.rows.filterNot { it.id == id }) }
    }

    /** Lưu bài; trả về id bài, hoặc null nếu còn lỗi. */
    // Gọi khi: bấm "Lưu bài học" | Ghi: MyLessonRepository.save (Firestore; khách thì bộ nhớ)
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
