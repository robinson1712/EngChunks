package com.example.studyheros.ui.notebook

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.CardStore
import com.example.studyheros.data.ContentRepository
import com.example.studyheros.domain.CardStatus
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.theme.Teal500
import java.time.LocalDate
import java.util.UUID

/** Sổ tay: danh sách thẻ, tìm kiếm, lọc chủ đề/trạng thái, tự thêm/sửa/xóa thẻ. */
@Composable
fun NotebookScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { CardStore(context) }
    var cards by remember { mutableStateOf(store.all()) }
    var query by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<CardStatus?>(null) }
    var editing by remember { mutableStateOf<Flashcard?>(null) }
    var deleting by remember { mutableStateOf<Flashcard?>(null) }
    val topics = remember { ContentRepository.topics() }
    val shown = Notebook.filter(cards, query, topic, status)

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Sổ tay", "${cards.size} thẻ", onBack = onBack)
        Column(Modifier.padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                query, { query = it }, placeholder = { Text("Tìm cụm hoặc nghĩa") }, leadingIcon = { Text("🔍") }, singleLine = true,
                shape = TileShape, modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(status == null, { status = null }, { Text("Tất cả") })
                CardStatus.entries.forEach { s -> FilterChip(status == s, { status = if (status == s) null else s }, { Text(s.label) }) }
                Box(Modifier.padding(horizontal = 4.dp).size(1.dp, 32.dp).background(MaterialTheme.colorScheme.outlineVariant).align(Alignment.CenterVertically))
                FilterChip(topic == null, { topic = null }, { Text("Mọi chủ đề") })
                FilterChip(topic == Notebook.VOCAB_TOPIC, { topic = if (topic == Notebook.VOCAB_TOPIC) null else Notebook.VOCAB_TOPIC }, { Text("📚 Từ vựng") })
                topics.forEach { t -> FilterChip(topic == t.id, { topic = if (topic == t.id) null else t.id }, { Text(t.emoji + " " + t.name) }) }
            }
        }
        if (shown.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (cards.isEmpty()) EmptyState("📒", "Sổ tay còn trống", "Học một bài để tự lưu cụm từ, bấm “Lưu vào sổ tay” khi học từ vựng, hoặc bấm “Thêm thẻ” để tự tạo.")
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
                            Pill(st.label, if (st == CardStatus.MASTERED) Teal500 else MaterialTheme.colorScheme.primary, Modifier.padding(top = 6.dp))
                        }
                        TextButton({ editing = c }) { Text("Sửa") }
                        TextButton({ deleting = c }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
        BottomActions {
            PrimaryButton("＋  Thêm thẻ", { editing = Flashcard("", "", "", "", SpacedRepetition.initial(LocalDate.now(XpStreak.VN))) })
        }
    }

    deleting?.let { card ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xóa thẻ?") },
            text = { Text("“${card.text}” sẽ bị xóa khỏi sổ tay cùng lịch ôn của nó.") },
            confirmButton = {
                TextButton({ store.delete(card.id); cards = store.all(); deleting = null }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ deleting = null }) { Text("Hủy") } },
        )
    }

    editing?.let { card ->
        var text by remember(card) { mutableStateOf(card.text) }
        var meaning by remember(card) { mutableStateOf(card.meaning) }
        val valid = text.isNotBlank() && meaning.isNotBlank()
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (card.id.isEmpty()) "Thêm thẻ" else "Sửa thẻ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(text, { text = it }, label = { Text("Cụm từ") }, isError = text.isBlank(), singleLine = true)
                    OutlinedTextField(meaning, { meaning = it }, label = { Text("Nghĩa") }, isError = meaning.isBlank(), singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = {
                    store.upsert(card.copy(id = card.id.ifEmpty { "own-" + UUID.randomUUID() }, text = text.trim(), meaning = meaning.trim()))
                    cards = store.all(); editing = null
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton({ editing = null }) { Text("Hủy") } },
        )
    }
}
