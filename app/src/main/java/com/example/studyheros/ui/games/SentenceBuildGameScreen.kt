package com.example.studyheros.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.Chunk
import com.example.studyheros.domain.SentenceBuildState
import com.example.studyheros.domain.HintState
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

/**
 * Trò 3: ghép mảnh thành câu. [onFinish] nhận (cả lượt không nhầm lần nào, điểm bài).
 * 2 lần chạm sai tính 1 lỗi; đủ [LessonScore.MAX_MISTAKES] lỗi là trượt bài. Xong hoặc trượt thì hiện cửa sổ điểm.
 */
@Composable
fun SentenceBuildGameScreen(chunks: List<Chunk>, onBack: () -> Unit, onFinish: (clean: Boolean, score: Int) -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    var state by remember { mutableStateOf(SentenceBuildState(chunks)) }
    var hints by remember { mutableStateOf(HintState()) }
    var wrong by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(wrong) { if (wrong != null) { delay(500); wrong = null } }
    val words = state.words
    val failed = LessonScore.failed(state.scoredMistakes)
    val showScore = rememberShowScore(failed || (state.solved && state.last))
    if (showScore) ScoreDialog("Ghép câu", state.scoredMistakes) {
        onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.scoredMistakes))
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ghép câu", "Câu ${state.index + 1}/${chunks.size}", onBack = onBack)
        LinearProgressIndicator(
            progress = { state.index / chunks.size.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        )
        Column(Modifier.weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp)) {
                    Text(
                        state.placed.joinToString(" ") { words[it] }.ifEmpty { "…" },
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                        color = if (state.solved) Teal500 else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        state.current.exampleVi.ifEmpty { "Sắp xếp các từ bên dưới thành câu hoàn chỉnh." },
                        Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Cụm cần dùng: ${state.current.text} (${state.current.meaning})", Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.pool.filter { it !in state.placed }.forEach { i ->
                    val isWrong = wrong == i
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = if (isWrong) WrongBorder else BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = if (isWrong) CardDefaults.cardColors(containerColor = WrongFill) else CardDefaults.cardColors(),
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = !failed) {
                            val next = state.tap(i)
                            if (next.mistakes > state.mistakes) wrong = i
                            state = next
                        },
                    ) { Text(words[i], Modifier.padding(horizontal = 14.dp, vertical = 10.dp), fontWeight = FontWeight.SemiBold, color = if (isWrong) Rose500 else Color.Unspecified) }
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            if (state.solved && !state.last) {
                Button(
                    onClick = { state = state.next() },
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                ) { Text("Câu tiếp theo", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
            } else if (!state.solved && !failed) {
                HintBar(state.current, hints, { hints = it })
                com.example.studyheros.ui.components.SkipButton(onSkip)
            }
        }
    }
}
