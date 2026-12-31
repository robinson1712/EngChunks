package com.example.studyheros.ui.common

import android.app.Application
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.data.local.AiStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

/** Đồng ý gửi chữ cho Google để lấy gợi ý, dùng chung cho hộp thoại hỏi và công tắc trong Hồ sơ. */
class AiConsentViewModel(app: Application) : AndroidViewModel(app) {
    private val store = AiStore(app)
    private var saving: Job? = null

    val consent: StateFlow<Boolean> = store.consent.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Lưu lựa chọn; [then] chỉ chạy khi đã lưu xong, để lượt hỏi ngay sau đó không còn thấy là chưa đồng ý. */
    fun set(value: Boolean, then: () -> Unit = {}) {
        if (saving?.isActive == true) return // bấm đúp "Đồng ý" không được thành hai lượt hỏi
        saving = viewModelScope.launch {
            try { store.setConsent(value) } catch (e: IOException) { return@launch } // chưa lưu được thì hộp thoại còn nguyên
            then()
        }
    }
}

/** Hộp thoại xin đồng ý (AC-5 việc 93). Bấm "Đồng ý" thì lưu rồi gọi [onAgree]; "Để sau", Back hoặc bấm ra ngoài thì gọi [onDismiss]. */
@Composable
fun AiConsentDialog(onAgree: () -> Unit, onDismiss: () -> Unit) {
    val vm: AiConsentViewModel = viewModel()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gửi chữ cho Google?") },
        text = {
            Text(
                "Để gợi ý, chữ bạn gõ, từ và nghĩa trong bài học được gửi tới Google (Gemini). " +
                    "Google có thể dùng để cải thiện sản phẩm và có người đọc các nội dung này. Đừng nhập thông tin riêng tư.\n\n" +
                    "Sau khi đồng ý, app tự gửi từ ở ô Tiếng Anh mỗi khi bạn ngừng gõ. Tắt lại được trong Hồ sơ → Gợi ý AI.",
            )
        },
        confirmButton = { TextButton({ vm.set(true, onAgree) }) { Text("Đồng ý") } },
        dismissButton = { TextButton(onDismiss) { Text("Để sau") } },
    )
}
