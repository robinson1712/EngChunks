package com.example.studyheros.ui.notebook

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.CardStatus
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.theme.Teal500
import com.example.studyheros.ui.vocab.PhraseHint
import com.example.studyheros.ui.vocab.PhraseSuggestions
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Sổ tay: danh sách thẻ, tìm kiếm, lọc chủ đề/trạng thái, tự thêm/sửa/xóa thẻ, và vào Học thẻ.
 *
 * @param onStudy bấm "Học thẻ", nhận bộ lọc đang đặt.
 * @param initialFilter bộ lọc lúc mở màn, để lùi từ màn chọn thẻ về thì bộ lọc còn nguyên.
 */
@Composable
fun NotebookScreen(onBack: () -> Unit, onStudy: (NotebookFilter) -> Unit, modifier: Modifier = Modifier, initialFilter: NotebookFilter = NotebookFilter()) {
    val vm: NotebookViewModel = viewModel()
    // đặt trước khi đọc state để lần vẽ đầu đã đúng bộ lọc
    remember(vm) { vm.start(initialFilter) }
    val ui = vm.state.collectAsState().value ?: return
    val cards = ui.cards
    // id thẻ đang sửa ("" = thẻ mới) / đang hỏi xoá; giữ khi xoay màn hình để form không bị đóng
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val snapshot = vm.content.collectAsState().value
    val shown = ui.shown

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Sổ tay", "${cards.size} thẻ", onBack = onBack)
        NotebookFilters(ui, snapshot, vm)
        if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (cards.isEmpty()) EmptyState("📒", "Sổ tay còn trống", "Học một bài để tự lưu cụm từ, bấm “Lưu vào sổ tay” khi học từ vựng, hoặc bấm “Thêm thẻ” để tự tạo.")
                else if (ui.filter.dueOnly && ui.dueCount == 0) EmptyState("🎉", "Không có thẻ đến hạn", "Hôm nay bạn đã ôn hết. Thẻ sẽ hiện lại ở đây khi tới ngày ôn.")
                else EmptyState("🔍", "Không có thẻ nào khớp", "Thử đổi từ khoá hoặc bộ lọc.")
            }
        } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(shown, key = { it.id }) { c ->
                val st = Notebook.status(c)
                AppCard {
                    Row(Modifier.padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(c.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (c.example.isNotBlank()) Text("“${c.example}”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic)
                            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Pill(st.label, if (st == CardStatus.MASTERED) Teal500 else MaterialTheme.colorScheme.primary)
                                Text(
                                    topicLabel(c.topicId, snapshot) + " · " + reviewLabel(c, ui.today),
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton({ editingId = c.id }) { Text("Sửa") }
                        TextButton({ deletingId = c.id }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        BottomActions {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (cards.isNotEmpty()) PrimaryButton("🎯  Học thẻ", { vm.clearHint(); onStudy(ui.filter) }, Modifier.weight(1f))
                PrimaryButton("＋  Thêm thẻ", { vm.clearHint(); editingId = "" }, Modifier.weight(1f))
            }
        }
    }

    cards.firstOrNull { it.id == deletingId }?.let { card ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text("Xóa thẻ?") },
            text = { Text("“${card.text}” sẽ bị xóa khỏi sổ tay cùng lịch ôn của nó.") },
            confirmButton = {
                TextButton({ vm.delete(card.id); deletingId = null }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ deletingId = null }) { Text("Hủy") } },
        )
    }

    editingId?.let { id ->
        val card = if (id.isEmpty()) Flashcard("", "", "", "", SpacedRepetition.initial(ui.today)) else cards.firstOrNull { it.id == id }
        val hint by vm.hint.collectAsState()
        // mọi đường đóng form đều huỷ lượt gợi ý đang chờ
        fun close() { vm.clearHint(); editingId = null }
        if (card != null) CardForm(
            card, cards, snapshot, hint?.hint, onTextTyped = vm::suggestFor, onRetryHint = vm::retryHint, onPicked = vm::clearHint,
            onDismiss = ::close, onSave = { vm.save(it); close() },
        )
    }
}

/** Ô tìm và hàng chip lọc thẻ, dùng chung cho Sổ tay và màn chọn thẻ để học. */
@Composable
internal fun NotebookFilters(ui: NotebookUiState, snapshot: ContentSnapshot, vm: NotebookViewModel) {
    val topic = ui.filter.topicId
    val status = ui.filter.status
    Column(Modifier.padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            ui.filter.query, vm::setQuery, placeholder = { Text("Tìm cụm hoặc nghĩa") }, leadingIcon = { Text("🔍") }, singleLine = true,
            shape = TileShape, modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(status == null && !ui.filter.dueOnly, { vm.setStatus(null); vm.setDueOnly(false) }, { Text("Tất cả") })
            FilterChip(ui.filter.dueOnly, { vm.setDueOnly(!ui.filter.dueOnly) }, { Text("⏰ Đến hạn (${ui.dueCount})") })
            CardStatus.entries.forEach { s -> FilterChip(status == s, { vm.setStatus(if (status == s) null else s) }, { Text(s.label) }) }
            Box(Modifier.padding(horizontal = 4.dp).size(1.dp, 32.dp).background(MaterialTheme.colorScheme.outlineVariant).align(Alignment.CenterVertically))
            FilterChip(topic == null, { vm.setTopic(null) }, { Text("Mọi chủ đề") })
            FilterChip(topic == Notebook.VOCAB_TOPIC, { vm.setTopic(if (topic == Notebook.VOCAB_TOPIC) null else Notebook.VOCAB_TOPIC) }, { Text("📚 Từ vựng") })
            snapshot.topics.forEach { t -> FilterChip(topic == t.id, { vm.setTopic(if (topic == t.id) null else t.id) }, { Text(t.emoji + " " + t.name) }) }
        }
    }
}

/** Tên chủ đề của thẻ: chủ đề bài học, Từ vựng, hoặc thẻ tự thêm. */
internal fun topicLabel(topicId: String, snapshot: ContentSnapshot) = when (topicId) {
    "" -> "✍️ Tự thêm"
    Notebook.VOCAB_TOPIC -> "📚 Từ vựng"
    else -> snapshot.topic(topicId)?.let { it.emoji + " " + it.name } ?: "Chủ đề khác"
}

private val DayFormat = DateTimeFormatter.ofPattern("dd/MM")

internal fun reviewLabel(c: Flashcard, today: LocalDate) = when {
    c.schedule.isNew -> "chưa học"
    c.schedule.mastered -> "đã thuộc, không cần ôn"
    !c.schedule.nextReview.isAfter(today) -> "cần ôn hôm nay"
    c.schedule.nextReview == today.plusDays(1) -> "ôn ngày mai"
    else -> "ôn ngày " + c.schedule.nextReview.format(DayFormat)
}

/**
 * Form thêm/sửa thẻ: cụm, nghĩa, câu ví dụ và chủ đề; báo lỗi ngay dưới từng ô. Sửa thẻ giữ nguyên lịch ôn.
 * Khi thêm thẻ, gõ ô cụm từ thì có gợi ý [hint] ngay dưới ô.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CardForm(
    card: Flashcard, cards: List<Flashcard>, snapshot: ContentSnapshot, hint: PhraseHint?,
    onTextTyped: (String) -> Unit, onRetryHint: () -> Unit, onPicked: () -> Unit,
    onDismiss: () -> Unit, onSave: (Flashcard) -> Unit,
) {
    var text by rememberSaveable(card.id) { mutableStateOf(card.text) }
    var meaning by rememberSaveable(card.id) { mutableStateOf(card.meaning) }
    var example by rememberSaveable(card.id) { mutableStateOf(card.example) }
    var topicId by rememberSaveable(card.id) { mutableStateOf(card.topicId) }
    var touched by rememberSaveable(card.id) { mutableStateOf(false) }
    var topicOpen by remember { mutableStateOf(false) }
    // sửa thẻ thì không gợi ý: đổi sang cụm khác sẽ mang theo lịch ôn của cụm cũ
    val adding = card.id.isEmpty()
    val phraseHint = hint.takeIf { adding }
    val meaningFocus = remember { FocusRequester() }
    val textArea = remember { BringIntoViewRequester() }
    var typing by remember { mutableStateOf(false) }
    // gợi ý hiện bên dưới ô đang gõ nên có thể bị bàn phím che: cuộn cho thấy cả hai
    LaunchedEffect(phraseHint) { if (phraseHint != null && typing) textArea.bringIntoView() }
    val errors = Notebook.validate(text, meaning, example, card.id, cards)
    // chỉ báo "bắt buộc" sau khi người dùng đã gõ hoặc bấm Lưu; trùng/quá dài thì báo ngay
    fun shown(e: String?, value: String) = e?.takeIf { touched || value.isNotEmpty() }
    // chủ đề hiện tại có thể là chủ đề đang ẩn: vẫn giữ trong danh sách để không đổi ngầm
    val options = buildList {
        add("" to "✍️ Tự thêm")
        add(Notebook.VOCAB_TOPIC to "📚 Từ vựng")
        snapshot.allTopics.filter { it.id in snapshot.topics.map { t -> t.id } || it.id == card.topicId }.forEach { add(it.id to it.emoji + " " + it.name) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (card.id.isEmpty()) "Thêm thẻ" else "Sửa thẻ") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.bringIntoViewRequester(textArea), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FormField(
                        text, { text = it; if (adding) onTextTyped(it) }, "Cụm từ *", shown(errors.text, text), singleLine = true,
                        modifier = Modifier.onFocusChanged { typing = it.isFocused },
                    )
                    if (phraseHint != null) PhraseSuggestions(
                        phraseHint,
                        onPick = { text = it.text; meaning = it.meaning; onPicked(); meaningFocus.requestFocus() },
                        onRetry = onRetryHint,
                    )
                }
                FormField(meaning, { meaning = it }, "Nghĩa *", shown(errors.meaning, meaning), singleLine = true, modifier = Modifier.focusRequester(meaningFocus))
                FormField(example, { example = it }, "Câu ví dụ (tuỳ chọn)", errors.example, singleLine = false)
                ExposedDropdownMenuBox(topicOpen, { topicOpen = it }) {
                    OutlinedTextField(
                        options.firstOrNull { it.first == topicId }?.second ?: "Chủ đề khác", {}, readOnly = true, label = { Text("Chủ đề") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(topicOpen) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(topicOpen, { topicOpen = false }) {
                        options.forEach { (id, label) -> DropdownMenuItem({ Text(label) }, { topicId = id; topicOpen = false }) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                touched = true
                if (errors.ok) onSave(
                    card.copy(
                        id = card.id.ifEmpty { "own-" + UUID.randomUUID() }, text = text.trim().replace(Regex("\\s+"), " "),
                        meaning = meaning.trim(), example = example.trim(), topicId = topicId,
                    ),
                )
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } },
    )
}

@Composable
private fun FormField(value: String, onChange: (String) -> Unit, label: String, error: String?, singleLine: Boolean, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value, onChange, label = { Text(label) }, isError = error != null, singleLine = singleLine, minLines = if (singleLine) 1 else 2,
        supportingText = error?.let { { Text(it) } }, modifier = modifier.fillMaxWidth(),
    )
}
