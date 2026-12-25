package com.example.studyheros.ui.games

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.LessonScore

/** Thời gian hiện thông báo trượt bài trước khi tự chuyển sang bài kế tiếp. */
const val FAIL_DELAY_MS = 1500L

/** Dòng "Sai 1/4 · Điểm 87" khi đang chơi; không chấm điểm ([failAfter] null) thì chỉ hiện số lần nhầm. */
@Composable
fun MistakeLine(mistakes: Int, failAfter: Int?) {
    Text(
        if (failAfter == null) "Nhầm: $mistakes" else "Sai $mistakes/$failAfter · Điểm ${LessonScore.game(mistakes)}",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Điểm khi làm xong bài. */
@Composable
fun ScoreLine(score: Int) {
    Text(
        "Điểm bài này: $score/100",
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
    )
}

/** Thông báo trượt bài sau khi sai đủ số lần cho phép. */
@Composable
fun FailedNotice(failAfter: Int) {
    Text(
        "❌ Sai $failAfter lần, trượt bài này (0 điểm). Đang chuyển sang bài tiếp theo…",
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
    )
}
