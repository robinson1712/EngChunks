package com.example.studyheros.ui.admin

import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.LessonIdea
import com.example.studyheros.domain.LessonQuery
import com.example.studyheros.ui.vocab.PhraseHint
import com.example.studyheros.ui.vocab.failureHint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Những gì hiện ở chỗ nút gợi ý cả bài. */
sealed interface LessonHint {
    data object Loading : LessonHint
    /** Đã điền [count] cụm; 0 = Gemini trả lời nhưng không có cụm nào mới. */
    data class Filled(val count: Int) : LessonHint
    /** Không hỏi được; [reason] là câu báo dùng chung với gợi ý từng cụm. */
    data class Stopped(val reason: PhraseHint) : LessonHint
}

/**
 * Hỏi gợi ý cả bài khi admin bấm nút; mỗi lúc chỉ một lượt.
 *
 * @param scope phạm vi của ViewModel: rời màn thì lượt đang hỏi tự huỷ.
 * @param suggest gửi câu hỏi, thường là [PhraseRepository.lesson].
 * @param fill điền kết quả vào bản nháp đang có lúc nhận; trả về số cụm đã điền.
 */
// AI GỌI: AdminLessonEditViewModel (suggestLesson, declineLesson, update, save)
class LessonAsker(
    private val scope: CoroutineScope,
    private val suggest: suspend (LessonQuery) -> PhraseRepository.Result,
    private val fill: (LessonIdea) -> Int,
) {
    private val _state = MutableStateFlow<LessonHint?>(null)

    /** null = không có gì để báo. */
    val state: StateFlow<LessonHint?> = _state.asStateFlow()
    private var asking: Job? = null

    /** Hỏi [q], chuyển sang [LessonHint.Loading] ngay trong lần gọi này; đang hỏi dở thì không làm gì. */
    // Gọi khi: AdminLessonEditViewModel.suggestLesson | Gửi: xem LessonQuery
    fun ask(q: LessonQuery) {
        if (_state.value == LessonHint.Loading) return
        _state.value = LessonHint.Loading
        asking = scope.launch {
            val r = suggest(q)
            ensureActive() // lượt đã huỷ thì không được điền vào bản nháp
            _state.value = failureHint(r)?.let(LessonHint::Stopped)
                ?: (r as PhraseRepository.Result.Found).let { LessonHint.Filled(fill(LessonIdea(it.title, it.phrases))) }
        }
    }

    /** Huỷ lượt đang hỏi (kết quả của nó không được điền) và cất câu báo. */
    fun clear() {
        asking?.cancel()
        _state.value = null
    }
}
