package com.example.studyheros.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf

/**
 * Giờ và pin nên màu trắng hay theo sáng/tối của app. Mỗi khối màu đậm nằm dưới thanh trạng thái tự ghi danh bằng
 * [OnColorStatusBar] khi hiện và rút tên khi rời màn; MainActivity là nơi duy nhất đổi màu thật.
 * Đếm số khối thay vì bật/tắt: lúc chuyển màn, khối mới có thể hiện trước khi khối cũ rút tên.
 */
object StatusBarTone {
    internal var blocks by mutableIntStateOf(0)

    /** Dải mất mạng đang hiện: thanh trạng thái nằm trên dải nền nhạt chứ không trên khối màu đậm. */
    internal var offline by mutableStateOf(false)

    /** Đang có khối màu đậm dưới thanh trạng thái. */
    val onColor: Boolean get() = blocks > 0 && !offline
}

/** Đặt trong khối màu đậm nằm dưới thanh trạng thái: giờ và pin chuyển trắng chừng nào khối còn trên màn. */
@Composable
fun OnColorStatusBar() {
    DisposableEffect(Unit) {
        StatusBarTone.blocks++
        onDispose { StatusBarTone.blocks-- }
    }
}
