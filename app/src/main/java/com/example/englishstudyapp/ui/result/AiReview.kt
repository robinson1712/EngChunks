package com.example.englishstudyapp.ui.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.AiCoach
import com.example.englishstudyapp.data.SettingsStore
import com.example.englishstudyapp.domain.AiFeedback
import kotlinx.coroutines.launch

/** Nhận xét của AI cho câu vừa nói. Chỉ gửi chữ đi sau khi người học đồng ý; lỗi thì vẫn còn phần chấm trên máy. */
@Composable
fun AiReview(prompt: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    if (!AiCoach.available(context)) return
    val store = remember { SettingsStore(context) }
    val scope = rememberCoroutineScope()
    var feedback by remember(prompt) { mutableStateOf<AiFeedback?>(null) }
    var loading by remember(prompt) { mutableStateOf(false) }
    var failed by remember(prompt) { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }

    fun ask() {
        loading = true
        failed = false
        scope.launch {
            feedback = AiCoach.review(prompt)
            failed = feedback == null
            loading = false
        }
    }

    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nhận xét của AI", style = MaterialTheme.typography.titleLarge)
            val result = feedback
            when {
                loading -> CircularProgressIndicator()
                result != null -> {
                    Text("Nói tự nhiên hơn", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(result.natural)
                    result.fixes.forEach {
                        Column {
                            Text("${it.wrong} → ${it.right}", color = MaterialTheme.colorScheme.secondary)
                            Text(it.why, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text("Bước tiếp theo: ${result.next}")
                    Text("AI có thể sai, hãy coi đây là gợi ý.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> {
                    if (failed) Text("Chưa lấy được nhận xét (kiểm tra mạng). Phần chấm cụm trên máy vẫn dùng được.", color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { if (store.aiConsent) ask() else asking = true }) { Text(if (failed) "Thử lại" else "Xin nhận xét") }
                }
            }
        }
    }

    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text("Gửi câu trả lời cho AI?") },
        text = { Text("Chữ của câu trả lời (không gửi âm thanh) sẽ được gửi tới Google Gemini để nhận xét, và Google có thể dùng để cải thiện dịch vụ. Đừng nói thông tin riêng tư. Tắt lại được trong Hồ sơ.") },
        confirmButton = { TextButton(onClick = { store.aiConsent = true; asking = false; ask() }) { Text("Đồng ý") } },
        dismissButton = { TextButton(onClick = { asking = false }) { Text("Để sau") } },
    )
}
