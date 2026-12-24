package com.example.studyheros.ui.games

import com.example.studyheros.ui.components.BlockCard
import com.example.studyheros.ui.theme.BlockShape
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
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Teal500

/** Trò 3: ghép mảnh thành câu. [onFinish] nhận true nếu cả lượt không nhầm lần nào. */
@Composable
fun SentenceBuildGameScreen(chunks: List<Chunk>, onBack: () -> Unit, onFinish: (Boolean) -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    var state by remember { mutableStateOf(SentenceBuildState(chunks)) }
    var hints by remember { mutableStateOf(HintState()) }
    val words = state.words

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ghép câu", "Câu ${state.index + 1}/${chunks.size}", onBack = onBack)
        LinearProgressIndicator(
            progress = { state.index / chunks.size.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        )
        Column(Modifier.weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BlockCard(shape = BlockShape, modifier = Modifier.fillMaxWidth()) {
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
                    BlockCard(
                        shape = BlockShape,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clip(BlockShape).clickable { state = state.tap(i) },
                    ) { Text(words[i], Modifier.padding(horizontal = 14.dp, vertical = 10.dp), fontWeight = FontWeight.SemiBold) }
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            if (!state.solved) HintBar(state.current, hints, { hints = it })
            if (state.solved) {
                Button(
                    onClick = { if (state.last) onFinish(state.correctWithoutHint && !hints.anyUsed) else state = state.next() },
                    shape = BlockShape, modifier = Modifier.fillMaxWidth(),
                ) { Text(if (state.last) "Hoàn thành" else "Câu tiếp theo", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
            } else {
                Text("Nhầm: ${state.mistakes}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                com.example.studyheros.ui.components.SkipButton(onSkip)
            }
        }
    }
}
