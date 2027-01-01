package com.example.studyheros.ui.admin

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.ChunkErrors
import com.example.studyheros.domain.LessonForm
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SectionTitle
import kotlinx.coroutines.launch

/*
 * MÀN: Thêm bài học / Sửa bài học (chỉ admin soạn một bài học chung và các cụm của bài)
 *
 * AI MỞ MÀN NÀY
 *  - "＋  Thêm bài học" hoặc "Sửa" ở Quản lý bài học: AppRoot (Screen.AdminEdit). Lưu giao cho LessonEditViewModel
 *    -> AdminRepository -> bảng topics, questions, chunks rồi gửi Firestore.
 * Bản nháp do LessonEditViewModel giữ; chỉ "Lưu bài học" / "Lưu thay đổi", "Tạo" (chủ đề) và "Xoá" mới ghi.
 *
 * THAO TÁC TRÊN MÀN                 | CHẠY GÌ           | KẾT QUẢ
 * Mũi tên quay lại, Back            | leave             | có thay đổi thì hỏi "Bỏ thay đổi?", không thì về danh sách
 * "Bỏ thay đổi" / "Ở lại"           | onDone / đóng     | rời màn không lưu, hoặc sửa tiếp
 * "Chủ đề *"                        | vm.update         | chọn chủ đề
 * "＋ Chủ đề mới…"                  | mở hộp thoại      | nhập "Tên chủ đề *", "Biểu tượng (emoji)"
 * "Tạo" / "Hủy"                     | vm.addTopic       | lưu chủ đề rồi chọn nó, hoặc thôi
 * Ô tên bài, "Nháp", "Đã xuất bản", "Ẩn" | vm.update    | đổi bản nháp
 * "＋ Thêm cụm"                     | vm.addChunk       | thêm cụm trống
 * "↑", "↓"                          | vm.moveChunk      | đổi thứ tự cụm
 * "Xoá" (một cụm)                   | vm.removeChunk    | bỏ cụm khỏi bản nháp
 * Các ô của cụm                     | vm.updateChunk    | đổi bản nháp
 * "Lưu bài học" / "Lưu thay đổi"    | vm.save, onDone   | còn lỗi thì tô đỏ từng ô, đủ thì lưu và về danh sách
 * "Xoá bài học này"                 | mở hộp thoại      | chỉ hiện khi sửa bài đã có
 * "Xoá" / "Hủy"                     | vm.delete, onDone | xoá bài rồi về danh sách, hoặc thôi
 */
/**
 * Thêm/sửa bài học (chỉ admin): chủ đề, tên bài, trạng thái Nháp/Xuất bản/Ẩn
 * và 5–10 cụm (cụm, nghĩa, câu ví dụ, nghĩa câu ví dụ, biến thể). Báo lỗi ngay tại từng ô.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonEditScreen(questionId: String?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val vm: LessonEditViewModel = viewModel()
    LaunchedEffect(questionId) { vm.start(questionId) }
    val d = vm.draft.collectAsState().value ?: return
    val submitted by vm.submitted.collectAsState()
    val snapshot by vm.content.collectAsState()
    val scope = rememberCoroutineScope()
    val errors = vm.errors()
    fun shown(e: String?) = e?.takeIf { submitted }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var newTopic by rememberSaveable { mutableStateOf(false) }
    var topicOpen by remember { mutableStateOf(false) }

    fun leave() { if (vm.changed) confirmLeave = true else onDone() }
    // [Phím Back của máy] -> leave
    BackHandler { leave() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        // [Mũi tên quay lại] -> leave
        GradientHeader(if (d.isNew) "Thêm bài học" else "Sửa bài học", "Trạng thái: ${d.status.label}", onBack = ::leave)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (submitted && !errors.ok) Text(
                "Còn ${errors.count} lỗi, xem các ô tô đỏ bên dưới.",
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            )
            SectionTitle("Bài học")
            // [Ô "Chủ đề *"] -> mở danh sách; chọn một chủ đề -> vm.update
            ExposedDropdownMenuBox(topicOpen, { topicOpen = it }) {
                val t = snapshot.topic(d.topicId)
                OutlinedTextField(
                    t?.let { it.emoji + " " + it.name } ?: "Chọn chủ đề", {}, readOnly = true, label = { Text("Chủ đề *") },
                    isError = shown(errors.topic) != null, supportingText = shown(errors.topic)?.let { { Text(it) } },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(topicOpen) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(topicOpen, { topicOpen = false }) {
                    snapshot.allTopics.forEach { t2 ->
                        DropdownMenuItem({ Text(t2.emoji + " " + t2.name + if (t2.status != LessonStatus.PUBLISHED) " (${t2.status.label})" else "") }, { vm.update { it.copy(topicId = t2.id) }; topicOpen = false })
                    }
                    // [Mục "＋ Chủ đề mới…"] -> mở NewTopicDialog
                    DropdownMenuItem({ Text("＋ Chủ đề mới…", color = MaterialTheme.colorScheme.primary) }, { topicOpen = false; newTopic = true })
                }
            }
            // [Ô "Tên bài (câu khẳng định tiếng Anh) *"] -> vm.update
            Field(d.text, { v -> vm.update { it.copy(text = v) } }, "Tên bài (câu khẳng định tiếng Anh) *", shown(errors.text), counter = "${d.text.trim().length}/${LessonForm.MAX_TEXT}")
            Text("Trạng thái", style = MaterialTheme.typography.labelLarge)
            // [Nút "Nháp", "Đã xuất bản", "Ẩn"] -> vm.update
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                LessonStatus.entries.forEachIndexed { i, s ->
                    SegmentedButton(d.status == s, { vm.update { it.copy(status = s) } }, SegmentedButtonDefaults.itemShape(i, LessonStatus.entries.size)) { Text(s.label) }
                }
            }
            Text(
                when (d.status) {
                    LessonStatus.DRAFT -> "Nháp: chỉ admin thấy, người học chưa thấy."
                    LessonStatus.PUBLISHED -> "Đã xuất bản: người học thấy ngay sau khi lưu."
                    LessonStatus.HIDDEN -> "Ẩn: gỡ khỏi người học nhưng giữ lại để sửa sau."
                },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Cụm từ (${d.chunks.size}/${LessonForm.MAX_CHUNKS})", Modifier.weight(1f))
                // [Nút "＋ Thêm cụm"] -> vm.addChunk; mờ đi khi đủ số cụm tối đa
                TextButton(vm::addChunk, enabled = d.chunks.size < LessonForm.MAX_CHUNKS) { Text("＋ Thêm cụm") }
            }
            shown(errors.chunkCount)?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            d.chunks.forEachIndexed { i, c ->
                val e = if (submitted) errors.chunks[i] ?: ChunkErrors() else ChunkErrors()
                AppCard {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Cụm ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            // [Nút "↑", "↓"] -> vm.moveChunk
                            TextButton({ vm.moveChunk(i, -1) }, enabled = i > 0) { Text("↑") }
                            TextButton({ vm.moveChunk(i, +1) }, enabled = i < d.chunks.lastIndex) { Text("↓") }
                            // [Nút "Xoá"] -> vm.removeChunk; chỉ bỏ khỏi bản nháp
                            TextButton({ vm.removeChunk(i) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
                        }
                        // [Các ô của cụm] -> vm.updateChunk
                        Field(c.text, { v -> vm.updateChunk(i) { it.copy(text = v) } }, "Cụm từ *", e.text)
                        Field(c.meaning, { v -> vm.updateChunk(i) { it.copy(meaning = v) } }, "Nghĩa *", e.meaning)
                        Field(c.example, { v -> vm.updateChunk(i) { it.copy(example = v) } }, "Câu ví dụ (chứa cụm) *", e.example, single = false)
                        Field(c.exampleVi, { v -> vm.updateChunk(i) { it.copy(exampleVi = v) } }, "Nghĩa câu ví dụ", e.exampleVi, single = false)
                        Field(c.variants, { v -> vm.updateChunk(i) { it.copy(variants = v) } }, "Biến thể (cách nhau bởi dấu phẩy)", null, hint = "Vd: stayed up late, staying up late")
                    }
                }
            }
            // [Nút "Xoá bài học này"] -> mở hộp thoại xác nhận; chỉ hiện khi sửa bài đã có
            if (!d.isNew) TextButton({ confirmDelete = true }) { Text("Xoá bài học này", color = MaterialTheme.colorScheme.error) }
        }
        BottomActions {
            // [Nút "Lưu bài học" / "Lưu thay đổi"] -> vm.save; lưu được thì onDone
            PrimaryButton(if (d.isNew) "Lưu bài học" else "Lưu thay đổi", { scope.launch { if (vm.save()) onDone() } })
        }
    }

    if (confirmLeave) AlertDialog(
        onDismissRequest = { confirmLeave = false },
        title = { Text("Bỏ thay đổi?") },
        text = { Text("Các thay đổi chưa lưu sẽ mất.") },
        // [Nút "Bỏ thay đổi"] -> onDone, không lưu; "Ở lại" hoặc chạm ra ngoài -> đóng hộp thoại
        confirmButton = { TextButton({ confirmLeave = false; onDone() }) { Text("Bỏ thay đổi", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmLeave = false }) { Text("Ở lại") } },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Xoá bài học?") },
        text = { Text("Bài học sẽ bị xoá trên máy và trên máy chủ. Nếu chỉ muốn tạm gỡ khỏi người học, hãy chọn trạng thái Ẩn.") },
        // [Nút "Xoá"] -> vm.delete rồi onDone; "Hủy" hoặc chạm ra ngoài -> đóng hộp thoại
        confirmButton = { TextButton({ confirmDelete = false; scope.launch { vm.delete(); onDone() } }) { Text("Xoá", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Hủy") } },
    )
    // [Nút "Tạo"] -> vm.addTopic; "Hủy" -> đóng hộp thoại
    if (newTopic) NewTopicDialog(onDismiss = { newTopic = false }, onCreate = { name, emoji -> scope.launch { vm.addTopic(name, emoji); newTopic = false } })
}

@Composable
private fun NewTopicDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var emoji by rememberSaveable { mutableStateOf("📘") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val nameError = when {
        name.isBlank() -> "Nhập tên chủ đề"
        name.trim().length > 60 -> "Tối đa 60 ký tự"
        else -> null
    }
    val emojiError = if (emoji.trim().length > 16) "Tối đa 16 ký tự" else null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chủ đề mới") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field(name, { name = it }, "Tên chủ đề *", nameError?.takeIf { tried })
                Field(emoji, { emoji = it }, "Biểu tượng (emoji)", emojiError)
            }
        },
        // [Nút "Tạo"] -> onCreate, chỉ khi tên và biểu tượng hợp lệ
        confirmButton = { TextButton({ tried = true; if (nameError == null && emojiError == null) onCreate(name, emoji) }) { Text("Tạo") } },
        // [Nút "Hủy"] -> onDismiss
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } },
    )
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, error: String?, single: Boolean = true, hint: String? = null, counter: String? = null) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, isError = error != null, singleLine = single, minLines = if (single) 1 else 2,
        supportingText = (error ?: hint ?: counter)?.let { { Text(it) } }, modifier = Modifier.fillMaxWidth(),
    )
}
