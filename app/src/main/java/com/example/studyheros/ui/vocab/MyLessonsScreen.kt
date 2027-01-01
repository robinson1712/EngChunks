package com.example.studyheros.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.rememberOnline
import com.example.studyheros.R

/*
 * MÀN: Bài học của bạn (danh sách bài tự tạo)
 *
 * AI MỞ MÀN NÀY
 *  - Thẻ "Bài học của bạn" ở màn Flash card: AppRoot (Screen.MyLessons).
 * Đọc bài qua FlashCardViewModel.myDecks (MyLessonRepository), danh sách tự đổi khi bài đổi; không ghi gì.
 *
 * THAO TÁC TRÊN MÀN    | CHẠY GÌ       | KẾT QUẢ
 * Thẻ một bài          | onOpen(deck)  | sang màn bộ từ (có Sửa bài, Xoá bài)
 * "Thêm bài học"       | onAdd         | sang màn thêm bài
 * Mũi tên quay lại     | onBack        | về màn Flash card
 */
/** Bài học của bạn: các bài tự tạo và nút thêm bài mới. */
@Composable
fun MyLessonsScreen(onOpen: (FlashDeck) -> Unit, onAdd: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    val state by vm.myDecks.collectAsState()
    val d = state?.decks
    val online = rememberOnline()
    // mất mạng mà máy trống thì chưa biết tài khoản có bài hay không
    val unknown = d?.isEmpty() == true && !vm.isGuest && !online

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack (về Flash card)
        val subtitle = when {
            d == null -> "Đang tải…"
            unknown -> "Đang ngoại tuyến"
            else -> "${d.size} bài · ${d.sumOf { it.words.size }} từ"
        }
        GradientHeader("Bài học của bạn", subtitle, onBack = onBack)
        when {
            d == null -> Loading(Modifier.weight(1f))
            d.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth()) {
                if (unknown) EmptyState(R.drawable.sym_wifi_off, "Chưa tải được bài học", "Có mạng lại thì các bài bạn đã làm trên máy khác tự hiện ở đây.")
                else EmptyState(R.drawable.sym_edit_note, "Chưa có bài học nào", "Bấm “Thêm bài học”, nhập các từ bạn muốn nhớ rồi luyện bằng nối từ hoặc gõ chữ.")
            }
            // [Thẻ một bài] -> onOpen(deck); chỗ bấm thật nằm trong DeckList
            else -> DeckList(d.map { DeckRow(it.deck.encode(), it.icon, it.title, it.words) { onOpen(it.deck) } }, state?.progress.orEmpty(), Modifier.weight(1f))
        }
        BottomActions {
            if (vm.isGuest) Text(
                "Bạn chưa đăng nhập: bài học sẽ bị xoá khi mở lại app.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
            )
            // [Nút "Thêm bài học"] -> onAdd
            PrimaryButton("Thêm bài học", onAdd, icon = R.drawable.sym_add)
        }
    }
}
