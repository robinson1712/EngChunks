package com.example.studyheros.ui.deck

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.CardDraft
import com.example.studyheros.domain.Decks
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.ImportPreview
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.StudyMode
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.notebook.FormField
import com.example.studyheros.ui.notebook.reviewLabel
import com.example.studyheros.ui.review.MemoryRow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private enum class DeckDialog { RENAME, DELETE, IMPORT }

/** Số dòng lỗi liệt kê trong hộp nhập; còn lại gom thành một dòng. */
private const val SKIPPED_SHOWN = 8

/**
 * Một bộ thẻ: gợi ý việc nên làm (AC-31), 3 chế độ học, danh sách thẻ kèm mức nhớ, thêm/sửa/xoá thẻ, nhập danh sách,
 * đổi tên và xoá bộ.
 */
@Composable
fun DeckScreen(deckId: String, onStudy: (StudyMode) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm: DeckViewModel = viewModel()
    LaunchedEffect(deckId) { vm.open(deckId) }
    val gone by vm.gone.collectAsState()
    LaunchedEffect(gone) { if (gone) onBack() }
    val state by vm.state.collectAsState()
    // giữ khi xoay màn hình: hộp thoại đang mở, thẻ đang sửa ("" = thẻ mới) và thẻ đang hỏi xoá
    var dialog by rememberSaveable { mutableStateOf<DeckDialog?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val ui = state
    if (ui == null) {
        Column(modifier.fillMaxSize()) { GradientHeader("Bộ thẻ", "Đang tải…", onBack = onBack) }
        return
    }
    val full = ui.cards.size >= Decks.MAX_CARDS

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader(ui.deck.name, summary(ui.stats), onBack = onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "study") { StudyPanel(ui, onStudy) }
            item(key = "manage") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ dialog = DeckDialog.IMPORT }, enabled = !full) { Text("Nhập danh sách") }
                    TextButton({ dialog = DeckDialog.RENAME }) { Text("Đổi tên") }
                    TextButton({ dialog = DeckDialog.DELETE }) { Text("Xóa bộ", color = MaterialTheme.colorScheme.error) }
                }
            }
            items(ui.items, key = { it.id }) { item -> CardRow(item, vm.today, { editingId = item.id }, { deletingId = item.id }) }
        }
        BottomActions {
            if (full) Text("Bộ đã đủ ${Decks.MAX_CARDS} thẻ, không thêm được nữa.", style = MaterialTheme.typography.bodySmall)
            PrimaryButton("＋  Thêm thẻ", { editingId = "" }, enabled = !full)
        }
    }

    when (dialog) {
        DeckDialog.RENAME -> DeckNameDialog("Đổi tên bộ", ui.deck.name, ui.deck.id, ui.otherDecks, onDismiss = { dialog = null }) {
            vm.rename(it); dialog = null
        }
        DeckDialog.DELETE -> ConfirmDelete("Xóa bộ thẻ?", "“${ui.deck.name}” và ${ui.stats.total} thẻ trong đó sẽ bị xóa.", { dialog = null }) {
            dialog = null; vm.delete()
        }
        DeckDialog.IMPORT -> ImportDialog(vm) { dialog = null }
        null -> {}
    }

    ui.cards.firstOrNull { it.id == deletingId }?.let { card ->
        ConfirmDelete("Xóa thẻ?", "“${card.text.take(80)}” sẽ bị xóa cùng lịch ôn của nó.", { deletingId = null }) {
            vm.deleteCard(card.id); deletingId = null
        }
    }

    editingId?.let { id ->
        val card = ui.cards.firstOrNull { it.id == id }
        if (id.isEmpty() || card != null) CardDialog(card, ui.cards, onDismiss = { editingId = null }) {
            vm.saveCard(card?.id, it); editingId = null
        }
    }
}

/** Gợi ý việc nên làm theo đường cong lãng quên, rồi 3 chế độ học. */
@Composable
private fun StudyPanel(ui: DeckUiState, onStudy: (StudyMode) -> Unit) {
    val s = ui.stats
    AppCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                s.total == 0 -> Text("Bộ chưa có thẻ. Thêm thẻ hoặc dán danh sách để mở các chế độ học.")
                s.due > 0 -> PrimaryButton("Ôn ${s.due} thẻ sắp quên", { onStudy(StudyMode.FLASHCARD) })
                s.fresh > 0 -> PrimaryButton("Học ${s.fresh} thẻ mới", { onStudy(StudyMode.FLASHCARD) })
                s.mastered == s.total -> Text("🎉 Bạn đã thuộc hết thẻ trong bộ này.", fontWeight = FontWeight.SemiBold)
                else -> s.nextReview?.let { Text("Chưa cần ôn. Lần ôn tiếp theo: ${it.format(DateTimeFormatter.ofPattern("dd/MM"))}.") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(StudyMode.FLASHCARD to "🃏 Thẻ", StudyMode.MATCH to "🔗 Nối", StudyMode.TYPING to "⌨️ Gõ").forEach { (mode, label) ->
                    SecondaryButton(label, { onStudy(mode) }, Modifier.weight(1f), enabled = Decks.canStudy(ui.cards, mode))
                }
            }
            if (s.total > 0 && !Decks.canStudy(ui.cards, StudyMode.MATCH)) {
                Text("Nối từ cần ít nhất 2 mặt sau khác nhau.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CardRow(item: ReviewItem, today: LocalDate, onEdit: () -> Unit, onDelete: () -> Unit) {
    val card = item.card ?: return
    AppCard {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 14.dp, end = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // thẻ đã học hiện thanh mức nhớ; thẻ mới chưa có lịch nên chỉ ghi "Mới"
            if (item.schedule != null) MemoryRow(item, today)
            else Row(verticalAlignment = Alignment.CenterVertically) {
                Text(card.text, Modifier.weight(1f).padding(end = 8.dp), fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Pill("Mới", MaterialTheme.colorScheme.primary)
            }
            Text(card.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (item.isNew) "" else reviewLabel(card, today), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                TextButton(onEdit) { Text("Sửa") }
                TextButton(onDelete) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

/** Form thêm ([card] = null) hoặc sửa thẻ; báo lỗi dưới từng ô. */
@Composable
private fun CardDialog(card: Flashcard?, cards: List<Flashcard>, onDismiss: () -> Unit, onSave: (CardDraft) -> Unit) {
    val key = card?.id.orEmpty()
    var text by rememberSaveable(key) { mutableStateOf(card?.text.orEmpty()) }
    var meaning by rememberSaveable(key) { mutableStateOf(card?.meaning.orEmpty()) }
    var example by rememberSaveable(key) { mutableStateOf(card?.example.orEmpty()) }
    var touched by rememberSaveable(key) { mutableStateOf(false) }
    val errors = Decks.validateCard(text, meaning, example, key, cards)
    fun shown(e: String?, value: String) = e?.takeIf { touched || value.isNotEmpty() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (card == null) "Thêm thẻ" else "Sửa thẻ") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormField(text, { text = it }, "Mặt trước *", shown(errors.text, text), singleLine = false)
                FormField(meaning, { meaning = it }, "Mặt sau *", shown(errors.meaning, meaning), singleLine = false)
                FormField(example, { example = it }, "Ví dụ (tuỳ chọn)", errors.example, singleLine = false)
            }
        },
        confirmButton = { TextButton({ touched = true; if (errors.ok) onSave(CardDraft(text, meaning, example)) }) { Text("Lưu") } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } },
    )
}

/** Dán danh sách, xem trước số thẻ sẽ thêm và các dòng bị bỏ rồi mới xác nhận (AC-17). */
@Composable
private fun ImportDialog(vm: DeckViewModel, onClose: () -> Unit) {
    val context = LocalContext.current.applicationContext
    // ô nhập giữ state tại chỗ để con trỏ không nhảy; ViewModel giữ bản qua xoay màn hình
    var text by remember { mutableStateOf(vm.importText.value) }
    val preview by vm.importPreview.collectAsState()
    val importing by vm.importing.collectAsState()
    // preview đi sau ô nhập một nhịp; ô trống thì không hiện số cũ
    val count = if (text.isBlank()) 0 else preview.cards.size
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Nhập danh sách") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Mỗi dòng một thẻ, ví dụ: apple - quả táo. Cũng tách được bằng tab, “:” hoặc “;”.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(text, { text = it; vm.setImportText(it) }, Modifier.fillMaxWidth(), minLines = 5, maxLines = 8)
                if (text.isNotBlank()) PreviewSummary(preview)
            }
        },
        confirmButton = {
            TextButton(
                {
                    vm.import { r ->
                        Toast.makeText(context, "Đã thêm ${r.cards.size} thẻ", Toast.LENGTH_SHORT).show()
                        onClose()
                    }
                },
                enabled = count > 0 && !importing,
            ) { Text("Thêm $count thẻ") }
        },
        dismissButton = { TextButton(onClose) { Text("Hủy") } },
    )
}

@Composable
private fun PreviewSummary(p: ImportPreview) {
    Text("Sẽ thêm ${p.cards.size} thẻ", fontWeight = FontWeight.SemiBold)
    if (p.overflow > 0) Text("${p.overflow} thẻ không thêm được vì bộ tối đa ${Decks.MAX_CARDS} thẻ.", color = MaterialTheme.colorScheme.error)
    p.skipped.take(SKIPPED_SHOWN).forEach {
        Text("Dòng ${it.line}: ${it.reason.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    if (p.skipped.size > SKIPPED_SHOWN) Text("… và ${p.skipped.size - SKIPPED_SHOWN} dòng nữa bị bỏ qua", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ConfirmDelete(title: String, body: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = { TextButton(onConfirm) { Text("Xóa", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } },
    )
}
