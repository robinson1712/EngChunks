package com.example.studyheros.ui.vocab

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.theme.Teal500
import androidx.compose.ui.graphics.Color
import com.example.studyheros.R
import com.example.studyheros.ui.components.TopicBadge

/** Một dòng trong [DeckList]: chủ đề, bài của chủ đề hoặc bài tự tạo. */
internal class DeckRow(
    val key: String, val icon: String, val title: String, val words: List<VocabEntry>,
    val note: String? = null, val keepIcon: Boolean = false, val tint: Color? = null, val onClick: () -> Unit,
)

/** Danh sách các [DeckRow] kèm tiến độ học; ba màn Ôn theo chủ đề, các bài của chủ đề và Bài học của bạn dùng chung. */
@Composable
internal fun DeckList(rows: List<DeckRow>, progress: Map<Int, SpacedRepetition.Schedule>, modifier: Modifier = Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(rows, key = { it.key }) { d ->
            val learned = d.words.count { it.id in progress }
            val mastered = d.words.count { progress[it.id]?.mastered == true }
            val done = d.words.isNotEmpty() && mastered == d.words.size
            // [Thẻ chủ đề hoặc bài] -> onClick của dòng (ba màn danh sách dùng chung)
            AppCard(Modifier.clickable(onClick = d.onClick)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    val tint = if (done) Teal500 else d.tint ?: MaterialTheme.colorScheme.primary
                    if (done && !d.keepIcon) IconBadge(R.drawable.sym_check, tint) else TopicBadge(d.icon, tint)
                    Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(d.title, Modifier.weight(1f).padding(end = 10.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                            Text("$learned/${d.words.size} từ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppProgress(learned / maxOf(1, d.words.size).toFloat(), color = if (done) Teal500 else MaterialTheme.colorScheme.primary)
                        val notes = listOfNotNull(d.note, "$mastered từ đã thuộc".takeIf { mastered > 0 })
                        if (notes.isNotEmpty()) Text(notes.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Vòng quay lúc đang đọc dữ liệu, dùng ở Bài học của bạn và màn bộ từ. */
@Composable
internal fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
