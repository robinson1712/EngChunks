package com.example.studyheros.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.Chunk
import com.example.studyheros.domain.FillBlankState
import com.example.studyheros.domain.HintState
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.delay

/**
 * Trò 2: điền cụm còn thiếu vào câu ví dụ. [onFinish] nhận (cả lượt không nhầm lần nào, điểm bài).
 * Sai tổng cộng [LessonScore.MAX_MISTAKES] lần là trượt bài: báo 0 điểm rồi tự chuyển tiếp.
 */
@Composable
fun FillBlankGameScreen(chunks: List<Chunk>, onBack: () -> Unit, onFinish: (clean: Boolean, score: Int) -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    var state by remember { mutableStateOf(FillBlankState(chunks)) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var hints by remember { mutableStateOf(HintState()) }
    LaunchedEffect(wrong) { if (wrong != null) { delay(500); wrong = null } }
    val failed = LessonScore.failed(state.mistakes)
    LaunchedEffect(failed) { if (failed) { delay(FAIL_DELAY_MS); onFinish(false, 0) } }
    val options = remember(state.index) { chunks.shuffled(java.util.Random(state.index.toLong() + 7)) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Điền cụm còn thiếu", "Câu ${minOf(state.index + 1, chunks.size)}/${chunks.size}", onBack = onBack)
        LinearProgressIndicator(
            progress = { state.index / chunks.size.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        )
        Column(Modifier.weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp)) {
                    Text(
                        if (state.solved) state.current.example else state.sentence,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                        color = if (state.solved) Teal500 else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(state.current.exampleVi.ifBlank { state.current.meaning }, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            options.forEach { o ->
                val isRight = state.solved && o.id == state.current.id
                Card(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(2.dp, when { isRight -> Teal500; wrong == o.id -> Rose500; else -> MaterialTheme.colorScheme.outlineVariant }),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(enabled = !state.solved && !failed) {
                        if (o.id != state.current.id) wrong = o.id
                        state = state.pick(o.id)
                    },
                ) {
                    Text(o.text, Modifier.fillMaxWidth().padding(16.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            if (failed) {
                FailedNotice(LessonScore.MAX_MISTAKES)
            } else if (state.solved) {
                val last = state.index == chunks.lastIndex
                if (last) ScoreLine(LessonScore.game(state.mistakes))
                Button(
                    onClick = { if (last) onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.mistakes)) else state = state.next() },
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                ) { Text(if (last) "Hoàn thành" else "Câu tiếp theo", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
            } else {
                HintBar(state.current, hints, { hints = it })
                MistakeLine(state.mistakes, LessonScore.MAX_MISTAKES)
                com.example.studyheros.ui.components.SkipButton(onSkip)
            }
        }
    }
}
