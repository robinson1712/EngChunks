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
    private var writing: Job? = null
    private val _prep = MutableStateFlow<PracticePrep>(PracticePrep.Idle)
    val prep: StateFlow<PracticePrep> = _prep.asStateFlow()

    /** Nhờ Gemini viết câu cho [missing] rồi lưu vào bài [lessonId]; đang viết thì bỏ qua. */
    fun write(lessonId: String, missing: List<VocabEntry>) {
        if (writing?.isActive == true) return
        _prep.value = PracticePrep.Writing(0, missing.size)
        writing = viewModelScope.launch {
            val reason = writeExamples(
                missing, { PhraseRepository.examples(getApplication(), it) }, store::addExamples,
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
 * Hộp thoại khi bài chưa vào Ôn luyện toàn diện được ngay: bài dưới 3 từ, hoặc còn từ chưa có câu.
 * [words] là mọi từ của bài, đọc lại sau mỗi lần viết câu.
 */
@Composable
fun FullPracticeDialog(
    words: List<VocabEntry>,
    prep: PracticePrep,
    /** Nhờ Gemini viết câu cho các từ còn thiếu. */
    onWrite: () -> Unit,
    /** Luyện với các từ đã có câu. */
    onStart: () -> Unit,
    /** Mở Sửa bài để thêm từ hoặc tự viết câu. */
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val missing = FullPractice.missing(words).size
    val ready = words.size - missing
    val tooFew = words.size < FullPractice.MIN_WORDS
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ôn luyện toàn diện") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tooFew) Text("Cần ít nhất ${FullPractice.MIN_WORDS} từ để ôn luyện, bài này mới có ${words.size} từ.")
                else {
                    if (missing > 0) Text("$missing từ chưa có câu ví dụ nên chưa vào trò chơi được.")
                    if (ready < FullPractice.MIN_WORDS) Text("Cần ít nhất ${FullPractice.MIN_WORDS} từ có câu để bắt đầu.")
                }
                when {
                    tooFew -> TextButton(onEdit) { Text("Sửa bài để thêm từ") }
                    prep is PracticePrep.Writing -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Đang viết câu… ${prep.done}/${prep.total} từ")
                    }
                    else -> {
                        if (prep is PracticePrep.Stopped) PhraseHintMessage(prep.reason, onWrite)
                        if (prep == PracticePrep.Written && missing > 0) Text("Gemini chưa viết được câu cho $missing từ, thử lại hoặc tự viết.")
                        if (missing > 0) TextButton(onWrite) { Text("✨ Để Gemini viết câu") }
                        if (ready >= FullPractice.MIN_WORDS) TextButton(onStart) { Text("Luyện với $ready từ đã có câu") }
                        TextButton(onEdit) { Text("Sửa bài để tự viết câu") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Đóng") } },
    )
}
