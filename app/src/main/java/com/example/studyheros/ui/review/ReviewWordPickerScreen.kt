package com.example.studyheros.ui.review

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.studyheros.domain.ReviewStyle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.appFieldColors
import com.example.studyheros.ui.theme.Amber500

/*
 * MÀN: Chọn từ muốn ôn (đánh dấu các từ cho nhánh "Từ bạn chọn", tối đa ReviewPlan.MAX_PICKS từ)
 *
 * AI MỞ MÀN NÀY
 *  - Màn Ôn tập, nút "Chọn từ" hoặc "Chọn thêm / bỏ bớt": AppRoot.
 * Danh sách lấy từ ReviewWordPickerViewModel. Chọn tới đâu lưu ngay vào bảng vocab_picks, không có nút Lưu.
 *
 * THAO TÁC TRÊN MÀN                          | CHẠY GÌ            | KẾT QUẢ
 * Ô "Tìm từ hoặc nghĩa"                      | vm.setQuery        | Danh sách thành kết quả tìm
 * "Đã học (n)" / "Từ mới gợi ý" / "Đã chọn (n)" | vm.setTab       | Đổi danh sách, xoá ô tìm
 * "Đổi gợi ý"                                | vm.moreSuggestions | Đổi 30 từ mới gợi ý
 * Chạm thẻ từ hoặc ô tick                    | vm.toggle          | Chọn hoặc bỏ chọn, lưu ngay; đủ số tối đa thì báo Toast
 * "Ôn {n} từ đã chọn"                        | choosing = true    | Hộp thoại "Chọn cách ôn"
 * Chọn một cách trong hộp thoại              | onStart(cách ôn)   | Mở lượt ôn của nhánh Từ bạn chọn
 * Nút quay lại                               | onBack             | Về màn Ôn tập
 */
/** Chọn từ vựng muốn ôn: từ đã học, từ mới app gợi ý, hoặc tìm trong bộ từ. Chọn tới đâu lưu tới đó. */
@Composable
fun ReviewWordPickerScreen(onStart: (ReviewStyle) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm: ReviewWordPickerViewModel = viewModel()
    val context = LocalContext.current
    val filter by vm.filter.collectAsState()
    val ui by vm.state.collectAsState()
    val picked = ui?.picked.orEmpty()
    val searching = filter.query.isNotBlank()
    var choosing by rememberSaveable { mutableStateOf(false) }
    if (choosing) ReviewStyleDialog(onStyle = { choosing = false; onStart(it) }, onDismiss = { choosing = false })

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        // [Nút quay lại] -> onBack
        GradientHeader("Chọn từ muốn ôn", "Đã chọn ${picked.size}/${ReviewPlan.MAX_PICKS} từ", onBack = onBack)
        OutlinedTextField(
            // [Ô "Tìm từ hoặc nghĩa"] -> vm.setQuery
            filter.query, vm::setQuery, Modifier.fillMaxWidth().padding(horizontal = ScreenPadding), singleLine = true,
            shape = FieldShape, colors = appFieldColors(),
            placeholder = { Text("Tìm từ hoặc nghĩa") }, leadingIcon = { AppIcon(R.drawable.sym_search, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            // [Ba ô "Đã học (n)", "Từ mới gợi ý", "Đã chọn (n)"] -> vm.setTab
            @Composable fun tab(t: PickTab, label: String) = FilterChip(!searching && filter.tab == t, { vm.setTab(t) }, { Text(label) })
            tab(PickTab.LEARNED, "Đã học (${ui?.learnedCount ?: 0})")
            tab(PickTab.NEW, "Từ mới gợi ý")
            tab(PickTab.PICKED, "Đã chọn (${picked.size})")
            // [Nút "Đổi gợi ý"] -> vm.moreSuggestions; chỉ hiện ở mục "Từ mới gợi ý" khi không tìm kiếm
            if (!searching && filter.tab == PickTab.NEW) TextButton(vm::moreSuggestions) { Text("Đổi gợi ý") }
        }
        val shown = ui?.shown
        if (shown != null && shown.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                searching -> EmptyState(R.drawable.sym_search, "Không tìm thấy từ nào", "Thử gõ từ tiếng Anh hoặc nghĩa tiếng Việt khác.")
                filter.tab == PickTab.LEARNED -> EmptyState(R.drawable.sym_menu_book, "Bạn chưa học từ nào", "Xem “Từ mới gợi ý” hoặc tìm từ bạn muốn học.")
                filter.tab == PickTab.PICKED -> EmptyState(R.drawable.sym_touch_app, "Chưa chọn từ nào", "Chạm vào từ ở hai mục bên cạnh để chọn.")
                else -> EmptyState(R.drawable.sym_celebration, "Bạn đã học hết bộ từ", tint = Amber500)
            }
        } else LazyColumn(
            Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(shown.orEmpty(), key = { it.word.id }) { item ->
                val w = item.word
                val note = item.schedule?.let { (if (it.mastered) "Đã thuộc · " else "") + "còn nhớ khoảng ${ForgettingCurve.percent(it, vm.today)}%" } ?: "Từ mới"
                WordPickCard(item, w.id in picked, note) {
                    vm.toggle(w.id) { Toast.makeText(context, "Chỉ chọn được tối đa ${ReviewPlan.MAX_PICKS} từ", Toast.LENGTH_SHORT).show() }
                }
            }
        }
        // [Nút "Ôn {n} từ đã chọn"] -> mở hộp thoại "Chọn cách ôn"; bấm được khi đã chọn ít nhất một từ
        BottomActions { PrimaryButton("Ôn ${picked.size} từ đã chọn", { choosing = true }, enabled = picked.isNotEmpty()) }
    }
}
