package com.example.studyheros.ui.vocab

import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.Phrase
import com.example.studyheros.domain.PhraseSuggest
import com.example.studyheros.domain.Vocab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Câu báo ứng với kết quả hỏi Gemini không thành công; null khi [r] là [PhraseRepository.Result.Found]. */
internal fun failureHint(r: PhraseRepository.Result): PhraseHint? = when (r) {
    is PhraseRepository.Result.Found -> null
    PhraseRepository.Result.NoConsent -> PhraseHint.NoConsent
    PhraseRepository.Result.DailyLimit -> PhraseHint.DailyLimit
    PhraseRepository.Result.NotVerified -> PhraseHint.NotVerified
    PhraseRepository.Result.NoQuota -> PhraseHint.NoQuota
    PhraseRepository.Result.Offline -> PhraseHint.Offline
    PhraseRepository.Result.Failed -> PhraseHint.Failed
}

/** Gợi ý cụm từ đang hiện ở dòng [rowId], ứng với từ [query]. */
data class RowHint(val rowId: Int, val query: String, val hint: PhraseHint)

/**
 * Gợi ý cụm từ cho từ người học đang gõ, dùng cho Bài học của bạn.
 *
 * Luồng: [typed] → từ đã có trong [cached] thì hiện luôn, chưa có thì hiện nút ([PhraseHint.Ask]) → người học bấm, [ask] mới hỏi
 * [suggest] → lọc bằng [choices] → [hint]. Không bao giờ tự hỏi khi gõ vì cả app dùng chung một hạn mức.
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
    /** Dòng và từ ứng với [hint]: gõ thêm khoảng trắng hay đổi hoa/thường thì giữ nguyên nút hoặc gợi ý. */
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
        _hint.value = RowHint(rowId, query, if (known != null) offer(rowId, known) else PhraseHint.Ask)
    }

    /**
     * Bấm nút hỏi hoặc "Thử lại": hỏi từ đang hiện ở [hint], chuyển sang [PhraseHint.Loading] ngay trong lần gọi này.
     * Không có gì đang hiện, hoặc đang hỏi dở, thì không làm gì.
     */
    fun ask() {
        val current = _hint.value ?: return
        if (current.hint == PhraseHint.Loading) return
        asking?.cancel()
        _hint.value = current.copy(hint = PhraseHint.Loading)
        asking = scope.launch {
            val r = suggest(current.query)
            ensureActive() // lượt đã huỷ thì kết quả không được hiện ra
            val hint = failureHint(r) ?: offer(current.rowId, (r as PhraseRepository.Result.Found).phrases)
            _hint.value = current.copy(hint = hint)
        }
    }

    /** Người học chưa muốn đồng ý gửi chữ: về lại nút hỏi. Không ở [PhraseHint.NoConsent] thì không làm gì. */
    fun decline() {
        val current = _hint.value ?: return
        if (current.hint == PhraseHint.NoConsent) _hint.value = current.copy(hint = PhraseHint.Ask)
    }

    /** Huỷ lượt đang hỏi và cất nút, gợi ý; gõ lại đúng từ cũ sau đó thì như mới. */
    fun clear() {
        asking?.cancel()
        asked = null
        _hint.value = null
    }

    /** Như [clear] nhưng chỉ khi lượt hiện tại thuộc dòng [rowId] (dòng đó vừa bị xoá). */
    fun clear(rowId: Int) { if (asked?.first == rowId) clear() }

    private fun offer(rowId: Int, found: List<Phrase>): PhraseHint =
        choices(rowId, found).let { if (it.isEmpty()) PhraseHint.None else PhraseHint.Found(it) }
}
