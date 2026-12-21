package com.example.englishstudyapp.ui.notebook

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.SessionResultStore
import com.example.englishstudyapp.ui.common.rememberSpeaker
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Các lượt đã nói, mới nhất trước; chạm để xem lại bài của mình, cụm đã dùng và bài mẫu. */
@Composable
internal fun SpokenList(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val results = remember { SessionResultStore(context).all().asReversed() }
    val speak = rememberSpeaker()
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    if (results.isEmpty()) {
        Text("Chưa có bài nói nào. Nói xong câu đầu tiên, bài sẽ nằm ở đây.", modifier.fillMaxWidth().padding(32.dp), color = muted)
        return
    }
    LazyColumn(modifier, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(results) { i, r ->
            val question = ContentRepository.question(r.questionId) ?: return@itemsIndexed
            val topic = ContentRepository.topics().first { it.id == question.topicId }
            val used = ContentRepository.chunks(question).filter { it.id in r.usedChunkIds }
            Card(onClick = { open = if (open == i) null else i }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val date = LocalDate.parse(r.date).format(DateTimeFormatter.ofPattern("dd/MM"))
                    Text("${topic.emoji} ${topic.name} · Part ${question.part} · $date", style = MaterialTheme.typography.labelMedium, color = muted)
                    Text(question.text, fontWeight = FontWeight.SemiBold)
                    if (open != i) Text("${used.size} cụm đã dùng · chạm để xem", style = MaterialTheme.typography.bodySmall, color = muted)
                    else {
                        Text("Bạn đã nói", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(r.transcript)
                        used.forEach { Text("✓ ${it.text}: ${it.meaning}", color = MaterialTheme.colorScheme.secondary) }
                        Text("Bài mẫu", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(question.sampleSimple)
                        TextButton({ speak(question.sampleSimple) }) { Text("🔊 Nghe bài mẫu") }
                    }
                }
            }
        }
    }
}
