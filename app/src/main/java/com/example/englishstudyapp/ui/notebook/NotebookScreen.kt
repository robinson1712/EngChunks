package com.example.englishstudyapp.ui.notebook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.domain.CardStatus
import com.example.englishstudyapp.domain.Flashcard
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.SpacedRepetition
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import java.time.LocalDate
import java.util.UUID

/** Sổ tay: danh sách thẻ, tìm kiếm, lọc chủ đề/trạng thái, tự thêm/sửa/xóa thẻ. */
@Composable
fun NotebookScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { CardStore(context) }
    var cards by remember { mutableStateOf(store.all()) }
    var query by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<CardStatus?>(null) }
    var editing by remember { mutableStateOf<Flashcard?>(null) }
    val topics = remember { ContentRepository.topics() }
    val shown = Notebook.filter(cards, query, topic, status)
    var spoken by rememberSaveable { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Sổ tay", "${cards.size} thẻ")
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!spoken, { spoken = false }, { Text("Cụm từ") })
            FilterChip(spoken, { spoken = true }, { Text("Bài đã nói") })
        }
        if (spoken) {
            SpokenList(Modifier.weight(1f))
            return@Column
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(query, { query = it }, label = { Text("Tìm cụm hoặc nghĩa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(topic == null, { topic = null }, { Text("Mọi chủ đề") })
                FilterChip(topic == Notebook.TALK, { topic = if (topic == Notebook.TALK) null else Notebook.TALK }, { Text("💬 Giao tiếp") })
                topics.forEach { t -> FilterChip(topic == t.id, { topic = if (topic == t.id) null else t.id }, { Text(t.emoji + " " + t.name) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(status == null, { status = null }, { Text("Tất cả") })
                CardStatus.entries.forEach { s -> FilterChip(status == s, { status = if (status == s) null else s }, { Text(s.label) }) }
            }
        }
        if (shown.isEmpty()) {
            Text(
                if (cards.isEmpty()) "Sổ tay còn trống. Học một bài hoặc bấm “Thêm thẻ” để bắt đầu." else "Không có thẻ nào khớp bộ lọc.",
                Modifier.weight(1f).fillMaxWidth().padding(32.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else LazyColumn(Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c.text, fontWeight = FontWeight.SemiBold)
                            Text(c.meaning, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(Notebook.status(c).label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        TextButton({ editing = c }) { Text("Sửa") }
                        TextButton({ store.delete(c.id); cards = store.all() }) { Text("Xóa") }
                    }
                }
            }
        }
        Button(
            onClick = { editing = Flashcard("", "", "", "", SpacedRepetition.initial(LocalDate.now(XpStreak.VN))) },
            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
        ) { Text("＋ Thêm thẻ", Modifier.padding(vertical = 6.dp)) }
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
