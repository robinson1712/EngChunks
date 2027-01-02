package com.example.studyheros.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.DuePick
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import java.time.LocalDate
import androidx.annotation.DrawableRes
import com.example.studyheros.R
import com.example.studyheros.ui.components.Chevron
import com.example.studyheros.ui.theme.readableOn

/*
 * MÀN: Ôn tập (chọn ôn theo app gợi ý hoặc theo từ mình chọn)
 *
 * AI MỞ MÀN NÀY
 *  - Thanh dưới, tab "Ôn tập": AppRoot.
 *  - Trang chủ, nút "Ôn ngay" hoặc ô "Ôn tập": HomeScreen qua AppRoot (onOpenReview).
 *  - Quay lại từ phiên ôn, màn Chọn từ hoặc màn Từ cần ôn: AppRoot (backTarget).
 * Số liệu lấy từ ReviewHomeViewModel. Màn này không ghi gì, chỉ báo ra AppRoot để chuyển màn.
 *
 * THAO TÁC TRÊN MÀN                     | CHẠY GÌ                       | KẾT QUẢ
 * "Ôn tập toàn diện", "Nối từ", "Gõ chữ"| onStart(nhánh, cách ôn)       | Mở ReviewGameScreen
 * "Lật thẻ"                             | onStart(nhánh, FLIP)          | Mở ReviewSessionScreen "Ôn hôm nay" hoặc "Ôn từ bạn chọn"
 * "Chưa đến lúc ôn"                     | không bấm được                | App gợi ý không có thẻ đến hạn
 * "Xem và chọn từ (…)"                  | onList                        | Mở ReviewDueListScreen; chỉ hiện khi có từ đến hạn
 * "Chưa chọn từ nào để ôn"              | không bấm được                | Mọi từ đến hạn đều bị bỏ tick
 * "Chọn từ" / "Chọn thêm / bỏ bớt"      | onPick                        | Mở ReviewWordPickerScreen
 * Thẻ "Học trên màn hình khoá"          | onLockScreen                  | Mở màn Hồ sơ, nơi bật tính năng
 * Back của máy                          | AppRoot                       | Về Trang chủ (màn gốc của tab nên không có mũi tên)
 */
/** Ôn tập, hai nhánh: app gợi ý theo đường cong lãng quên và từ người học tự chọn. [dueSkipped] = id các từ đến hạn bị bỏ tick. */
@Composable
fun ReviewHomeScreen(
    onStart: (ReviewMode, ReviewStyle) -> Unit, onPick: () -> Unit, onLockScreen: () -> Unit,
    dueSkipped: Set<Int>, onList: () -> Unit, modifier: Modifier = Modifier,
) {
    val vm: ReviewHomeViewModel = viewModel()
    val ui = vm.state.collectAsState().value

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ôn tập", if (ui == null) "Đang tải…" else if (ui.due.isNotEmpty()) "${ui.due.size} thẻ cần ôn hôm nay" else "Hôm nay không còn thẻ cần ôn")
        if (ui != null) Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SmartBranch(ui.due, ui.weakest, dueSkipped, vm.today, { onStart(ReviewMode.SMART, it) }, onList)
            Branch(R.drawable.sym_touch_app, Amber500, "Từ bạn chọn", "Từ đã học muốn ôn kỹ hơn, hoặc từ mới app gợi ý") {
                Text(
                    if (ui.picked > 0) "Đã chọn ${ui.picked}/${ReviewPlan.MAX_PICKS} từ" else "Chưa chọn từ nào",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // [Các cách ôn] -> onStart(PICKED, cách ôn); chỉ hiện khi đã chọn từ
                if (ui.picked > 0) ReviewStyleButtons({ onStart(ReviewMode.PICKED, it) })
                // [Nút "Chọn từ" / "Chọn thêm / bỏ bớt"] -> onPick
                SecondaryButton(if (ui.picked > 0) "Chọn thêm / bỏ bớt" else "Chọn từ", onPick)
            }
            // [Thẻ "Học trên màn hình khoá"] -> onLockScreen (sang Hồ sơ)
            AppCard(Modifier.clickable(onClick = onLockScreen)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(R.drawable.sym_lock, Teal500)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("Học trên màn hình khoá", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (ui.lockScreenOn) "Thông báo đang bật · đổi nguồn từ, thêm widget trong Hồ sơ" else "Bật thông báo hoặc thêm widget trong Hồ sơ",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Chevron()
                }
            }
        }
    }
}

/**
 * Thẻ "App gợi ý". [due] = mọi từ đến hạn theo thứ tự ôn, [weakest] = các từ dễ quên nhất (dùng khi [due] rỗng),
 * [skipped] = id các từ bị bỏ tick (xem DuePick).
 */
@Composable
internal fun SmartBranch(
    due: List<ReviewItem>, weakest: List<ReviewItem>, skipped: Set<Int>, today: LocalDate, onStart: (ReviewStyle) -> Unit, onList: () -> Unit,
) {
    val chosen = DuePick.picked(due, skipped)
    Branch(R.drawable.sym_psychology, MaterialTheme.colorScheme.primary, "App gợi ý", "Từ hay sai xếp trước: mỗi lần sai hạ độ nhớ, ôn đúng thì tăng lại") {
        if (due.isEmpty() && weakest.isEmpty()) {
            Text(
                "Học vài từ ở mục Flash card, app sẽ tự nhắc ôn đúng lúc sắp quên.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val shown = (if (due.isEmpty()) weakest else chosen).take(TOP_WORDS)
            // bỏ tick hết thì không còn dòng nào, tiêu đề đứng một mình sẽ lạc lõng
            if (shown.isNotEmpty()) {
                Text(if (due.isNotEmpty()) "Cần ôn trước" else "Từ dễ quên nhất", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                shown.forEach { MemoryRow(it, today) }
            }
        }
        // [Nút "Xem và chọn từ (…)"] -> onList
        if (due.isNotEmpty()) SecondaryButton("Xem và chọn từ (${if (chosen.size < due.size) "${chosen.size}/" else ""}${due.size})", onList)
        // [Các cách ôn] -> onStart(cách ôn); không có từ để ôn thì chỉ còn nút khoá
        when {
            due.isEmpty() -> PrimaryButton("Chưa đến lúc ôn", {}, enabled = false)
            chosen.isEmpty() -> PrimaryButton("Chưa chọn từ nào để ôn", {}, enabled = false)
            else -> ReviewStyleButtons(onStart)
        }
    }
}

@Composable
private fun Branch(@DrawableRes icon: Int, tint: Color, title: String, description: String, content: @Composable () -> Unit) {
    AppCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon, tint, 48.dp)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            content()
        }
    }
}

/** Một từ kèm lý do cần ôn và thanh khả năng còn nhớ; tới ngưỡng cần ôn thì tô đỏ. */
@Composable
internal fun MemoryRow(item: ReviewItem, today: LocalDate) {
    val s = item.schedule ?: return
    val r = ForgettingCurve.retention(s, today)
    val color = if (r <= ForgettingCurve.TARGET) Rose500 else Teal500
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(item.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ReviewPlan.reason(s, today), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        AppProgress(r.toFloat(), Modifier.weight(1f).padding(horizontal = 10.dp), color)
        Text("nhớ ${ForgettingCurve.percent(s, today)}%", Modifier.width(76.dp), style = MaterialTheme.typography.labelMedium, color = color.readableOn(MaterialTheme.colorScheme.surface))
    }
}
