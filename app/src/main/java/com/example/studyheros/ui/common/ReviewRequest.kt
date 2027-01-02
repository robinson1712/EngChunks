package com.example.studyheros.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

// đếm thay vì bật/tắt: lúc chuyển màn, màn mới có thể hiện trước khi màn cũ rút
private var unsavedScreens = 0

/**
 * Việc dở chưa lưu của màn đang mở. Màn nào hỏi lại khi bấm Back thì cũng đặt [UnsavedWork] với cùng điều kiện, để [ReviewRequest]
 * biết mà hỏi trước khi đưa sang Ôn tập.
 */
@Composable
fun UnsavedWork(on: Boolean) {
    DisposableEffect(on) {
        if (on) unsavedScreens++
        onDispose { if (on) unsavedScreens-- }
    }
}

/**
 * Xử lý một lần bấm thông báo mở Ôn tập. [asked] vừa thành true: không có việc dở thì gọi [onOpen], có thì hiện hộp thoại "Sang Ôn tập?"
 * và chỉ gọi [onOpen] khi người học đồng ý. Nhận yêu cầu xong là gọi [onHandled] ngay (nơi gọi đưa [asked] về false), nên lần bấm sau
 * được tính là yêu cầu mới.
 */
@Composable
fun ReviewRequest(asked: Boolean, onHandled: () -> Unit, onOpen: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    // đọc số việc dở trong effect: lúc đó màn vừa dựng lại đã kịp ghi danh bằng UnsavedWork
    LaunchedEffect(asked) {
        if (!asked) return@LaunchedEffect
        if (unsavedScreens > 0) confirm = true else onOpen()
        onHandled()
    }
    if (confirm) AlertDialog(
        // [Chạm ra ngoài hoặc Back] -> đóng hộp thoại, ở lại màn
        onDismissRequest = { confirm = false },
        title = { Text("Sang Ôn tập?") },
        text = { Text("Phần đang làm dở chưa lưu sẽ mất.") },
        // [Nút "Sang Ôn tập"] -> onOpen, không lưu
        confirmButton = { TextButton({ confirm = false; onOpen() }) { Text("Sang Ôn tập", color = MaterialTheme.colorScheme.error) } },
        // [Nút "Ở lại"] -> đóng hộp thoại
        dismissButton = { TextButton({ confirm = false }) { Text("Ở lại") } },
    )
}
