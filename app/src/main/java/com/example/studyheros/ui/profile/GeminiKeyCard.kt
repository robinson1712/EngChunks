package com.example.studyheros.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.GeminiKeys

private const val KEY_PAGE = "https://aistudio.google.com/api-keys"

/** Các dòng quản lý khoá Gemini: dán thêm khoá, thử từng khoá, xoá. */
@Composable
fun GeminiKeyRows() {
    val vm: GeminiKeyViewModel = viewModel()
    val keys by vm.keys.collectAsState()
    val status by vm.status.collectAsState()
    val draft by vm.draft.collectAsState()

    SettingRow(
        "🔑", Fun.Yellow, "Khoá Gemini",
        if (keys.isEmpty()) "Dán khoá để được gợi ý cụm từ khi thêm bài học hoặc thẻ Sổ tay và viết câu ví dụ (chữ bạn gõ, từ và nghĩa trong bài học hoặc thẻ Sổ tay được gửi tới Google)"
        else "${keys.size} khoá, chỉ lưu trên máy này; khoá trên cùng hỏng thì dùng khoá kế tiếp. Chữ bạn gõ khi thêm bài học hoặc thẻ Sổ tay, và từ cùng nghĩa trong bài học hoặc thẻ Sổ tay khi nhờ viết câu, được gửi tới Google",
    ) { TextButton({ vm.setDraft("") }, enabled = keys.size < GeminiKeys.MAX) { Text("Thêm") } }
    keys.forEach { key ->
        RowDivider()
        val s = status[key]
        Row(Modifier.fillMaxWidth().padding(start = 70.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(GeminiKeys.mask(key), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (s != null) Text(
                    s.label, style = MaterialTheme.typography.bodySmall,
                    color = when (s) {
                        KeyStatus.OK -> Fun.Green
                        KeyStatus.BAD, KeyStatus.NO_FREE_TIER -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            TextButton({ vm.check(key) }, enabled = s != KeyStatus.CHECKING) { Text("Thử") }
            TextButton({ vm.remove(key) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
        }
    }

    draft?.let { KeyDialog(it, vm::setDraft, vm::save) }
}

@Composable
private fun KeyDialog(text: String, onChange: (String?) -> Unit, onSave: () -> Unit) {
    val uri = LocalUriHandler.current
    val valid = GeminiKeys.parse(text) != null
    AlertDialog(
        onDismissRequest = { onChange(null) },
        title = { Text("Dán khoá Gemini") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    text, onChange, Modifier.fillMaxWidth(), label = { Text("Khoá API") }, minLines = 2, maxLines = 5,
                    isError = text.isNotBlank() && !valid,
                    supportingText = { Text(if (text.isNotBlank() && !valid) "Khoá chưa đúng dạng, chép lại cả khoá" else "Nhiều khoá thì mỗi dòng một khoá") },
                    // kiểu mật khẩu để bàn phím không ghi nhớ khoá
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
                )
                Text(
                    "Khoá chỉ lưu trên máy này. Từ bạn gõ khi thêm bài học hoặc thêm thẻ Sổ tay sẽ được gửi tới Google để lấy gợi ý; khi nhờ viết câu thì từ và nghĩa trong bài học hoặc thẻ Sổ tay cũng được gửi.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton({ uri.openUri(KEY_PAGE) }) { Text("Lấy khoá ở Google AI Studio") }
            }
        },
        confirmButton = { TextButton(onSave, enabled = valid) { Text("Lưu") } },
        dismissButton = { TextButton({ onChange(null) }) { Text("Huỷ") } },
    )
}
