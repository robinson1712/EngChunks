package com.example.studyheros.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.example.studyheros.ui.components.Pill
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Danh sách bài học từ vựng kèm tiến độ từng bài. */
@Composable
fun VocabLessonsScreen(onOpen: (lesson: Int) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var lessons by remember { mutableStateOf<List<List<VocabEntry>>?>(null) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { lessons = VocabRepository.lessons(context); progress = VocabProgressStore(context).all() } }
    val l = lessons

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Bài học từ vựng", if (l == null) "Đang tải…" else "${l.size} bài · mỗi bài ~20 từ", onBack = onBack)
        if (l == null) Loading(Modifier.weight(1f))
        else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(l, key = { i, _ -> i }) { i, words ->
                val learned = words.count { it.id in progress }
                val mastered = words.count { progress[it.id]?.mastered == true }
                val done = mastered == words.size
                AppCard(Modifier.clickable { onOpen(i) }) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(if (done) Teal500 else MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (done) "✓" else "${i + 1}", fontWeight = FontWeight.Bold,
                                color = if (done) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Bài ${i + 1}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                                Text("$learned/${words.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            AppProgress(learned / words.size.toFloat(), color = if (done) Teal500 else MaterialTheme.colorScheme.primary)
                            if (mastered > 0) Text("$mastered từ đã thuộc", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
        GradientHeader("Bài ${lesson + 1}", "${words.size} từ · xem qua rồi chọn cách học", onBack = onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp)) {
            item {
                AppCard {
                    Column {
                        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary).padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text("Tiếng Anh", Modifier.weight(1.1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text("Loại", Modifier.weight(0.55f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
                            Text("Nghĩa", Modifier.weight(1.3f).padding(start = 10.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Text("Lưu", Modifier.width(36.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
                        }
                        val stripe = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        words.forEachIndexed { i, w ->
                            Row(
                                Modifier.fillMaxWidth().background(if (i % 2 == 1) stripe else Color.Transparent).padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(w.word, Modifier.weight(1.1f).padding(end = 6.dp), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Box(Modifier.weight(0.55f), contentAlignment = Alignment.Center) {
                                    if (w.pos.isNotEmpty()) Pill(w.pos, posColor(w.pos))
                                }
                                Text(w.meaning, Modifier.weight(1.3f).padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                SaveToNotebookIcon(w)
                            }
                        }
                    }
                }
            }
        }
        BottomActions {
            PrimaryButton("🃏  Flashcard", { onMode(0) })
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("🔗  Nối từ", { onMode(1) }, Modifier.weight(1f))
                SecondaryButton("⌨️  Gõ chữ", { onMode(2) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

/** Màu nhãn loại từ: danh từ xanh dương, động từ xanh lá, tính từ tím, trạng từ cam, còn lại xám. */
private fun posColor(pos: String): Color = when (pos.trim().lowercase().substringBefore(' ').trimEnd('.')) {
    "n", "noun" -> Color(0xFF3B82F6)
    "v", "verb" -> Color(0xFF22B573)
    "adj", "adjective" -> Color(0xFF8B5CF6)
    "adv", "adverb" -> Color(0xFFFF8A3D)
    else -> Color(0xFF64748B)
}
