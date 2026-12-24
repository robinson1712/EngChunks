package com.example.studyheros.ui.games

import com.example.studyheros.ui.components.BlockCard
import com.example.studyheros.ui.theme.BlockShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.Chunk
import com.example.studyheros.domain.MatchState
import com.example.studyheros.domain.HintState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.delay

/** Trò 1: chạm một cụm bên trái rồi chạm nghĩa tương ứng bên phải. [onFinish] nhận true nếu không nhầm lần nào. */
@Composable
fun MatchGameScreen(chunks: List<Chunk>, onBack: () -> Unit, onFinish: (Boolean) -> Unit, onSkip: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val meanings = remember(chunks) { chunks.shuffled(java.util.Random(chunks.joinToString { it.id }.hashCode().toLong())) }
    var state by remember { mutableStateOf(MatchState(chunks.size)) }
    var picked by remember { mutableStateOf<String?>(null) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var hints by remember { mutableStateOf(HintState()) }
    LaunchedEffect(wrong) { if (wrong != null) { delay(500); wrong = null } }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Nối cụm với nghĩa", "Chạm cụm bên trái, rồi chạm nghĩa đúng bên phải", onBack = onBack)
        LinearProgressIndicator(
            progress = { state.matched.size / state.total.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        )
        Row(Modifier.weight(1f).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                chunks.forEach { c ->
                    Tile(c.text, matched = c.id in state.matched, selected = picked == c.id, wrong = false) {
                        if (c.id !in state.matched) picked = c.id
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                meanings.forEach { m ->
                    Tile(m.meaning, matched = m.id in state.matched, selected = false, wrong = wrong == m.id) {
                        val p = picked ?: return@Tile
                        if (m.id in state.matched) return@Tile
                        state = state.answer(p, m.id)
                        if (p != m.id) wrong = m.id
                        picked = null
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.done) {
                Text(
                    if (state.correctWithoutHint) "🎉 Tuyệt vời, không nhầm lần nào!" else "✅ Xong rồi, nhầm ${state.mistakes} lần",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Button(
                    onClick = { onFinish(state.correctWithoutHint && !hints.anyUsed) },
                    shape = BlockShape, modifier = Modifier.fillMaxWidth(),
                ) { Text("Tiếp tục", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
            } else {
                // gợi ý cho cụm đang chọn, nếu chưa chọn thì cho cụm đầu tiên chưa nối
                chunks.firstOrNull { it.id == picked || (picked == null && it.id !in state.matched) }?.let { HintBar(it, hints, { h -> hints = h }) }
                Text("Nhầm: ${state.mistakes}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                onSkip?.let { com.example.studyheros.ui.components.SkipButton(it) }
            }
        }
    }
}

@Composable
private fun Tile(text: String, matched: Boolean, selected: Boolean, wrong: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val border = when { wrong -> Rose500; matched -> Teal500; selected -> primary; else -> MaterialTheme.colorScheme.outlineVariant }
    BlockCard(
        shape = BlockShape,
        border = BorderStroke(if (selected || wrong || matched) 2.dp else 1.dp, border),
        colors = CardDefaults.cardColors(
            containerColor = when {
                matched -> Teal500.copy(alpha = 0.15f)
                selected -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
            },
        ),
        modifier = Modifier.fillMaxWidth().clip(BlockShape).clickable(enabled = !matched, onClick = onClick),
    ) {
        Text(
            text, Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
