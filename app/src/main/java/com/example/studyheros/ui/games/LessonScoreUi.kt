package com.example.studyheros.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.delay

/** Chờ một chút sau khi làm xong/trượt để người học thấy đáp án rồi mới hiện cửa sổ điểm. */
private const val DIALOG_DELAY_MS = 600L

/** Nền và viền của ô vừa chọn sai: tô đỏ hẳn để nhấn mạnh lỗi. */
val WrongFill = Rose500.copy(alpha = 0.22f)
val WrongBorder = BorderStroke(2.dp, Rose500)

/** Trả về true sau [DIALOG_DELAY_MS] kể từ lúc [finished] thành true; dùng để mở cửa sổ điểm. */
@Composable
fun rememberShowScore(finished: Boolean): Boolean {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(finished) {
        if (finished) { delay(DIALOG_DELAY_MS); show = true } else show = false
    }
    return show
}

/** Cửa sổ nhỏ báo điểm khi xong một bài; chỉ đóng bằng nút để không lỡ bấm ra ngoài. */
@Composable
fun ScoreDialog(title: String, mistakes: Int, onContinue: () -> Unit) {
    val failed = LessonScore.failed(mistakes)
    val score = LessonScore.game(mistakes)
    val color: Color = when {
        failed -> Rose500
        score >= 73 -> Teal500
        else -> MaterialTheme.colorScheme.tertiary
    }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(if (failed) "Trượt bài $title" else "Hoàn thành bài $title", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (failed) "❌" else if (mistakes == 0) "🎉" else "✅", style = MaterialTheme.typography.displaySmall)
                Text("$score/100", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold, color = color)
                Text(
                    when {
                        failed -> "Sai ${LessonScore.MAX_MISTAKES} lần nên bài này không được điểm."
                        mistakes == 0 -> "Không sai lần nào!"
                        else -> "Sai $mistakes lần."
                    },
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onContinue, Modifier.fillMaxWidth().padding(horizontal = 8.dp), shape = RoundedCornerShape(16.dp)) {
                Text(if (failed) "Sang bài tiếp theo" else "Tiếp tục", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}
