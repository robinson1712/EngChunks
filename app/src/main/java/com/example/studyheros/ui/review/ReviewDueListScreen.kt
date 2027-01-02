package com.example.studyheros.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.R
import com.example.studyheros.domain.DuePick
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import java.time.LocalDate

/*
 * MÀN: Từ cần ôn (mọi từ đến hạn của App gợi ý, bỏ tick từ chưa muốn ôn)
 *
 * AI MỞ MÀN NÀY
 *  - Màn Ôn tập, nút "Xem và chọn từ": AppRoot.
 * Danh sách lấy từ ReviewHomeViewModel. Từ bỏ tick do AppRoot giữ (dueSkipped), không ghi database.
 *
 * THAO TÁC TRÊN MÀN                 | CHẠY GÌ                    | KẾT QUẢ
 * Chạm thẻ từ hoặc ô tick           | DuePick.toggle, onSkip     | bỏ tick hoặc tick lại từ
 * "Chọn tất cả" / "Bỏ chọn tất cả"  | DuePick.toggleAll, onSkip  | tick hết hoặc bỏ hết
 * "Ôn {k} từ đã chọn"               | choosing = true            | hộp thoại "Chọn cách ôn"
 * Chọn một cách trong hộp thoại     | onStart(cách ôn)           | mở lượt ôn các từ được tick
 * "Về Ôn tập", nút quay lại         | onBack                     | về màn Ôn tập
 */
/** Danh sách từ đến hạn của App gợi ý; [skipped] = id các từ đang bị bỏ tick (xem DuePick). */
@Composable
fun ReviewDueListScreen(skipped: Set<Int>, onSkip: (Set<Int>) -> Unit, onStart: (ReviewStyle) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm: ReviewHomeViewModel = viewModel()
    val ui by vm.state.collectAsState()
    ReviewDueList(ui?.due, vm.today, skipped, onSkip, onStart, onBack, modifier)
}

/** Phần vẽ của màn, không đọc ViewModel để test riêng được. [due] = các từ đến hạn theo thứ tự ôn; null = đang tải. */
@Composable
internal fun ReviewDueList(
    due: List<ReviewItem>?, today: LocalDate, skipped: Set<Int>,
    onSkip: (Set<Int>) -> Unit, onStart: (ReviewStyle) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    // khai báo ngoài nhánh đang tải để vị trí cuộn còn nguyên khi xoay màn hình
    val list = rememberLazyListState()
    val chosen = due?.let { DuePick.picked(it, skipped) }.orEmpty().mapTo(HashSet()) { it.word.id }
    // hộp thoại đang mở mà hết từ được tick (danh sách tự đổi) thì không còn gì để ôn
    if (choosing && chosen.isNotEmpty()) ReviewStyleDialog(onStyle = { choosing = false; onStart(it) }, onDismiss = { choosing = false })

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Nút quay lại] -> onBack
        GradientHeader(
            "Từ cần ôn",
            when {
                due == null -> "Đang tải…"
                due.isEmpty() -> "Không có thẻ cần ôn"
                else -> "Đang chọn ${chosen.size}/${due.size} từ"
            },
            onBack = onBack,
        )
        when {
            due == null -> Spacer(Modifier.weight(1f))
            due.isEmpty() -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    EmptyState(R.drawable.sym_partly_cloudy_day, "Hôm nay không có thẻ nào đến hạn", "Học thêm một bài mới hoặc quay lại vào ngày mai nhé!")
                }
                BottomActions { SecondaryButton("Về Ôn tập", onBack) }
            }
            else -> {
                Row(Modifier.fillMaxWidth().padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.End) {
                    // [Nút "Chọn tất cả" / "Bỏ chọn tất cả"] -> DuePick.toggleAll, onSkip
                    TextButton({ onSkip(DuePick.toggleAll(due, skipped)) }) { Text(if (chosen.size < due.size) "Chọn tất cả" else "Bỏ chọn tất cả") }
                }
                LazyColumn(
                    Modifier.weight(1f), state = list,
                    contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(due, key = { it.word.id }) { item ->
                        val id = item.word.id
                        val note = item.schedule?.let { "${ReviewPlan.reason(it, today)} · còn nhớ khoảng ${ForgettingCurve.percent(it, today)}%" } ?: "Từ mới"
                        // [Chạm thẻ từ hoặc ô tick] -> DuePick.toggle, onSkip
                        WordPickCard(item, id in chosen, note) { onSkip(DuePick.toggle(due, skipped, id)) }
                    }
                }
                // [Nút "Ôn {k} từ đã chọn"] -> mở hộp thoại "Chọn cách ôn"
                BottomActions { PrimaryButton("Ôn ${chosen.size} từ đã chọn", { choosing = true }, enabled = chosen.isNotEmpty()) }
            }
        }
    }
}
