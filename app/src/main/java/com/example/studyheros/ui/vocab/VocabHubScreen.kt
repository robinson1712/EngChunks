package com.example.studyheros.ui.vocab

import com.example.studyheros.ui.components.BlockCard
import com.example.studyheros.ui.theme.BlockShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.VocabProgressStore
import com.example.studyheros.data.VocabRepository
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.GradientHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Chọn chế độ học từ vựng, kèm số liệu tiến độ. [modes] là danh sách (tên, mô tả, hành động). */
@Composable
fun VocabHubScreen(modes: List<Triple<String, String, () -> Unit>>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var total by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { total = VocabRepository.all(context).size; progress = VocabProgressStore(context).all() }
    }
    val today = remember { LocalDate.now(XpStreak.VN) }
    val due = progress.values.count { SpacedRepetition.isDue(it, today) }

    Column(modifier.fillMaxSize()) {
        GradientHeader("Vocabulary", if (total == 0) "Đang tải…" else "$total từ · ${progress.size} đã học · $due cần ôn", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LevelChart(progress.values)
            modes.forEach { (title, desc, go) ->
                BlockCard(Modifier.fillMaxWidth().clip(BlockShape).clickable(enabled = total > 0, onClick = go), shape = BlockShape) {
                    Column(Modifier.padding(18.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(desc, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Số từ ở mỗi mức ôn (LV1–LV4) và "Nhớ sâu" (đã thuộc). */
@Composable
private fun LevelChart(schedules: Collection<SpacedRepetition.Schedule>) {
    val colors = listOf(Rose500, Color(0xFFF2711C), Amber500, Teal500, Blue600)
    val counts = SpacedRepetition.INTERVALS.indices.map { lv -> schedules.count { !it.mastered && it.level == lv } } + schedules.count { it.mastered }
    val max = maxOf(1, counts.max())
    BlockCard(Modifier.fillMaxWidth(), shape = BlockShape) {
        Column(Modifier.padding(20.dp)) {
            Text("Thống kê", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Row(Modifier.padding(top = 16.dp).height(140.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                counts.forEachIndexed { i, n ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$n", color = colors[i], fontWeight = FontWeight.Bold)
                        Box(Modifier.fillMaxWidth().height((6 + 84 * n / max).dp).clip(BlockShape).background(colors[i]))
                        Text(if (i == counts.lastIndex) "Nhớ sâu" else "LV${i + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}
