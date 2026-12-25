package com.example.studyheros.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SectionTitle
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Một chế độ học từ vựng trên màn Từ vựng. */
class VocabMode(val icon: String, val title: String, val description: String, val onClick: () -> Unit)

private val ModeAccents = listOf(Blue600, Amber500, Teal500, Rose500)

/** Chọn chế độ học từ vựng, kèm số liệu tiến độ. */
@Composable
fun VocabHubScreen(modes: List<VocabMode>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var total by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { total = VocabRepository.all(context).size; progress = VocabProgressStore(context).all() }
    }
    val today = remember { LocalDate.now(XpStreak.VN) }
    val due = progress.values.count { SpacedRepetition.isDue(it, today) }

    Column(modifier.fillMaxSize()) {
        GradientHeader("Từ vựng", if (total == 0) "Đang tải…" else "$total từ · ${progress.size} đã học · $due cần ôn", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LevelChart(progress.values)
            SectionTitle("Chế độ học", Modifier.padding(top = 4.dp))
            modes.forEachIndexed { i, m ->
                AppCard(Modifier.clickable(enabled = total > 0, onClick = m.onClick)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(m.icon, ModeAccents[i % ModeAccents.size], 48.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(m.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    AppCard {
        Column(Modifier.padding(20.dp)) {
            Text("Mức ghi nhớ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                if (counts.sum() == 0) "Chưa có từ nào, học vài từ để xem thống kê" else "Số từ ở mỗi mức ôn tập",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.padding(top = 16.dp).height(if (counts.sum() == 0) 64.dp else 132.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                counts.forEachIndexed { i, n ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("$n", style = MaterialTheme.typography.labelLarge, color = colors[i], fontWeight = FontWeight.Bold)
                        Box(Modifier.fillMaxWidth().height(84.dp * n / max + 6.dp).clip(RoundedCornerShape(8.dp)).background(colors[i].copy(alpha = if (n == 0) 0.25f else 1f)))
                        Text(if (i == counts.lastIndex) "Nhớ sâu" else "LV${i + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}
