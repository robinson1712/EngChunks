package com.example.studyheros.ui.vocab

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500

/** Một lựa chọn trên màn Flash card. */
class VocabMode(val icon: String, val title: String, val description: String, val onClick: () -> Unit)

private val ModeAccents = listOf(Blue600, Amber500)

/*
 * MÀN: Flash card (chọn nguồn từ để ôn, xem thống kê mức nhớ)
 *
 * AI MỞ MÀN NÀY
 *  - Tab "Flash card" ở thanh dưới, hoặc Trang chủ (onOpenVocab): AppRoot (Screen.Vocab).
 * Lấy từ và tiến độ qua FlashCardViewModel; màn này không ghi gì. Danh sách lựa chọn (modes) do AppRoot truyền vào.
 *
 * THAO TÁC TRÊN MÀN       | CHẠY GÌ                         | KẾT QUẢ
 * "Ôn theo chủ đề"        | m.onClick (Screen.FlashTopics)  | sang danh sách chủ đề
 * "Bài học của bạn"       | m.onClick (Screen.MyLessons)    | sang danh sách bài tự tạo
 * Mũi tên quay lại        | onBack                          | về Trang chủ
 * Hai thẻ lựa chọn chỉ bấm được khi đã đếm được ít nhất 1 từ.
 */
/** Flash card: chọn ôn theo chủ đề hoặc bài học của bạn, kèm số liệu tiến độ. */
@Composable
fun FlashCardHomeScreen(modes: List<VocabMode>, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var total by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) {
        val words = vm.all().map { it.id }.toSet()
        progress = vm.progress().filterKeys { it in words } // bỏ tiến độ của từ không còn nữa
        total = words.size
    }
    val today = vm.today
    val due = progress.values.count { SpacedRepetition.isDue(it, today) }

    Column(modifier.fillMaxSize()) {
        // [Mũi tên quay lại] -> onBack (về Trang chủ)
        GradientHeader("Flash card", if (total == 0) "Đang tải…" else "$total từ · ${progress.size} đã học · $due cần ôn", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            modes.forEachIndexed { i, m ->
                // [Thẻ "Ôn theo chủ đề" / "Bài học của bạn"] -> m.onClick; chỉ bấm được khi total > 0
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
            LevelChart(progress.values)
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
