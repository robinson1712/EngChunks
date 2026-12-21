package com.example.englishstudyapp.ui.result

import com.example.englishstudyapp.domain.AiFeedback
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import com.example.englishstudyapp.ui.common.GiotMood
import com.example.englishstudyapp.ui.common.GiotMascot
import com.example.englishstudyapp.ui.common.Confetti
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.englishstudyapp.data.SettingsStore
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.Question
import com.example.englishstudyapp.domain.SessionResult
import com.example.englishstudyapp.ui.common.rememberSpeaker
import com.example.englishstudyapp.ui.components.GradientHeader

/** Lượt nói đã lưu: XP, cụm đã dùng, bài vừa nói và bài mẫu để so sánh. */
@Composable
fun ResultScreen(
    question: Question,
    chunks: List<Chunk>,
    result: SessionResult,
    onRetry: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val speak = rememberSpeaker()
    val context = LocalContext.current
    var strong by rememberSaveable { mutableStateOf(SettingsStore(context).level?.strongSample == true) }
    val sample = if (strong) question.sampleStrong else question.sampleSimple

    Box(modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        GradientHeader("Đã lưu lượt nói", "+${result.xp} XP · ${result.usedChunkIds.size} cụm đã dùng")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GiotMascot(Modifier.align(Alignment.CenterHorizontally), GiotMood.HAPPY, 88.dp)
            Section("Cụm của lượt này") {
                chunks.forEach {
                    val used = it.id in result.usedChunkIds
                    Text(
                        (if (used) "✓ " else "○ ") + "${it.text}: ${it.meaning}" + if (used) "" else " (chưa dùng)",
                        color = if (used) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Section("Bạn đã nói") { Text(result.transcript) }
            AiReview(AiFeedback.prompt(question.text, result.transcript, SettingsStore(context).level?.label ?: "B1", chunks.map { it.text }))
            Section(if (strong) "Bài mẫu nâng cao" else "Bài mẫu") {
                Text(sample)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { speak(sample) }) { Text("Nghe") }
                    TextButton(onClick = { strong = !strong }) { Text(if (strong) "Xem bản dễ" else "Xem bản nâng cao") }
                }
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onRetry, Modifier.weight(1f)) { Text("Nói lại") }
            Button(onDone, Modifier.weight(1f)) { Text("Xong") }
        }
    }
    Confetti(Modifier.matchParentSize())
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}
