package com.example.studyheros.ui.vocab

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.local.MyLessonStore
import com.example.studyheros.data.repository.CardStudyRepository
import com.example.studyheros.domain.Phrase
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.domain.FullPractice
import com.example.studyheros.domain.VocabEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Việc viết câu cho các từ còn thiếu trước khi vào Ôn luyện toàn diện. */
sealed interface PracticePrep {
    data object Idle : PracticePrep
    /** Đang nhờ Gemini, đã hỏi xong [done]/[total] từ. */
    data class Writing(val done: Int, val total: Int) : PracticePrep
    /** Đã hỏi hết. Vẫn có thể còn từ thiếu câu nếu câu Gemini viết không dùng được. */
    data object Written : PracticePrep
    /** Dừng vì lỗi; các câu viết được trước đó đã lưu. */
    data class Stopped(val reason: PhraseHint) : PracticePrep
}

/** Chuẩn bị câu cho Ôn luyện toàn diện; nằm ở ViewModel để xoay màn hình không phải hỏi Gemini lại. */
class FullPracticeViewModel(app: Application) : AndroidViewModel(app) {
    private val store = MyLessonStore(app)
    private val cards = CardStudyRepository(app)
    private var writing: Job? = null
    private val _prep = MutableStateFlow<PracticePrep>(PracticePrep.Idle)
    val prep: StateFlow<PracticePrep> = _prep.asStateFlow()

    /** Nhờ Gemini viết câu cho [missing] rồi lưu vào bài [lessonId]; đang viết thì bỏ qua. */
    fun write(lessonId: String, missing: List<VocabEntry>) = write(missing, store::addExamples)

    /** Như [write] cho các thẻ Sổ tay đang trống câu ([VocabEntry.cardId]). */
    fun writeCards(missing: List<VocabEntry>) = write(missing) { found ->
        val ids = missing.associate { it.id to it.cardId }
        cards.addExamples(found.entries.mapNotNull { (id, p) -> ids[id]?.let { it to p } }.toMap())
    }

    private fun write(missing: List<VocabEntry>, save: suspend (Map<Int, Phrase>) -> Unit) {
        if (writing?.isActive == true) return
        _prep.value = PracticePrep.Writing(0, missing.size)
        writing = viewModelScope.launch {
            val reason = writeExamples(
                missing, { PhraseRepository.examples(getApplication(), it) }, save,
            ) { _prep.value = PracticePrep.Writing(it, missing.size) }
            _prep.value = reason?.let(PracticePrep::Stopped) ?: PracticePrep.Written
        }
    }

    /** Đóng hộp thoại: huỷ lượt đang viết (câu đã lưu vẫn giữ) và về [PracticePrep.Idle]. */
    fun reset() {
        writing?.cancel()
        _prep.value = PracticePrep.Idle
    }
}

/**
 * Hộp thoại khi chưa vào Ôn luyện toàn diện được ngay: dưới [min] từ, hoặc còn từ chưa có câu dùng được.
 * Đọc lại số liệu sau mỗi lần viết câu. Dùng cho bài tự tạo (mặc định) và cho các thẻ chọn trong Sổ tay.
 *
 * @param note thay cho dòng "n từ chưa có câu" khi cần nêu tên từng từ.
 * @param unwritten số từ Gemini còn viết được, cho câu báo sau một lượt viết.
 */
@Composable
fun FullPracticeDialog(
    total: Int,
    missing: Int,
    prep: PracticePrep,
    /** Nhờ Gemini viết câu cho các từ còn thiếu; null = không còn từ nào Gemini viết được. */
    onWrite: (() -> Unit)?,
    /** Luyện với các từ đã có câu. */
    onStart: () -> Unit,
    /** Mở chỗ sửa để thêm từ hoặc tự viết câu; null = không có gì để sửa. */
    onEdit: (() -> Unit)?,
    onDismiss: () -> Unit,
    min: Int = FullPractice.MIN_WORDS,
    editLabel: String = "Sửa bài để tự viết câu",
    note: String? = null,
    unwritten: Int = missing,
) {
    val ready = total - missing
    val tooFew = total < min
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ôn luyện toàn diện") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tooFew) Text("Cần ít nhất $min từ để ôn luyện, bài này mới có $total từ.")
                else {
                    if (missing > 0) Text(note ?: "$missing từ chưa có câu ví dụ nên chưa vào trò chơi được.")
                    if (ready < min) Text("Cần ít nhất $min từ có câu để bắt đầu.")
                }
                when {
                    tooFew -> onEdit?.let { TextButton(it) { Text("Sửa bài để thêm từ") } }
                    prep is PracticePrep.Writing -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Đang viết câu… ${prep.done}/${prep.total} từ")
                    }
                    else -> {
                        if (prep is PracticePrep.Stopped && onWrite != null) PhraseHintMessage(prep.reason, onWrite)
                        if (prep == PracticePrep.Written && onWrite != null) Text("Gemini chưa viết được câu cho $unwritten từ, thử lại hoặc tự viết.")
                        onWrite?.let { TextButton(it) { Text("✨ Để Gemini viết câu") } }
                        if (ready >= min) TextButton(onStart) { Text("Luyện với $ready từ đã có câu") }
                        onEdit?.let { TextButton(it) { Text(editLabel) } }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Đóng") } },
    )
}
