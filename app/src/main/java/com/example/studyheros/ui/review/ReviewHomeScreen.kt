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
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewPlan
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
 *  - Quay lại từ phiên ôn hoặc màn Chọn từ: AppRoot (backTarget).
 * Số liệu lấy từ ReviewHomeViewModel. Màn này không ghi gì, chỉ báo ra AppRoot để chuyển màn.
 *
 * THAO TÁC TRÊN MÀN                     | CHẠY GÌ                       | KẾT QUẢ
 * "Ôn ngay {n} thẻ" / "Chưa đến lúc ôn"| onStart(ReviewMode.SMART)     | Mở ReviewSessionScreen "Ôn hôm nay"; không có thẻ đến hạn thì nút bị khoá
 * "Ôn {n} từ đã chọn"                   | onStart(ReviewMode.PICKED)    | Mở ReviewSessionScreen "Ôn từ bạn chọn"
 * "Chọn từ" / "Chọn thêm / bỏ bớt"      | onPick                        | Mở ReviewWordPickerScreen
 * Thẻ "Học trên màn hình khoá"          | onLockScreen                  | Mở màn Hồ sơ, nơi bật tính năng
 * Back của máy                          | AppRoot                       | Về Trang chủ (màn gốc của tab nên không có mũi tên)
 */
/** Ôn tập, hai nhánh: app gợi ý theo đường cong lãng quên và từ người học tự chọn. */
@Composable
fun ReviewHomeScreen(onStart: (ReviewMode) -> Unit, onPick: () -> Unit, onLockScreen: () -> Unit, modifier: Modifier = Modifier) {
    val vm: ReviewHomeViewModel = viewModel()
    val ui = vm.state.collectAsState().value

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ôn tập", if (ui == null) "Đang tải…" else if (ui.due > 0) "${ui.due} thẻ cần ôn hôm nay" else "Hôm nay không còn thẻ cần ôn")
        if (ui != null) Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Branch(R.drawable.sym_psychology, MaterialTheme.colorScheme.primary, "App gợi ý", "Từ hay sai xếp trước: mỗi lần sai hạ độ nhớ, ôn đúng thì tăng lại") {
                if (ui.top.isEmpty()) {
                    Text(
                        "Học vài từ ở mục Flash card, app sẽ tự nhắc ôn đúng lúc sắp quên.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(if (ui.due > 0) "Cần ôn trước" else "Từ dễ quên nhất", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ui.top.forEach { MemoryRow(it, vm.today) }
                }
                // [Nút "Ôn ngay {n} thẻ" / "Chưa đến lúc ôn"] -> onStart(SMART); chỉ bấm được khi có thẻ đến hạn
                PrimaryButton(if (ui.due > 0) "Ôn ngay ${minOf(ui.due, ReviewPlan.SESSION_SIZE)} thẻ" else "Chưa đến lúc ôn", { onStart(ReviewMode.SMART) }, enabled = ui.due > 0)
            }
            Branch(R.drawable.sym_touch_app, Amber500, "Từ bạn chọn", "Từ đã học muốn ôn kỹ hơn, hoặc từ mới app gợi ý") {
                Text(
                    if (ui.picked > 0) "Đã chọn ${ui.picked}/${ReviewPlan.MAX_PICKS} từ" else "Chưa chọn từ nào",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // [Nút "Ôn {n} từ đã chọn"] -> onStart(PICKED); chỉ hiện khi đã chọn từ
                if (ui.picked > 0) PrimaryButton("Ôn ${ui.picked} từ đã chọn", { onStart(ReviewMode.PICKED) })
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
