package com.example.studyheros.ui.vocab

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import java.time.LocalDate
import androidx.annotation.DrawableRes
import com.example.studyheros.ui.components.Chevron
import com.example.studyheros.ui.theme.readableOn

/** Một lựa chọn trên màn Flash card. */
class VocabMode(@DrawableRes val icon: Int, val title: String, val description: String, val onClick: () -> Unit)


/** Màu các cột của biểu đồ "Mức ghi nhớ", theo thứ tự nhóm của [ReviewPlan.byLevel]. */
private val LevelColors = listOf(Rose500, Color(0xFFF2711C), Amber500, Teal500, Blue600)

private fun levelName(level: Int) = if (level == SpacedRepetition.INTERVALS.size) "Nhớ sâu" else "LV${level + 1}"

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
 * Một cột của biểu đồ     | openLevel = mức của cột         | mở bảng các từ đang ở mức đó (LevelSheet)
 * Vuốt xuống, chạm ngoài, Back khi bảng đang mở | openLevel = null | đóng bảng
 * Back của máy            | AppRoot                         | về Trang chủ (màn gốc của tab nên không có mũi tên)
 * Hai thẻ lựa chọn chỉ bấm được khi đã đếm được ít nhất 1 từ; cột 0 từ không bấm được.
 */
/** Flash card: chọn ôn theo chủ đề hoặc bài học của bạn, kèm số liệu tiến độ. */
@Composable
fun FlashCardHomeScreen(modes: List<VocabMode>, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var total by remember { mutableStateOf(0) }
    var levels by remember { mutableStateOf(ReviewPlan.byLevel(emptyList(), emptyMap())) }
    var openLevel by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) {
        val words = vm.all().distinctBy { it.id }
        levels = ReviewPlan.byLevel(words, vm.progress()) // chỉ giữ từ còn trong bộ từ, bỏ tiến độ của từ không còn nữa
        total = words.size
    }
    val today = vm.today
    val learned = levels.sumOf { it.size }
    val due = levels.sumOf { words -> words.count { SpacedRepetition.isDue(it.schedule!!, today) } }

    Column(modifier.fillMaxSize()) {
        GradientHeader("Flash card", if (total == 0) "Đang tải…" else "$total từ · $learned đã học · $due cần ôn")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            modes.forEachIndexed { i, m ->
                // [Thẻ "Ôn theo chủ đề" / "Bài học của bạn"] -> m.onClick; chỉ bấm được khi total > 0
                AppCard(Modifier.clickable(enabled = total > 0, onClick = m.onClick)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(m.icon, if (i % 2 == 0) MaterialTheme.colorScheme.primary else Amber500, 48.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(m.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Chevron()
                    }
                }
            }
            LevelChart(levels.map { it.size }, onOpen = { openLevel = it })
        }
    }

    // xoay màn hình thì danh sách nạp lại từ đầu, có từ rồi mới hiện lại bảng
    openLevel?.let { level ->
        val words = levels[level]
        // [Vuốt xuống, chạm ra ngoài, Back] -> đóng bảng
        if (words.isNotEmpty()) LevelSheet(level, words, today, onDismiss = { openLevel = null })
    }
}

/** Số từ ở mỗi mức ôn (LV1–LV4) và "Nhớ sâu" (đã thuộc); [onOpen] nhận mức của cột vừa bấm. */
@Composable
private fun LevelChart(counts: List<Int>, onOpen: (level: Int) -> Unit) {
    val max = maxOf(1, counts.max())
    AppCard {
        Column(Modifier.padding(20.dp)) {
            Text("Mức ghi nhớ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                if (counts.sum() == 0) "Chưa có từ nào, học vài từ để xem thống kê" else "Bấm vào cột để xem từ",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // cao bằng cột cao nhất, kể cả khi máy đặt cỡ chữ lớn, nên nhãn các cột luôn thẳng hàng
            Row(Modifier.padding(top = 16.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                counts.forEachIndexed { i, n ->
                    Column(
                        // [Cột của một mức] -> onOpen(mức); cao hết biểu đồ vì thanh ít từ quá thấp để chạm trúng
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = n > 0, onClickLabel = "Xem từ", role = Role.Button) { onOpen(i) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
                    ) {
                        Text("$n", style = MaterialTheme.typography.labelLarge, color = LevelColors[i].readableOn(MaterialTheme.colorScheme.surface), fontWeight = FontWeight.Bold)
                        Box(Modifier.fillMaxWidth().height(84.dp * n / max + 6.dp).clip(RoundedCornerShape(8.dp)).background(LevelColors[i].copy(alpha = if (n == 0) 0.25f else 1f)))
                        Text(levelName(i), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Bảng trượt từ dưới lên: các từ đang ở một mức, từ đến hạn sớm ở trên (xem [ReviewPlan.byLevel]). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LevelSheet(level: Int, words: List<ReviewItem>, today: LocalDate, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismiss) {
        Row(Modifier.padding(horizontal = ScreenPadding).padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(LevelColors[level]))
            Text("${levelName(level)} · ${words.size} từ", Modifier.padding(start = 10.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        LazyColumn(contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 16.dp)) {
            items(words, key = { it.word.id }) { item ->
                LevelRow(item, today)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

/** Một từ, nghĩa và ngày ôn tới; đã đến hạn thì tô đỏ. */
@Composable
private fun LevelRow(item: ReviewItem, today: LocalDate) {
    val s = item.schedule ?: return
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(item.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(item.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            ReviewPlan.dueText(s, today), Modifier.padding(start = 12.dp), style = MaterialTheme.typography.labelMedium,
            color = if (SpacedRepetition.isDue(s, today)) Rose500.readableOn(MaterialTheme.colorScheme.surface) else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
