package com.example.englishstudyapp.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.ProgressStore
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.SpacedRepetition
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import java.time.LocalDate

/** Ôn hôm nay: lần lượt các thẻ đến hạn, tự chấm nhớ/chưa nhớ rồi cập nhật lịch ôn. */
@Composable
fun ReviewScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { CardStore(context) }
    val today = remember { LocalDate.now(XpStreak.VN) }
    val queue = remember { Notebook.due(store.all(), today) }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ôn hôm nay", if (queue.isEmpty()) "Không có thẻ cần ôn" else "Thẻ ${minOf(index + 1, queue.size)}/${queue.size}", onBack = onBack)
        Column(Modifier.weight(1f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when {
                queue.isEmpty() -> Text("Hôm nay bạn không có thẻ nào đến hạn. Quay lại vào ngày mai nhé! 🎉", color = MaterialTheme.colorScheme.onSurfaceVariant)
                index >= queue.size -> Text(
                    "🎉 Xong ${queue.size} thẻ, +${XpStreak.reviewXp(queue.size)} XP",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                )
                else -> {
                    LinearProgressIndicator({ index / queue.size.toFloat() }, Modifier.fillMaxWidth())
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(queue[index].text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(if (revealed) queue[index].meaning else "Chạm “Hiện nghĩa” để kiểm tra", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (index < queue.size) {
                if (!revealed) Button({ revealed = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Hiện nghĩa") }
                else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((label, ok) in listOf("Chưa nhớ" to false, "Đã nhớ" to true)) {
                        val onClick = {
                            val c = queue[index]
                            store.upsert(c.copy(schedule = SpacedRepetition.review(c.schedule, ok, today)))
                            ProgressStore(context).record(XpStreak.reviewXp(1), today)
                            index++; revealed = false
                        }
                        if (ok) Button(onClick, Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) { Text(label) }
                        else OutlinedButton(onClick, Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) { Text(label) }
                    }
                }
            } else Button(onBack, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Về trang chủ") }
        }
    }
}
