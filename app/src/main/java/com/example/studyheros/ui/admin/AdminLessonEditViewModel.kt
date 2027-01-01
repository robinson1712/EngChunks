package com.example.studyheros.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.AiStore
import com.example.studyheros.data.repository.AdminRepository
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.domain.ChunkDraft
import com.example.studyheros.domain.LessonErrors
import com.example.studyheros.domain.LessonForm
import com.example.studyheros.domain.LessonIdea
import com.example.studyheros.domain.LessonSuggest
import com.example.studyheros.domain.MyLessonForm
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.QuestionDraft
import com.example.studyheros.ui.vocab.ExampleAsker
import com.example.studyheros.ui.vocab.PhraseHint
import com.example.studyheros.ui.vocab.PhraseHinter
import com.example.studyheros.ui.vocab.RowHint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Form Thêm/sửa câu hỏi. Bản nháp nằm trong ViewModel nên xoay màn hình không mất chữ đang gõ.
 * Lỗi từng ô chỉ hiện sau lần bấm Lưu đầu tiên ([submitted]), rồi cập nhật ngay khi sửa.
 */
// PHỤC VỤ MÀN: AdminLessonEditScreen
// GỌI: ContentRepository để lấy bài, cụm, chủ đề; AdminRepository để lưu chủ đề, lưu và xoá bài;
//      PhraseRepository (qua PhraseHinter, ExampleAsker, LessonAsker) để hỏi Gemini; AiStore để biết đã đồng ý chưa
// STATE: draft = bản đang soạn (chưa lưu); content = nội dung đang có (chọn chủ đề); submitted = đã bấm Lưu;
//        hint = gợi ý cụm của một cụm; asking = trạng thái viết câu theo cụm; lessonHint = trạng thái gợi ý cả bài
class AdminLessonEditViewModel(app: Application) : AndroidViewModel(app) {
    private val _draft = MutableStateFlow<QuestionDraft?>(null)
    val draft: StateFlow<QuestionDraft?> = _draft.asStateFlow()
    private var original: QuestionDraft? = null

    /** Nội dung bài học hiện có (chọn chủ đề). */
    val content: StateFlow<ContentSnapshot> = ContentRepository.snapshot

    private val _submitted = MutableStateFlow(false)
    val submitted: StateFlow<Boolean> = _submitted.asStateFlow()

    // PhraseHinter, ExampleAsker đánh dấu dòng bằng số còn cụm có id chữ; cấp số theo id để đổi thứ tự cụm không lẫn gợi ý
    private val rowIds = HashMap<String, Int>()
    fun rowId(chunkId: String): Int = rowIds.getOrPut(chunkId) { rowIds.size + 1 }

    private val consent = AiStore(app).consent.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    private val hinter = PhraseHinter(
        viewModelScope, PhraseRepository::cached, { PhraseRepository.suggest(getApplication(), it) }, auto = consent::value, choices = ::choices,
    )
    val hint: StateFlow<RowHint?> = hinter.hint

    private val asker = ExampleAsker(viewModelScope, { PhraseRepository.examples(getApplication(), it) }, ::fillExample)
    /** Trạng thái "Gợi ý câu" theo [rowId]. */
    val asking: StateFlow<Map<Int, PhraseHint>> = asker.state

    private val lessonAsker = LessonAsker(viewModelScope, { PhraseRepository.lesson(getApplication(), it) }, ::fillLesson)
    val lessonHint: StateFlow<LessonHint?> = lessonAsker.state

    /** Không có cấu hình Firebase thì ẩn các nút hỏi Gemini. */
    val canAsk = PhraseRepository.available(app)

    init {
        viewModelScope.launch { PhraseRepository.load(getApplication()) }
    }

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
    fun update(f: (QuestionDraft) -> QuestionDraft) {
        val old = _draft.value ?: return
        val new = f(old)
        // gợi ý cả bài đang hỏi là của chủ đề hoặc tên bài cũ
        if (old.topicId != new.topicId || titleKey(old.text) != titleKey(new.text)) lessonAsker.clear()
        _draft.value = new
    }

    private fun titleKey(s: String) = MyLessonForm.clean(s).lowercase()

    // Gọi khi: gõ một ô của cụm | Ghi: chỉ bản nháp
    fun updateChunk(i: Int, f: (ChunkDraft) -> ChunkDraft) {
        val old = _draft.value?.chunks?.getOrNull(i) ?: return
        val new = f(old)
        // câu đang hỏi là của cụm cũ, hoặc admin đã tự viết: bỏ lượt hỏi
        if (old.text != new.text || old.example != new.example || old.exampleVi != new.exampleVi || old.variants != new.variants) asker.clear(rowId(old.id))
        update { d -> d.copy(chunks = d.chunks.map { if (it.id == old.id) new else it }) }
    }

    /** Admin gõ ô "Cụm từ": ngừng gõ thì gợi ý cụm chứa chữ đó (xem [PhraseHinter]). */
    // Gọi khi: gõ ô "Cụm từ" | Ghi: chỉ bản nháp; chữ đang gõ có thể được gửi cho Gemini
    fun setChunkText(i: Int, text: String) {
        val c = _draft.value?.chunks?.getOrNull(i) ?: return
        updateChunk(i) { it.copy(text = text) }
        if (canAsk) hinter.typed(rowId(c.id), text)
    }

    /** Chọn một cụm gợi ý: điền cụm, nghĩa, câu, nghĩa câu; biến thể cũ không còn đúng nên xoá. */
    // Gọi khi: bấm một cụm gợi ý | Ghi: chỉ bản nháp
    fun pick(chunkId: String, phrase: Phrase) {
        asker.clear(rowId(chunkId))
        editChunk(chunkId) { it.copy(text = phrase.text, meaning = phrase.meaning, example = phrase.example, exampleVi = phrase.exampleVi, variants = "") }
        hinter.clear()
    }

    private fun editChunk(chunkId: String, f: (ChunkDraft) -> ChunkDraft) = update { d -> d.copy(chunks = d.chunks.map { if (it.id == chunkId) f(it) else it }) }

    private fun choices(rowId: Int, found: List<Phrase>): List<Phrase> {
        val d = _draft.value ?: return emptyList()
        val others = d.chunks.filter { rowId(it.id) != rowId }.map { it.text }
        return PhraseSuggest.choices(found, LessonSuggest.taken(d, ContentRepository.snapshot.value) + others)
    }

    // Gọi khi: bấm "Gợi ý cụm", "Thử lại" hoặc vừa đồng ý | Gửi: chữ đang gõ
    fun askHint() = hinter.ask()

    // Gọi khi: bấm "Để sau" ở hộp thoại hỏi từ gợi ý cụm | Ghi: không
    fun declineHint() = hinter.decline()

    // Gọi khi: bấm "Gợi ý câu" hoặc thử lại | Gửi: cụm và nghĩa | Ghi: chỉ bản nháp
    fun suggestExample(chunk: ChunkDraft) = asker.ask(rowId(chunk.id), Phrase(MyLessonForm.clean(chunk.text), MyLessonForm.clean(chunk.meaning)))

    // Gọi khi: bấm "Để sau" ở hộp thoại hỏi từ nút viết câu | Ghi: không
    fun declineExample(chunkId: String) = asker.clear(rowId(chunkId))

    private fun fillExample(rowId: Int, found: Phrase) = update { d ->
        d.copy(chunks = d.chunks.map { if (rowId(it.id) == rowId) it.copy(example = found.example, exampleVi = found.exampleVi) else it })
    }

    // Gọi khi: bấm nút gợi ý cả bài, "Thử lại" hoặc vừa đồng ý | Gửi: chủ đề, tên bài, các cụm cần tránh | Ghi: chỉ bản nháp
    fun suggestLesson() {
        val d = _draft.value ?: return
        LessonSuggest.query(d, ContentRepository.snapshot.value)?.let(lessonAsker::ask)
    }

    // Gọi khi: bấm "Để sau" ở hộp thoại hỏi từ nút gợi ý cả bài | Ghi: không
    fun declineLesson() = lessonAsker.clear()

    private fun fillLesson(idea: LessonIdea): Int {
        val d = _draft.value ?: return 0
        val new = LessonSuggest.fill(d, idea, LessonSuggest.taken(d, ContentRepository.snapshot.value)) { "c-" + shortId() }
        if (new == d) return 0
        // gán thẳng, không qua update: tên bài do gợi ý điền không được tự huỷ chính lượt này
        _draft.value = new
        hinter.clear()
        return new.chunks.count { !it.blank } - d.chunks.count { !it.blank }
    }

    // Gọi khi: nút "Thêm cụm" | Ghi: chỉ bản nháp
    fun addChunk() = update { d -> if (d.chunks.size >= LessonForm.MAX_CHUNKS) d else d.copy(chunks = d.chunks + ChunkDraft("c-" + shortId())) }

    // Gọi khi: nút "Xoá" của cụm | Ghi: chỉ bản nháp
    fun removeChunk(i: Int) {
        val c = _draft.value?.chunks?.getOrNull(i) ?: return
        hinter.clear(rowId(c.id))
        asker.clear(rowId(c.id))
        update { d -> d.copy(chunks = d.chunks.filterNot { it.id == c.id }) }
    }

    // Gọi khi: nút "Chuyển lên", "Chuyển xuống" | Ghi: chỉ bản nháp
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
        lessonAsker.clear() // bài đang lưu thì không điền thêm nữa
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
