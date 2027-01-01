package com.example.studyheros.ui.vocab

import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.ExampleSuggest
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.VocabEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Hỏi câu ví dụ cho từng dòng của form bài học khi người học bấm "Gợi ý câu". Khác [PhraseHinter]: không lưu kết quả,
 * và nhiều dòng hỏi cùng lúc được, mỗi dòng nhận câu của chính nó.
 *
 * @param scope phạm vi của ViewModel: rời màn thì các lượt đang hỏi tự huỷ.
 * @param suggest hỏi câu cho một danh sách từ, thường là [PhraseRepository.examples].
 * @param fill ghi câu vừa nhận vào dòng `rowId`.
 */
class ExampleAsker(
    private val scope: CoroutineScope,
    private val suggest: suspend (words: List<Phrase>) -> PhraseRepository.Result,
    private val fill: (rowId: Int, found: Phrase) -> Unit,
) {
    private val _state = MutableStateFlow<Map<Int, PhraseHint>>(emptyMap())

    /** Theo id dòng: [PhraseHint.Loading] hoặc lý do không lấy được câu. Dòng không có gì để báo thì không có mặt. */
    val state: StateFlow<Map<Int, PhraseHint>> = _state.asStateFlow()
    private val asking = HashMap<Int, Job>()

    /** Hỏi câu cho [word] của dòng [rowId]; đang hỏi dở dòng này thì huỷ lượt cũ. Không có câu nào dùng được thì báo [PhraseHint.Failed]. */
    // Gọi khi: suggestExample của MyLessonEditViewModel, AdminLessonEditViewModel | Gửi: từ và nghĩa của một dòng
    fun ask(rowId: Int, word: Phrase) {
        asking[rowId]?.cancel()
        _state.update { it + (rowId to PhraseHint.Loading) }
        asking[rowId] = scope.launch {
            val r = suggest(listOf(word))
            ensureActive() // lượt đã huỷ thì không được ghi vào dòng nữa
            val found = (r as? PhraseRepository.Result.Found)?.phrases?.firstOrNull { it.example.isNotEmpty() }
            if (found == null) _state.update { it + (rowId to (failureHint(r) ?: PhraseHint.Failed)) }
            else {
                _state.update { it - rowId }
                fill(rowId, found)
            }
        }
    }

    /** Dòng [rowId] vừa đổi từ, đổi câu hoặc bị xoá: huỷ lượt đang hỏi và cất câu báo của dòng đó. */
    // Gọi khi: MyLessonEditViewModel.setRow, pick, removeRow, declineExample; AdminLessonEditViewModel.updateChunk, pick, removeChunk, declineExample
    fun clear(rowId: Int) {
        asking.remove(rowId)?.cancel()
        _state.update { it - rowId }
    }
}

/**
 * Viết câu cho mọi từ trong [missing], mỗi lượt hỏi tối đa [com.example.studyheros.domain.ExampleSuggest.BATCH] từ; xong nhóm nào
 * thì [save] ngay nhóm đó (khoá là [VocabEntry.id]) để lỗi giữa chừng không mất câu đã viết. Nhóm không có câu nào thì không gọi [save].
 *
 * @param onProgress số từ đã hỏi xong, gọi sau mỗi nhóm.
 * @return null khi đã hỏi hết; không thì lý do dừng. Hỏi hết mà không viết được câu nào thì là [PhraseHint.Failed].
 */
// Gọi khi: FullPracticeViewModel.write
suspend fun writeExamples(
    missing: List<VocabEntry>,
    suggest: suspend (words: List<Phrase>) -> PhraseRepository.Result,
    save: suspend (Map<Int, Phrase>) -> Unit,
    onProgress: (done: Int) -> Unit = {},
): PhraseHint? {
    var done = 0
    var written = 0
    for (batch in missing.chunked(ExampleSuggest.BATCH)) {
        val r = suggest(batch.map { Phrase(it.word, it.meaning) })
        failureHint(r)?.let { return it }
        val found = (r as PhraseRepository.Result.Found).phrases.filter { it.example.isNotEmpty() }.associateBy { it.text }
        val byId = batch.mapNotNull { e -> found[e.word]?.let { e.id to it } }.toMap()
        if (byId.isNotEmpty()) save(byId)
        written += byId.size
        done += batch.size
        onProgress(done)
    }
    return if (written == 0 && missing.isNotEmpty()) PhraseHint.Failed else null
}
