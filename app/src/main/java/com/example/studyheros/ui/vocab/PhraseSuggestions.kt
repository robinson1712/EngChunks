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
import com.example.studyheros.domain.AiUsage
import com.example.studyheros.domain.Phrase
import com.example.studyheros.ui.common.AiConsentDialog
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.IconTextButton

/** Trạng thái gợi ý cụm từ dưới ô tiếng Anh. */
sealed interface PhraseHint {
    /** Chưa hỏi, hiện nút để người học bấm. */
    data object Ask : PhraseHint
    data object Loading : PhraseHint
    data class Found(val phrases: List<Phrase>) : PhraseHint
    data object None : PhraseHint
    /** Cần hỏi đồng ý trước khi gửi; hiện hộp thoại. */
    data object NoConsent : PhraseHint
    data object DailyLimit : PhraseHint
    data object NotVerified : PhraseHint
    data object NoQuota : PhraseHint
    data object Offline : PhraseHint
    data object Failed : PhraseHint
}

/** Một hàng cụm vuốt ngang để còn chỗ khi bàn phím đang mở; bấm một cụm thì điền cả cụm, nghĩa và câu ví dụ. */
@Composable
fun PhraseSuggestions(hint: PhraseHint, onPick: (Phrase) -> Unit, onRetry: () -> Unit, modifier: Modifier = Modifier, onDecline: () -> Unit = {}) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (hint) {
            // [Nút "Gợi ý cụm"] -> onRetry (askHint của MyLessonEditViewModel hoặc AdminLessonEditViewModel)
            PhraseHint.Ask -> IconTextButton("Gợi ý cụm", R.drawable.sym_auto_awesome, onRetry)
            PhraseHint.Loading -> Spinning("Đang tìm cụm từ…")
            is PhraseHint.Found -> {
                AiNote("Gemini gợi ý, bấm để điền (nên xem lại nghĩa)")
                // [Vuốt ngang] để xem thêm cụm
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    hint.phrases.forEach { p ->
                        // [Thẻ một cụm] -> onPick (pick của MyLessonEditViewModel hoặc AdminLessonEditViewModel)
                        Surface({ onPick(p) }, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                            Column(Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.Center) {
                                Text(p.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                Text(p.meaning, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
            else -> PhraseHintMessage(hint, onRetry, onDecline)
        }
    }
}

/** Câu báo khi không có gì để đưa ra, dùng chung cho gợi ý cụm và viết câu; đang tìm hay đã tìm thấy thì không hiện gì. */
@Composable
internal fun PhraseHintMessage(hint: PhraseHint, onRetry: () -> Unit, onDecline: () -> Unit) {
    when (hint) {
        PhraseHint.Ask, PhraseHint.Loading, is PhraseHint.Found -> Unit
        // đồng ý xong thì chạy tiếp đúng việc vừa bấm
        // [Nút "Đồng ý"] -> onRetry; [Nút "Để sau"] -> onDecline
        PhraseHint.NoConsent -> AiConsentDialog(onAgree = onRetry, onDismiss = onDecline)
        PhraseHint.None -> Note("Không có cụm nào để gợi ý cho từ này.")
        PhraseHint.DailyLimit -> Note("Hôm nay đã dùng hết ${AiUsage.DAILY} lượt gợi ý, mai bạn dùng tiếp nhé.")
        PhraseHint.NotVerified -> Retry("Máy này chưa được xác nhận nên chưa dùng được gợi ý, bạn vẫn tự nhập được.", onRetry)
        PhraseHint.NoQuota -> Retry("Hết lượt gợi ý miễn phí, thử lại sau.", onRetry)
        PhraseHint.Offline -> Retry("Cần có mạng để lấy gợi ý.", onRetry)
        PhraseHint.Failed -> Retry("Chưa lấy được gợi ý, bạn vẫn tự nhập được.", onRetry)
    }
}

/** Dưới ô câu: nút nhờ Gemini viết khi [offer], vòng quay khi đang hỏi, hoặc lý do không lấy được. */
// AI GỌI: MyLessonEditScreen, AdminLessonEditScreen
@Composable
internal fun ExampleHelp(offer: Boolean, state: PhraseHint?, onAsk: () -> Unit, onDecline: () -> Unit) {
    when {
        state == PhraseHint.Loading -> Spinning("Đang viết câu…")
        // [Nút "Thử lại", "Đồng ý", "Để sau"] nằm trong PhraseHintMessage -> onAsk hoặc onDecline
        state != null -> PhraseHintMessage(state, onAsk, onDecline)
        // [Nút "Gợi ý câu"] -> onAsk
        offer -> IconTextButton("Gợi ý câu", R.drawable.sym_auto_awesome, onAsk)
    }
}

@Composable
internal fun Spinning(text: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
    Note(text)
}

@Composable
internal fun Note(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Dòng ghi chú về thứ Gemini làm ra, có biểu tượng AI phía trước. */
@Composable
internal fun AiNote(text: String) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    AppIcon(R.drawable.sym_auto_awesome, size = 14.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    Note(text)
}

@Composable
private fun Retry(text: String, onRetry: () -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    Note(text, Modifier.weight(1f))
    // [Nút "Thử lại"] -> onRetry
    TextButton(onRetry) { Text("Thử lại") }
}
