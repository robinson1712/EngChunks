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

/** Dòng bật/tắt việc gửi chữ cho Google để lấy gợi ý; bật thì phải đồng ý trong hộp thoại đã. */
@Composable
fun AiRows() {
    val vm: AiConsentViewModel = viewModel()
    val consent by vm.consent.collectAsState()
    var asking by rememberSaveable { mutableStateOf(false) }

    SettingRow("✨", Fun.Yellow, "Gợi ý bằng Gemini", "Gửi chữ bạn gõ, từ và nghĩa trong bài tới Google để gợi ý cụm và viết câu") {
        Switch(checked = consent, onCheckedChange = { if (it) asking = true else vm.set(false) })
    }
    if (asking) AiConsentDialog(onAgree = { asking = false }, onDismiss = { asking = false })
}
