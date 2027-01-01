package com.example.studyheros.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton

/*
 * MÀN: Bài học của bạn (danh sách bài tự tạo)
 *
 * AI MỞ MÀN NÀY
 *  - Thẻ "Bài học của bạn" ở màn Flash card: AppRoot (Screen.MyLessons).
 * Đọc bài qua FlashCardViewModel.myDecks (MyLessonStore); không ghi gì.
 *
 * THAO TÁC TRÊN MÀN    | CHẠY GÌ       | KẾT QUẢ
 * Thẻ một bài          | onOpen(deck)  | sang màn bộ từ (có Sửa bài, Xoá bài)
 * "＋  Thêm bài học"   | onAdd         | sang màn thêm bài
 * Mũi tên quay lại     | onBack        | về màn Flash card
 */
/** Bài học của bạn: các bài tự tạo và nút thêm bài mới. */
@Composable
fun MyLessonsScreen(onOpen: (FlashDeck) -> Unit, onAdd: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var decks by remember { mutableStateOf<List<DeckUi>?>(null) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) { progress = vm.progress(); decks = vm.myDecks() }
    val d = decks

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack (về Flash card)
        GradientHeader("Bài học của bạn", if (d == null) "Đang tải…" else "${d.size} bài · ${d.sumOf { it.words.size }} từ", onBack = onBack)
        when {
            d == null -> Loading(Modifier.weight(1f))
            d.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth()) {
                EmptyState("📝", "Chưa có bài học nào", "Bấm “Thêm bài học”, nhập các từ bạn muốn nhớ rồi luyện bằng nối từ hoặc gõ chữ.")
            }
            // [Thẻ một bài] -> onOpen(deck); chỗ bấm thật nằm trong DeckList
            else -> DeckList(d.map { DeckRow(it.deck.encode(), it.icon, it.title, it.words) { onOpen(it.deck) } }, progress, Modifier.weight(1f))
        }
        BottomActions {
            if (vm.isGuest) Text(
                "Bạn chưa đăng nhập: bài học sẽ bị xoá khi mở lại app.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
            )
            // [Nút "＋  Thêm bài học"] -> onAdd
            PrimaryButton("＋  Thêm bài học", onAdd)
        }
    }
}
