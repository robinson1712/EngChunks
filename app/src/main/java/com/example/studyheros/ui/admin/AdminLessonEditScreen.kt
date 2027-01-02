package com.example.studyheros.ui.admin

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import com.example.studyheros.ui.common.UnsavedWork
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.ChunkErrors
import com.example.studyheros.domain.LessonForm
import com.example.studyheros.domain.LessonQuery
import com.example.studyheros.domain.LessonSuggest
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SectionTitle
import com.example.studyheros.ui.vocab.ExampleHelp
import com.example.studyheros.ui.vocab.Note
import com.example.studyheros.ui.vocab.PhraseHintMessage
import com.example.studyheros.ui.vocab.PhraseSuggestions
import com.example.studyheros.ui.vocab.Spinning
import kotlinx.coroutines.launch
import androidx.compose.material3.IconButton
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.AppSegmented
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.IconTextButton
import com.example.studyheros.ui.components.appFieldColors
import com.example.studyheros.ui.components.topicIcon
import com.example.studyheros.ui.vocab.AiNote

/*
 * MÀN: Thêm bài học / Sửa bài học (chỉ admin soạn một bài học chung và các cụm của bài)
 *
 * AI MỞ MÀN NÀY
 *  - "Thêm bài học" hoặc "Sửa" ở Quản lý bài học: AppRoot (Screen.AdminEdit). Lưu giao cho AdminLessonEditViewModel
 *    -> AdminRepository -> bảng topics, questions, chunks rồi gửi Firestore.
 * Gợi ý bằng Gemini (cả bài, từng cụm, câu ví dụ) chỉ đổi bản nháp; đi qua PhraseRepository.
 * Bản nháp do AdminLessonEditViewModel giữ; chỉ "Lưu bài học" / "Lưu thay đổi", "Tạo" (chủ đề) và "Xoá" mới ghi.
 *
 * THAO TÁC TRÊN MÀN                 | CHẠY GÌ           | KẾT QUẢ
 * Mũi tên quay lại, Back            | leave             | có thay đổi thì hỏi "Bỏ thay đổi?", không thì về danh sách
 * "Bỏ thay đổi" / "Ở lại"           | onDone / đóng     | rời màn không lưu, hoặc sửa tiếp
 * "Chủ đề *"                        | vm.update         | chọn chủ đề
 * "Chủ đề mới…"                     | mở hộp thoại      | nhập "Tên chủ đề *", "Biểu tượng (emoji)"
 * "Tạo" / "Hủy"                     | vm.addTopic       | lưu chủ đề rồi chọn nó, hoặc thôi
 * Ô tên bài, "Nháp", "Đã xuất bản", "Ẩn" | vm.update    | đổi bản nháp
 * "Gợi ý tên bài và cụm từ" / "Gợi ý cụm từ cho bài này", "Thử lại" | vm.suggestLesson | Gemini điền tên bài (nếu trống) và các cụm
 * "Thêm cụm"                        | vm.addChunk       | thêm cụm trống
 * "Chuyển lên", "Chuyển xuống"      | vm.moveChunk      | đóng bàn phím, đổi thứ tự cụm
 * "Xoá" (một cụm)                   | vm.removeChunk    | bỏ cụm khỏi bản nháp
 * Ô "Cụm từ"                        | vm.setChunkText   | đổi bản nháp, có thể gợi ý cụm
 * "Gợi ý cụm" / "Thử lại"           | vm.askHint        | hỏi Gemini
 * Bấm một cụm gợi ý                 | vm.pick           | điền cụm, nghĩa, câu, nghĩa câu; xoá biến thể
 * Các ô còn lại của cụm             | vm.updateChunk    | đổi bản nháp
 * "Gợi ý câu" / "Thử lại"           | vm.suggestExample | Gemini viết câu cho cụm này
 * "Đồng ý" / "Để sau" (hộp thoại)   | hỏi tiếp / vm.declineHint, declineExample, declineLesson | chạy tiếp việc vừa bấm, hoặc không gửi
 * "Lưu bài học" / "Lưu thay đổi"    | vm.save, onDone   | còn lỗi thì tô đỏ từng ô, đủ thì lưu và về danh sách
 * "Xoá bài học này"                 | mở hộp thoại      | chỉ hiện khi sửa bài đã có
 * "Xoá" / "Hủy"                     | vm.delete, onDone | xoá bài rồi về danh sách, hoặc thôi
 * Bấm thông báo mở Ôn tập           | UnsavedWork       | có thay đổi thì AppRoot hỏi "Sang Ôn tập?"
 */
/**
 * Thêm/sửa bài học (chỉ admin): chủ đề, tên bài, trạng thái Nháp/Xuất bản/Ẩn
 * và 5–10 cụm (cụm, nghĩa, câu ví dụ, nghĩa câu ví dụ, biến thể). Báo lỗi ngay tại từng ô.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminLessonEditScreen(questionId: String?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val vm: AdminLessonEditViewModel = viewModel()
    LaunchedEffect(questionId) { vm.start(questionId) }
    val d = vm.draft.collectAsState().value ?: return
    val submitted by vm.submitted.collectAsState()
    val snapshot by vm.content.collectAsState()
    val hint by vm.hint.collectAsState()
    val asking by vm.asking.collectAsState()
    val lessonHint by vm.lessonHint.collectAsState()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val errors = vm.errors()
    fun shown(e: String?) = e?.takeIf { submitted }
    var confirmLeave by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var newTopic by rememberSaveable { mutableStateOf(false) }
    var topicOpen by remember { mutableStateOf(false) }

    // ô đang gõ nằm ngoài vùng nhìn thấy thì bàn phím đẩy lệch cả màn: thôi gõ trước khi đổi chỗ cụm hoặc nhờ gợi ý cả bài
    fun move(i: Int, by: Int) { focus.clearFocus(); vm.moveChunk(i, by) }
    fun suggestLesson() { focus.clearFocus(); vm.suggestLesson() }
    fun leave() { if (vm.changed) confirmLeave = true else onDone() }
    // [Phím Back của máy] -> leave
    BackHandler { leave() }
    UnsavedWork(vm.changed)

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        // [Mũi tên quay lại] -> leave
        GradientHeader(if (d.isNew) "Thêm bài học" else "Sửa bài học", "Trạng thái: ${d.status.label}", onBack = ::leave)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (submitted && !errors.ok) Text(
                "Còn ${errors.count} lỗi, xem các ô tô đỏ bên dưới.",
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
            )
            SectionTitle("Bài học")
            AppCard { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // [Ô "Chủ đề *"] -> mở danh sách; chọn một chủ đề -> vm.update
                ExposedDropdownMenuBox(topicOpen, { topicOpen = it }) {
                    val t = snapshot.topic(d.topicId)
                    OutlinedTextField(
                        t?.let { if (topicIcon(it.emoji) == null) it.emoji + " " + it.name else it.name } ?: "Chọn chủ đề", {}, readOnly = true, label = { Text("Chủ đề *") },
                        leadingIcon = t?.let { topicIcon(it.emoji) }?.let { icon -> { AppIcon(icon, size = 20.dp) } },
                        shape = FieldShape, colors = appFieldColors(),
                        isError = shown(errors.topic) != null, supportingText = shown(errors.topic)?.let { { Text(it) } },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(topicOpen) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(topicOpen, { topicOpen = false }) {
                        snapshot.allTopics.forEach { t2 ->
                            val icon = topicIcon(t2.emoji)
                            val name = if (icon == null) t2.emoji + " " + t2.name else t2.name
                            DropdownMenuItem(
                                { Text(name + if (t2.status != LessonStatus.PUBLISHED) " (${t2.status.label})" else "") }, { vm.update { it.copy(topicId = t2.id) }; topicOpen = false },
                                leadingIcon = icon?.let { res -> { AppIcon(res, size = 20.dp) } },
                            )
                        }
                        // [Mục "Chủ đề mới…"] -> mở NewTopicDialog
                        DropdownMenuItem(
                            { Text("Chủ đề mới…", color = MaterialTheme.colorScheme.primary) }, { topicOpen = false; newTopic = true },
                            leadingIcon = { AppIcon(R.drawable.sym_add, size = 20.dp, tint = MaterialTheme.colorScheme.primary) },
                        )
                    }
                }
                // [Ô "Tên bài (câu khẳng định tiếng Anh) *"] -> vm.update
                Field(d.text, { v -> vm.update { it.copy(text = v) } }, "Tên bài (câu khẳng định tiếng Anh) *", shown(errors.text), counter = "${d.text.trim().length}/${LessonForm.MAX_TEXT}")
                // [Nút gợi ý cả bài] -> suggestLesson; "Để sau" -> vm.declineLesson
                if (vm.canAsk) LessonHelp(LessonSuggest.query(d, snapshot), lessonHint, ::suggestLesson, vm::declineLesson)
                Text("Trạng thái", style = MaterialTheme.typography.labelLarge)
                // [Nút "Nháp", "Đã xuất bản", "Ẩn"] -> vm.update
                AppSegmented(LessonStatus.entries.map { it.label }, d.status.ordinal, { i -> vm.update { it.copy(status = LessonStatus.entries[i]) } })
                Text(
                    when (d.status) {
                        LessonStatus.DRAFT -> "Nháp: chỉ admin thấy, người học chưa thấy."
                        LessonStatus.PUBLISHED -> "Đã xuất bản: người học thấy ngay sau khi lưu."
                        LessonStatus.HIDDEN -> "Ẩn: gỡ khỏi người học nhưng giữ lại để sửa sau."
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } }

            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Cụm từ (${d.chunks.size}/${LessonForm.MAX_CHUNKS})", Modifier.weight(1f))
                // [Nút "Thêm cụm"] -> vm.addChunk; mờ đi khi đủ số cụm tối đa
                IconTextButton("Thêm cụm", R.drawable.sym_add, vm::addChunk, enabled = d.chunks.size < LessonForm.MAX_CHUNKS)
            }
            shown(errors.chunkCount)?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            d.chunks.forEachIndexed { i, c ->
                // key theo id để trạng thái của ô không lẫn sang cụm khác khi đổi thứ tự
                key(c.id) {
                    val e = if (submitted) errors.chunks[i] ?: ChunkErrors() else ChunkErrors()
                    AppCard {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Cụm ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                // [Nút "Chuyển lên", "Chuyển xuống"] -> move
                                IconButton({ move(i, -1) }, enabled = i > 0) { AppIcon(R.drawable.sym_arrow_upward, size = 20.dp, description = "Chuyển lên") }
                                IconButton({ move(i, +1) }, enabled = i < d.chunks.lastIndex) { AppIcon(R.drawable.sym_arrow_downward, size = 20.dp, description = "Chuyển xuống") }
                                // [Nút "Xoá"] -> vm.removeChunk; chỉ bỏ khỏi bản nháp
                                TextButton({ vm.removeChunk(i) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
                            }
                            val rowId = vm.rowId(c.id)
                            val rowHint = hint?.takeIf { it.rowId == rowId }?.hint
                            val meaning = remember { FocusRequester() }
                            val word = remember { BringIntoViewRequester() }
                            var typing by remember { mutableStateOf(false) }
                            // gợi ý hiện bên dưới ô đang gõ nên có thể bị bàn phím che: cuộn cho thấy cả hai
                            LaunchedEffect(rowHint) { if (rowHint != null && typing) word.bringIntoView() }
                            Column(Modifier.bringIntoViewRequester(word), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                // [Ô "Cụm từ"] -> vm.setChunkText
                                Field(c.text, { v -> vm.setChunkText(i, v) }, "Cụm từ *", e.text, modifier = Modifier.onFocusChanged { typing = it.isFocused })
                                // [Nút gợi ý dưới ô] onPick -> vm.pick rồi nhảy sang ô nghĩa; onRetry -> vm.askHint; onDecline -> vm.declineHint
                                if (rowHint != null) PhraseSuggestions(rowHint, onPick = { vm.pick(c.id, it); meaning.requestFocus() }, onRetry = vm::askHint, onDecline = vm::declineHint)
                            }
                            // [Các ô còn lại của cụm] -> vm.updateChunk
                            Field(c.meaning, { v -> vm.updateChunk(i) { it.copy(meaning = v) } }, "Nghĩa *", e.meaning, modifier = Modifier.focusRequester(meaning))
                            Field(c.example, { v -> vm.updateChunk(i) { it.copy(example = v) } }, "Câu ví dụ (chứa cụm) *", e.example, single = false)
                            // [Nút "Gợi ý câu", "Thử lại"] -> vm.suggestExample; "Để sau" -> vm.declineExample
                            val offer = vm.canAsk && c.text.isNotBlank() && LessonForm.chunk(c).example != null
                            ExampleHelp(offer, asking[rowId], onAsk = { vm.suggestExample(c) }, onDecline = { vm.declineExample(c.id) })
                            Field(c.exampleVi, { v -> vm.updateChunk(i) { it.copy(exampleVi = v) } }, "Nghĩa câu ví dụ", e.exampleVi, single = false)
                            Field(c.variants, { v -> vm.updateChunk(i) { it.copy(variants = v) } }, "Biến thể (cách nhau bởi dấu phẩy)", null, hint = "Vd: stayed up late, staying up late")
                        }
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

/**
 * Dưới ô tên bài: nút nhờ Gemini soạn cả bài, vòng quay khi đang hỏi, và câu báo của lượt vừa hỏi.
 * [query] null (chưa chọn chủ đề, tên quá dài hoặc hết chỗ) thì không có nút.
 */
@Composable
private fun LessonHelp(query: LessonQuery?, hint: LessonHint?, onAsk: () -> Unit, onDecline: () -> Unit) {
    if (hint == LessonHint.Loading) return Spinning("Đang soạn gợi ý…")
    if (hint is LessonHint.Filled) {
        if (hint.count > 0) AiNote("Đã điền ${hint.count} cụm, bạn xem lại trước khi lưu.")
        else Note("Gemini chưa tìm được cụm mới, thử đổi tên bài rồi gợi ý lại.")
    }
    if (query == null) return
    // [Nút "Thử lại", "Đồng ý", "Để sau"] nằm trong PhraseHintMessage -> onAsk hoặc onDecline
    if (hint is LessonHint.Stopped) PhraseHintMessage(hint.reason, onAsk, onDecline)
    // [Nút gợi ý cả bài] -> onAsk
    else IconTextButton(if (query.title.isEmpty()) "Gợi ý tên bài và cụm từ" else "Gợi ý cụm từ cho bài này", R.drawable.sym_auto_awesome, onAsk)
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
private fun Field(value: String, onChange: (String) -> Unit, label: String, error: String?, single: Boolean = true, hint: String? = null, counter: String? = null, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, isError = error != null, singleLine = single, minLines = if (single) 1 else 2,
        supportingText = (error ?: hint ?: counter)?.let { { Text(it) } }, modifier = modifier.fillMaxWidth(),
        shape = FieldShape, colors = appFieldColors(),
    )
}
