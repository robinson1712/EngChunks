package com.example.studyheros.ui.vocab

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate

/** Trạng thái đã lưu của [entry] trong sổ tay và hàm bật/tắt (kèm thông báo ngắn). */
@Composable
private fun rememberSaved(entry: VocabEntry): Pair<Boolean, () -> Unit> {
    val context = LocalContext.current
    val store = remember { CardStore(context) }
    val scope = rememberCoroutineScope()
    val saved by remember(entry.id) { store.observeHas(Notebook.vocabId(entry)) }.collectAsState(false)
    return saved to {
        scope.launch {
            val now = store.toggleVocab(entry, LocalDate.now(XpStreak.VN))
            Toast.makeText(context, if (now) "Đã lưu “${entry.word}” vào sổ tay" else "Đã bỏ “${entry.word}” khỏi sổ tay", Toast.LENGTH_SHORT).show()
        }
    }
}

/** Nút "Lưu vào sổ tay" / "Đã lưu"; bấm lần nữa để bỏ ra. */
@Composable
fun SaveToNotebookButton(entry: VocabEntry, modifier: Modifier = Modifier) {
    val (saved, toggle) = rememberSaved(entry)
    FilledTonalButton(toggle, modifier) { Text(if (saved) "✓  Đã lưu sổ tay" else "🔖  Lưu vào sổ tay") }
}

/** Nút tròn nhỏ dùng trong bảng từ: ✓ nền đặc khi đã lưu, ＋ nền nhạt khi chưa. */
@Composable
fun SaveToNotebookIcon(entry: VocabEntry, modifier: Modifier = Modifier) {
    val (saved, toggle) = rememberSaved(entry)
    Box(
        modifier.size(36.dp).clip(CircleShape)
            .background(if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .clickable(onClickLabel = if (saved) "Bỏ khỏi sổ tay" else "Lưu vào sổ tay", onClick = toggle),
        contentAlignment = Alignment.Center,
    ) {
        Text(if (saved) "✓" else "＋", fontWeight = FontWeight.Bold, color = if (saved) Color.White else MaterialTheme.colorScheme.primary)
    }
}
