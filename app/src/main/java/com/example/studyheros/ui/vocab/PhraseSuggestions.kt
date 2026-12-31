package com.example.studyheros.ui.vocab

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.Phrase

/** Trạng thái gợi ý cụm từ dưới ô tiếng Anh. */
sealed interface PhraseHint {
    data object Loading : PhraseHint
    data class Found(val phrases: List<Phrase>) : PhraseHint
    data object None : PhraseHint
    data object NoKey : PhraseHint
    data object BadKeys : PhraseHint
    data object NoQuota : PhraseHint
    data object Offline : PhraseHint
    data object Failed : PhraseHint
}

/** Một hàng cụm vuốt ngang để còn chỗ khi bàn phím đang mở; bấm một cụm thì điền cả cụm lẫn nghĩa. */
@Composable
fun PhraseSuggestions(hint: PhraseHint, onPick: (Phrase) -> Unit, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (hint) {
            PhraseHint.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                Note("Đang tìm cụm từ…")
            }
            is PhraseHint.Found -> {
                Note("✨ Gemini gợi ý, bấm để điền (nên xem lại nghĩa)")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    hint.phrases.forEach { p ->
                        Surface({ onPick(p) }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                            Column(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.Center) {
                                Text(p.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(p.meaning, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
            else -> PhraseHintMessage(hint, onRetry)
        }
    }
}

/** Câu báo khi không có gì để đưa ra, dùng chung cho gợi ý cụm và viết câu; đang tìm hay đã tìm thấy thì không hiện gì. */
@Composable
internal fun PhraseHintMessage(hint: PhraseHint, onRetry: () -> Unit) {
    when (hint) {
        PhraseHint.Loading, is PhraseHint.Found -> Unit
        PhraseHint.None -> Note("Không có cụm nào để gợi ý cho từ này.")
        PhraseHint.NoKey -> Note("Muốn được gợi ý: dán khoá Gemini trong Hồ sơ, mục Gợi ý AI.")
        PhraseHint.BadKeys -> Retry("Khoá Gemini không dùng được, kiểm tra trong Hồ sơ, mục Gợi ý AI.", onRetry)
        PhraseHint.NoQuota -> Retry("Hết lượt gợi ý miễn phí, thử lại sau.", onRetry)
        PhraseHint.Offline -> Retry("Cần có mạng để lấy gợi ý.", onRetry)
        PhraseHint.Failed -> Retry("Chưa lấy được gợi ý, bạn vẫn tự nhập được.", onRetry)
    }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun Retry(text: String, onRetry: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Note(text, Modifier.weight(1f))
    TextButton(onRetry) { Text("Thử lại") }
}
