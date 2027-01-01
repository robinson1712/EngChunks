package com.example.studyheros.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.theme.FunPalette

/*
 * MÀN: Ôn theo chủ đề (danh sách chủ đề)
 *
 * AI MỞ MÀN NÀY
 *  - Thẻ "Ôn theo chủ đề" ở màn Flash card: AppRoot (Screen.FlashTopics).
 * Lấy chủ đề và tiến độ qua FlashCardViewModel; không ghi gì.
 *
 * THAO TÁC TRÊN MÀN    | CHẠY GÌ     | KẾT QUẢ
 * Thẻ một chủ đề       | onOpen(id)  | sang danh sách bài của chủ đề
 * Mũi tên quay lại     | onBack      | về màn Flash card
 */
/** Ôn theo chủ đề: danh sách chủ đề kèm số bài và số từ đã học. */
@Composable
fun FlashCardTopicsScreen(onOpen: (topicId: String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    val topics = remember { vm.topics() }
    LaunchedEffect(Unit) { progress = vm.progress() }
    // đếm theo id vì nhiều chủ đề có thể dùng chung một cụm
    val words = remember(topics) { topics.flatMap { it.words }.distinctBy { it.id }.size }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack (về Flash card)
        GradientHeader("Ôn theo chủ đề", "${topics.size} chủ đề · ${topics.sumOf { it.lessons }} bài · $words từ", onBack = onBack)
        // [Thẻ chủ đề] -> onOpen(id chủ đề); chỗ bấm thật nằm trong DeckList
        val rows = topics.mapIndexed { i, t -> DeckRow(t.id, t.icon, t.title, t.words, note = "${t.lessons} bài", tint = FunPalette[i % FunPalette.size]) { onOpen(t.id) } }
        DeckList(rows, progress, Modifier.weight(1f))
    }
}
