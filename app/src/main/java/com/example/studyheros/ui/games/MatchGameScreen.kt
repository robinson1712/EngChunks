package com.example.studyheros.ui.games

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
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.domain.MatchState
import com.example.studyheros.domain.HintState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.delay

/**
 * Trò 1: chạm một cụm bên trái rồi chạm nghĩa tương ứng bên phải. [onFinish] nhận (không nhầm lần nào, điểm bài).
 * Có [failAfter] thì sai đủ số lần đó là trượt bài: báo 0 điểm rồi tự chuyển tiếp.
 */
@Composable
fun MatchGameScreen(
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onFinish: (clean: Boolean, score: Int) -> Unit,
    onSkip: (() -> Unit)? = null,
    failAfter: Int? = null,
    modifier: Modifier = Modifier,
) {
    val meanings = remember(chunks) { chunks.shuffled(java.util.Random(chunks.joinToString { it.id }.hashCode().toLong())) }
    var state by remember { mutableStateOf(MatchState(chunks.size)) }
    var picked by remember { mutableStateOf<String?>(null) }
    // cặp vừa nối sai (id cụm bên trái, id cụm của nghĩa bên phải): cả hai ô tô đỏ trong chốc lát
    var wrong by remember { mutableStateOf<Pair<String, String>?>(null) }
    var hints by remember { mutableStateOf(HintState()) }
    LaunchedEffect(wrong) { if (wrong != null) { delay(500); wrong = null } }
    val scored = failAfter != null
    val failed = scored && LessonScore.failed(state.mistakes) && !state.done
    val showScore = rememberShowScore(scored && (failed || state.done))
    if (showScore) ScoreDialog("Nối cụm với nghĩa", state.mistakes) {
        onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.mistakes))
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Nối cụm với nghĩa", "Chạm cụm bên trái, rồi chạm nghĩa đúng bên phải", onBack = onBack)
        LinearProgressIndicator(
            progress = { state.matched.size / state.total.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        )
        Row(Modifier.weight(1f).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                chunks.forEach { c ->
                    Tile(c.text, matched = c.id in state.matched, selected = picked == c.id, wrong = wrong?.first == c.id) {
                        if (c.id !in state.matched && !failed) picked = c.id
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                meanings.forEach { m ->
                    Tile(m.meaning, matched = m.id in state.matched, selected = false, wrong = wrong?.second == m.id) {
                        if (failed) return@Tile
                        val p = picked ?: return@Tile
                        if (m.id in state.matched) return@Tile
                        state = state.answer(p, m.id)
                        if (p != m.id) wrong = p to m.id
                        picked = null
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.done && !scored) {
                // không chấm điểm (nối từ vựng): giữ lời khen và nút tiếp tục như cũ
                Text(
                    if (state.correctWithoutHint) "🎉 Tuyệt vời, không nhầm lần nào!" else "✅ Xong rồi, nhầm ${state.mistakes} lần",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                Button(
                    onClick = { onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.mistakes)) },
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                ) { Text("Tiếp tục", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
            } else if (!state.done && !failed) {
                // gợi ý cho cụm đang chọn, nếu chưa chọn thì cho cụm đầu tiên chưa nối
                chunks.firstOrNull { it.id == picked || (picked == null && it.id !in state.matched) }?.let { HintBar(it, hints, { h -> hints = h }) }
                if (!scored) Text("Nhầm: ${state.mistakes}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                onSkip?.let { com.example.studyheros.ui.components.SkipButton(it) }
            }
        }
    }
}

@Composable
private fun Tile(text: String, matched: Boolean, selected: Boolean, wrong: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    val border = when { wrong -> Rose500; matched -> Teal500; selected -> primary; else -> MaterialTheme.colorScheme.outlineVariant }
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected || wrong || matched) 2.dp else 1.dp, border),
        colors = CardDefaults.cardColors(
            containerColor = when {
                wrong -> WrongFill
                matched -> Teal500.copy(alpha = 0.15f)
                selected -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
            },
        ),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(enabled = !matched, onClick = onClick),
    ) {
        Text(
            text, Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium, color = if (wrong) Rose500 else androidx.compose.ui.graphics.Color.Unspecified,
        )
    }
}
