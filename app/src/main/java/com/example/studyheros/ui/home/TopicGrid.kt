package com.example.studyheros.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.studyheros.domain.model.Topic
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.TopicBadge
import com.example.studyheros.ui.theme.FunPalette

/** Số cột của lưới chủ đề theo bề rộng màn: 2 cột, từ 600dp thì 4 cột. */
internal fun topicColumns(screenWidthDp: Int): Int = if (screenWidthDp >= 600) 4 else 2

/** Lưới chủ đề ở Trang chủ: các ô cùng hàng cao bằng nhau, hàng cuối thiếu ô thì chừa trống. [lessonCount] là số bài theo id chủ đề. */
@Composable
internal fun TopicGrid(topics: List<Topic>, lessonCount: Map<String, Int>, columns: Int, onOpen: (topicId: String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        topics.chunked(columns).forEachIndexed { row, items ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEachIndexed { i, t ->
                    // [Thẻ chủ đề] -> onOpen(id)
                    AppCard(Modifier.weight(1f).fillMaxHeight().clickable { onOpen(t.id) }) {
                        Column(Modifier.padding(14.dp)) {
                            TopicBadge(t.emoji, FunPalette[(row * columns + i) % FunPalette.size], 44.dp)
                            Text(
                                t.name, Modifier.padding(top = 10.dp), style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "${lessonCount[t.id] ?: 0} bài học",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
