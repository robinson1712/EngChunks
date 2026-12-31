package com.example.studyheros.ui.vocab

import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.Vocab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Câu báo ứng với kết quả hỏi Gemini không thành công; null khi [r] là [PhraseRepository.Result.Found]. */
internal fun failureHint(r: PhraseRepository.Result): PhraseHint? = when (r) {
    is PhraseRepository.Result.Found -> null
    PhraseRepository.Result.NoKey -> PhraseHint.NoKey
    PhraseRepository.Result.BadKeys -> PhraseHint.BadKeys
    PhraseRepository.Result.NoQuota -> PhraseHint.NoQuota
    PhraseRepository.Result.Offline -> PhraseHint.Offline
    PhraseRepository.Result.Failed -> PhraseHint.Failed
}

/** Gợi ý cụm từ đang hiện ở dòng [rowId], ứng với từ [query]. */
data class RowHint(val rowId: Int, val query: String, val hint: PhraseHint)

/**
 * Hỏi gợi ý cụm từ khi người học ngừng gõ, dùng chung cho Bài học của bạn và Sổ tay.
 *
 * Luồng: [typed] → từ đã có trong [cached] thì dùng luôn, chưa có thì chờ [TYPING_PAUSE_MS] rồi hỏi [suggest] → lọc bằng [choices] → [hint].
 * Mỗi lúc chỉ có một lượt hỏi và một dòng có gợi ý. Form chỉ có một ô thì dùng một [RowHint.rowId] cố định.
 *
 * @param scope phạm vi của ViewModel: rời màn thì lượt đang hỏi tự huỷ.
 * @param choices các cụm đáng đưa ra cho dòng `rowId`; đọc nội dung form lúc có kết quả, không phải lúc bắt đầu hỏi.
 */
class PhraseHinter(
    private val scope: CoroutineScope,
    private val cached: (query: String) -> List<Phrase>?,
    private val suggest: suspend (query: String) -> PhraseRepository.Result,
    private val choices: (rowId: Int, found: List<Phrase>) -> List<Phrase>,
) {
    private val _hint = MutableStateFlow<RowHint?>(null)

    /** null = không có gì để hiện. */
    val hint: StateFlow<RowHint?> = _hint.asStateFlow()
    private var asking: Job? = null
    /** Dòng và từ đang chờ hoặc đã hỏi: gõ thêm khoảng trắng hay đổi hoa/thường thì không hỏi lại. */
    private var asked: Pair<Int, String>? = null

    /** Người học vừa gõ [text] vào ô tiếng Anh của dòng [rowId]. */
    fun typed(rowId: Int, text: String) {
        val query = PhraseSuggest.query(text)
        val key = query?.let { rowId to Vocab.normalize(it) }
        if (key != null && key == asked) return
        clear()
        if (query == null) return
        asked = key
        val known = cached(query)
        if (known != null) _hint.value = RowHint(rowId, query, offer(rowId, known)) else ask(rowId, query, TYPING_PAUSE_MS)
    }

    /** Hỏi lại ngay đúng từ đang báo lỗi; không có gợi ý nào đang hiện thì không làm gì. */
    fun retry() { _hint.value?.let { ask(it.rowId, it.query, 0) } }

    /** Huỷ lượt đang chờ hoặc đang hỏi và cất gợi ý; gõ lại đúng từ cũ sau đó thì hỏi như mới. */
    fun clear() {
        asking?.cancel()
        asked = null
        _hint.value = null
    }

    /** Như [clear] nhưng chỉ khi lượt hiện tại thuộc dòng [rowId] (dòng đó vừa bị xoá). */
    fun clear(rowId: Int) { if (asked?.first == rowId) clear() }

    private fun ask(rowId: Int, query: String, wait: Long) {
        asking?.cancel()
        asking = scope.launch {
            delay(wait)
            _hint.value = RowHint(rowId, query, PhraseHint.Loading)
            val r = suggest(query)
            val hint = failureHint(r) ?: offer(rowId, (r as PhraseRepository.Result.Found).phrases)
            _hint.value = RowHint(rowId, query, hint)
        }
    }

    private fun offer(rowId: Int, found: List<Phrase>): PhraseHint =
        choices(rowId, found).let { if (it.isEmpty()) PhraseHint.None else PhraseHint.Found(it) }

    companion object {
        const val TYPING_PAUSE_MS = 1_000L
    }
}
