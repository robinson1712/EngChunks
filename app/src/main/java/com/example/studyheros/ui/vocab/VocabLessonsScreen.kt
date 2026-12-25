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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studyheros.data.VocabProgressStore
import com.example.studyheros.data.VocabRepository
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
                        Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer).padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text("English", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Tiếng Việt", Modifier.weight(1.3f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        words.forEachIndexed { i, w ->
                            if (i > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)))
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                                val posColor = MaterialTheme.colorScheme.primary
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(w.word) }
                                        if (w.pos.isNotEmpty()) withStyle(SpanStyle(color = posColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)) { append("  " + w.pos) }
                                    },
                                    Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(w.meaning, Modifier.weight(1.3f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
