package com.example.studyheros.ui.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500

/**
 * Nhận xét câu tự trả lời: luôn có phần chấm cụm trên máy; người học đồng ý thì xin thêm nhận xét của Gemini
 * (chỉ gửi chữ, không gửi âm thanh). Bỏ qua phần tự trả lời thì không hiện.
 */
@Composable
fun AiReviewCard(questionId: String, modifier: Modifier = Modifier) {
    val vm: AiReviewViewModel = viewModel()
    LaunchedEffect(questionId) { vm.start(questionId) }
    val ui by vm.state.collectAsState()
    var asking by rememberSaveable { mutableStateOf(false) }
    val review = ui.review ?: return
    if (ui.answer.isBlank()) return
    val f = review.feedback

    AppCard(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Nhận xét câu trả lời", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (f.fromAi) "✨ Gemini" else "📱 Chấm trên máy",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                )
            }
            Label("Bạn đã nói")
            Text("\"${ui.answer}\"", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (f.natural.isNotEmpty()) {
                Label("Nói tự nhiên hơn")
                Text(f.natural, style = MaterialTheme.typography.bodyMedium)
            }
            if (f.fixes.isNotEmpty()) {
                Label("Cần sửa")
                f.fixes.forEach {
                    Column {
                        Text("${it.wrong} → ${it.right}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (it.why.isNotEmpty()) Text(it.why, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (f.chunks.isNotEmpty()) {
                Label("Các cụm của bài")
                f.chunks.forEach {
                    Row {
                        Text(if (it.used) "✓" else "○", Modifier.padding(end = 8.dp), color = if (it.used) Teal500 else Rose500, fontWeight = FontWeight.Bold)
                        Column {
                            Text(it.chunk, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (it.note.isNotEmpty()) Text(it.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Label("Bước tiếp theo")
            Text(f.next, style = MaterialTheme.typography.bodyMedium)

            if (f.fromAi) Text("AI có thể sai, hãy coi đây là gợi ý.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            review.notice?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            when {
                ui.loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Đang xin nhận xét từ Gemini…", Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodySmall)
                }
                !f.fromAi && ui.aiAvailable -> OutlinedButton(
                    onClick = { if (ui.consent) vm.ask() else asking = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (review.notice != null) "Thử lại nhận xét AI" else "✨ Nhận xét bằng AI") }
            }
        }
    }

    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text("Gửi câu trả lời cho AI?") },
        text = {
            Text(
                "Chữ của câu trả lời và câu hỏi (không gửi âm thanh) sẽ được gửi tới Google Gemini qua Firebase để nhận xét. " +
                    "Đừng nói thông tin riêng tư. Có thể tắt lại trong Hồ sơ > Nhận xét bằng AI.",
            )
        },
        confirmButton = { TextButton(onClick = { asking = false; vm.giveConsent() }) { Text("Đồng ý") } },
        dismissButton = { TextButton(onClick = { asking = false }) { Text("Để sau") } },
    )
}

@Composable
private fun Label(text: String) =
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
