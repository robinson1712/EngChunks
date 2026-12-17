package com.example.englishstudyapp.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.VocabProgressStore
import com.example.englishstudyapp.data.VocabRepository
import com.example.englishstudyapp.domain.SpacedRepetition
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Chọn chế độ học từ vựng, kèm số liệu tiến độ. [modes] là danh sách (tên, mô tả, hành động). */
@Composable
fun VocabHubScreen(modes: List<Triple<String, String, () -> Unit>>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var total by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { total = VocabRepository.all(context).size; progress = VocabProgressStore(context).all() }
    }
    val today = remember { LocalDate.now(XpStreak.VN) }
    val due = progress.values.count { SpacedRepetition.isDue(it, today) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Từ vựng", if (total == 0) "Đang tải…" else "$total từ · ${progress.size} đã học · ${progress.values.count { it.mastered }} đã thuộc · $due cần ôn", onBack = onBack)
        Column(Modifier.padding(20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            modes.forEach { (title, desc, go) ->
                Card(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(enabled = total > 0, onClick = go), shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(18.dp)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(desc, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
