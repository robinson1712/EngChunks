package com.example.studyheros.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.ui.common.rememberSpeaker
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.RecallButtons
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.components.flipCardMinHeight
import com.example.studyheros.R
import com.example.studyheros.ui.components.TonalButton
import com.example.studyheros.ui.theme.Amber500

/*
 * MÀN: "Ôn hôm nay" hoặc "Ôn từ bạn chọn" (lần lượt từng thẻ, tự chấm nhớ hay chưa)
 *
 * AI MỞ MÀN NÀY
 *  - Màn Ôn tập, nút "Ôn ngay {n} thẻ" hoặc "Ôn {n} từ đã chọn": AppRoot.
 *  - Màn Chọn từ, nút "Ôn {n} từ đã chọn": AppRoot.
 *  - Bấm thông báo nhắc ôn khi app chưa mở: MainActivity truyền startOnReview cho AppRoot.
 * Dữ liệu lấy và ghi qua ReviewSessionViewModel -> ReviewRepository -> bảng vocab_progress, progress, day_xp.
 *
 * THAO TÁC TRÊN MÀN       | CHẠY GÌ            | KẾT QUẢ
 * "Nghe"                  | speak              | Đọc từ, không lưu gì
 * "Hiện nghĩa"            | vm.reveal          | Lật nghĩa, chưa lưu gì
 * "Chưa nhớ" / "Đã nhớ"   | vm.answer          | Ghi lịch ôn mới và XP, sang thẻ sau
 * "Ôn tiếp"               | vm.restart         | Lấy phiên mới gồm các thẻ đến hạn còn lại
 * "Ôn lại lượt nữa"       | vm.restart         | Ôn lại các từ tự chọn
 * "Về Ôn tập"             | onBack             | Về màn Ôn tập
 * Nút quay lại            | onBack             | Về màn Ôn tập; các thẻ đã chấm vẫn được lưu
 */
/** Một phiên ôn của nhánh [mode]: lần lượt từng thẻ/từ, tự chấm nhớ/chưa nhớ rồi cập nhật lịch ôn. */
@Composable
fun ReviewSessionScreen(mode: ReviewMode, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm: ReviewSessionViewModel = viewModel()
    LaunchedEffect(mode) { vm.start(mode) }
    val ui = vm.state.collectAsState().value ?: return
    val queue = ui.queue
    val index = ui.index
    val revealed = ui.revealed

    val speak = rememberSpeaker()
    val title = if (mode == ReviewMode.SMART) "Ôn hôm nay" else "Ôn từ bạn chọn"

    val minHeight = flipCardMinHeight(240.dp)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Nút quay lại] -> onBack
        GradientHeader(title, if (queue.isEmpty()) "Không có thẻ cần ôn" else "Thẻ ${minOf(index + 1, queue.size)}/${queue.size}", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            when {
                queue.isEmpty() && mode == ReviewMode.PICKED -> EmptyState(R.drawable.sym_touch_app, "Bạn chưa chọn từ nào", "Quay lại và bấm “Chọn từ” để thêm từ muốn ôn.")
                queue.isEmpty() -> EmptyState(R.drawable.sym_partly_cloudy_day, "Hôm nay không có thẻ nào đến hạn", "Học thêm một bài mới hoặc quay lại vào ngày mai nhé!")
                ui.done -> EmptyState(
                    R.drawable.sym_celebration, "Xong ${queue.size} thẻ", tint = Amber500,
                    body =
                    (if (ui.xp > 0) "+${ui.xp} XP · " else "") + when {
                        ui.remaining > 0 -> "còn ${ui.remaining} thẻ đến hạn"
                        ui.changed -> "lịch ôn đã được cập nhật"
                        // chưa ghi xong thì chưa biết lịch có đổi không
                        ui.writing > 0 -> "đang lưu lịch ôn…"
                        else -> "hôm nay đã ôn rồi, lịch ôn giữ nguyên"
                    },
                )
                else -> {
                    val item = queue[index]
                    AppProgress(index / queue.size.toFloat())
                    AppCard(Modifier.heightIn(min = minHeight)) {
                        Column(
                            Modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = 28.dp, vertical = if (minHeight < 240.dp) 12.dp else 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                        ) {
                            val again = queue.take(index).any { it.text == item.text }
                            Pill(if (again) "Gặp lại lần nữa" else item.schedule?.let { "Còn nhớ khoảng ${ForgettingCurve.percent(it, vm.today)}%" } ?: "Từ mới", MaterialTheme.colorScheme.primary)
                            Text(item.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text(
                                if (revealed) item.meaning else if (item.isNew) "Bạn đã biết nghĩa của từ này chưa?" else "Bạn còn nhớ nghĩa không?",
                                style = if (revealed) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                                color = if (revealed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (revealed) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center,
                            )
                            // [Nút "Nghe"] -> speak: đọc từ tiếng Anh
                            TonalButton("Nghe", R.drawable.sym_volume_up, { speak(item.text) })
                        }
                    }
                }
            }
        }
        BottomActions {
            if (!ui.done) {
                // [Nút "Hiện nghĩa"] -> vm.reveal; hiện khi chưa lật
                if (!revealed) PrimaryButton("Hiện nghĩa", vm::reveal)
                // [Nút "Chưa nhớ" / "Đã nhớ"] -> vm.answer(false / true); hiện sau khi lật
                else RecallButtons(vm::answer)
            } else {
                // [Nút "Ôn tiếp"] -> vm.restart; hết phiên mà còn thẻ đến hạn
                if (ui.remaining > 0) PrimaryButton("Ôn tiếp", vm::restart)
                // [Nút "Ôn lại lượt nữa"] -> vm.restart; chỉ ở nhánh từ tự chọn
                else if (queue.isNotEmpty() && mode == ReviewMode.PICKED) PrimaryButton("Ôn lại lượt nữa", vm::restart)
                // [Nút "Về Ôn tập"] -> onBack
                SecondaryButton("Về Ôn tập", onBack)
            }
        }
    }
}
