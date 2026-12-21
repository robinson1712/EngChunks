package com.example.englishstudyapp.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.VocabProgressStore
import com.example.englishstudyapp.data.VocabRepository
import com.example.englishstudyapp.domain.SpacedRepetition
import com.example.englishstudyapp.domain.VocabEntry
import com.example.englishstudyapp.ui.components.GradientHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Danh sách ~355 bài học từ vựng kèm tiến độ từng bài. */
@Composable
fun VocabLessonsScreen(onOpen: (lesson: Int) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var lessons by remember { mutableStateOf<List<List<VocabEntry>>?>(null) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { lessons = VocabRepository.lessons(context); progress = VocabProgressStore(context).all() } }
    val l = lessons

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Bài học từ vựng", if (l == null) "Đang tải…" else "${l.size} bài · mỗi bài ~20 từ", onBack = onBack)
        if (l != null) LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(l, key = { i, _ -> i }) { i, words ->
                val learned = words.count { it.id in progress }
                val mastered = words.count { progress[it.id]?.mastered == true }
                Card(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { onOpen(i) }, shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Bài ${i + 1}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                            Text("$learned/${words.size} đã học · $mastered đã thuộc", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (mastered == words.size) Text("✅")
                    }
                }
            }
        }
    }
}

/** Một bài học: xem danh sách từ rồi chọn chế độ học. */
@Composable
fun VocabLessonScreen(lesson: Int, onMode: (mode: Int) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var words by remember { mutableStateOf<List<VocabEntry>>(emptyList()) }
    LaunchedEffect(lesson) { withContext(Dispatchers.IO) { words = VocabRepository.lessons(context)[lesson] } }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Bài ${lesson + 1}", "${words.size} từ", onBack = onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(words) { _, w ->
                Column {
                    Text(w.word + if (w.pos.isNotEmpty()) "  (${w.pos})" else "", fontWeight = FontWeight.SemiBold)
                    Text(w.meaning, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ onMode(0) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("🃏 Flashcard") }
            OutlinedButton({ onMode(1) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("🔗 Nối từ") }
            OutlinedButton({ onMode(2) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("⌨️ Gõ chữ") }
        }
    }
}
