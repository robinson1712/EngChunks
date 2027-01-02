package com.example.studyheros.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.R
import com.example.studyheros.domain.ReviewGames
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.ui.components.ModeButton
import com.example.studyheros.ui.components.PrimaryButton

/*
 * KHỐI: Các cách ôn của một nhánh
 *
 * AI DÙNG
 *  - ReviewHomeScreen: trong thẻ của từng nhánh.
 *  - ReviewWordPickerScreen, ReviewDueListScreen: trong hộp thoại "Chọn cách ôn" (ReviewStyleDialog).
 *
 * THAO TÁC                          | CHẠY GÌ        | KẾT QUẢ
 * "Ôn tập toàn diện"                | onStyle(FULL)  | mở ReviewGameScreen
 * "Nối từ" / "Gõ chữ"               | onStyle(...)   | mở ReviewGameScreen
 * "Lật thẻ"                         | onStyle(FLIP)  | mở ReviewSessionScreen
 * "Đóng", Back, chạm ra ngoài       | onDismiss      | đóng hộp thoại
 */
/** Nút chính "Ôn tập toàn diện" kèm dòng nói gồm những trò nào, và ba ô "Nối từ", "Gõ chữ", "Lật thẻ" (AC-1 việc 108). */
@Composable
fun ReviewStyleButtons(onStyle: (ReviewStyle) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrimaryButton("Ôn tập toàn diện", { onStyle(ReviewStyle.FULL) })
        Text(
            "Nối từ, điền cụm, gõ chữ, ghép câu, luyện nói · ${ReviewGames.FULL_SIZE} từ mỗi lượt",
            Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // chữ to, màn hẹp: nhãn xuống dòng ở ô nào thì cả ba ô cao bằng nhau
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeButton("Nối từ", R.drawable.sym_link, { onStyle(ReviewStyle.MATCH) }, Modifier.weight(1f).fillMaxHeight())
            ModeButton("Gõ chữ", R.drawable.sym_keyboard, { onStyle(ReviewStyle.TYPING) }, Modifier.weight(1f).fillMaxHeight())
            ModeButton("Lật thẻ", R.drawable.sym_style, { onStyle(ReviewStyle.FLIP) }, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

/** Hộp thoại "Chọn cách ôn" của màn Chọn từ (AC-3 việc 108) và màn Từ cần ôn (AC-5 việc 109). */
@Composable
fun ReviewStyleDialog(onStyle: (ReviewStyle) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chọn cách ôn") },
        // xoay ngang thì hộp thoại thấp, phải cuộn được
        text = { ReviewStyleButtons(onStyle, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onDismiss) { Text("Đóng") } },
    )
}
