package com.example.studyheros.ui.profile

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.ui.common.AiConsentDialog
import com.example.studyheros.ui.common.AiConsentViewModel
import com.example.studyheros.R

/*
 * THẺ CON CỦA HỒ SƠ: nhóm "Gợi ý AI" (ProfileScreen gọi, chỉ khi có cấu hình Firebase)
 *
 * THAO TÁC                          | CHẠY GÌ               | KẾT QUẢ
 * Bật công tắc "Gợi ý bằng Gemini"  | asking = true         | Hiện hộp thoại "Gửi chữ cho Google?"
 * Tắt công tắc                      | vm.set(false)         | Lưu ngay là không đồng ý
 * "Đồng ý" trong hộp thoại          | AiConsentViewModel    | Lưu đồng ý rồi đóng hộp thoại
 * "Để sau", Back, chạm ra ngoài     | onDismiss             | Đóng hộp thoại, không đổi gì
 */
/** Dòng bật/tắt việc gửi chữ cho Google để lấy gợi ý; bật thì phải đồng ý trong hộp thoại đã. */
@Composable
fun AiRows() {
    val vm: AiConsentViewModel = viewModel()
    val consent by vm.consent.collectAsState()
    var asking by rememberSaveable { mutableStateOf(false) }

    SettingRow(R.drawable.sym_auto_awesome, Fun.Yellow, "Gợi ý bằng Gemini", "Gửi chữ bạn gõ, từ và nghĩa trong bài tới Google để gợi ý cụm và viết câu") {
        // [Công tắc "Gợi ý bằng Gemini"] -> bật thì hỏi trước, tắt thì vm.set(false)
        Switch(checked = consent, onCheckedChange = { if (it) asking = true else vm.set(false) })
    }
    // [Nút "Đồng ý" / "Để sau" của hộp thoại] -> onAgree / onDismiss; nút nằm trong AiConsentDialog
    if (asking) AiConsentDialog(onAgree = { asking = false }, onDismiss = { asking = false })
}
