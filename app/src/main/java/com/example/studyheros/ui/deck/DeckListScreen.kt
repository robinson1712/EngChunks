package com.example.studyheros.ui.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.Deck
import com.example.studyheros.domain.DeckStats
import com.example.studyheros.domain.Decks
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.notebook.FormField

/** "Bộ thẻ của tôi": các bộ kèm số thẻ, số cần ôn, mức nhớ; nút tạo bộ. */
@Composable
fun DeckListScreen(onOpen: (deckId: String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm: DeckListViewModel = viewModel()
    val rows = vm.state.collectAsState().value
    var creating by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Bộ thẻ của tôi", if (rows == null) "Đang tải…" else "${rows.size} bộ", onBack = onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (vm.isGuest) item {
                Text(
                    "Bạn đang dùng chế độ khách: bộ thẻ sẽ bị xoá khi mở lại app. Đăng nhập để giữ lại.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                )
            }
            if (rows?.isEmpty() == true) item { EmptyState("🗂️", "Chưa có bộ thẻ nào", "Tạo một bộ rồi thêm thẻ hoặc dán danh sách để bắt đầu học.") }
            items(rows.orEmpty(), key = { it.deck.id }) { row ->
                AppCard(Modifier.clickable { onOpen(row.deck.id) }) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(row.deck.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(summary(row.stats), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        BottomActions { PrimaryButton("＋  Tạo bộ thẻ", { creating = true }, enabled = rows != null) }
    }

    if (creating) DeckNameDialog("Tạo bộ thẻ", "", "", rows.orEmpty().map { it.deck }, onDismiss = { creating = false }) {
        creating = false
        vm.create(it, onOpen)
    }
}

internal fun summary(s: DeckStats) = "${s.total} thẻ · ${s.fresh} mới · ${s.due} đến hạn · ${s.mastered} đã thuộc" +
    (s.memory?.let { " · nhớ $it%" } ?: "")

/** Hộp thoại đặt tên, dùng cho tạo bộ ([editingId] = "") và đổi tên. */
@Composable
internal fun DeckNameDialog(title: String, initial: String, editingId: String, decks: List<Deck>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    var touched by rememberSaveable { mutableStateOf(false) }
    val error = Decks.validateName(name, editingId, decks)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { FormField(name, { name = it }, "Tên bộ *", error?.takeIf { touched || name.isNotEmpty() }, singleLine = true) },
        confirmButton = { TextButton({ touched = true; if (error == null) onSave(name) }) { Text("Lưu") } },
        dismissButton = { TextButton(onDismiss) { Text("Hủy") } },
    )
}
