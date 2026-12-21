package com.example.englishstudyapp.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.ReviewLog
import com.example.englishstudyapp.data.TalkRepository
import com.example.englishstudyapp.domain.Flashcard
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.SpacedRepetition
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.common.rememberSpeaker
import com.example.englishstudyapp.ui.components.GradientHeader
import java.time.LocalDate

/** Ôn hôm nay: thấy nghĩa, tự nói cụm tiếng Anh, lật thẻ rồi tự chấm. */
@Composable
fun ReviewScreen(onDone: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { CardStore(context) }
    val today = remember { LocalDate.now(XpStreak.VN) }
    val queue = remember { Notebook.due(store.all(), today) }
    val chunks = remember { ContentRepository.allChunks() + TalkRepository.topics.flatMap { it.chunks } }
    val speak = rememberSpeaker()
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val card = queue.getOrNull(index)

    fun rate(c: Flashcard, remembered: Boolean) {
        store.upsert(c.copy(schedule = SpacedRepetition.review(c.schedule, remembered, today)))
        ReviewLog(context).add(today, 1)
        index++
        flipped = false
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ôn tập", if (card == null) "Thẻ quay lại đúng lúc bạn sắp quên" else "Còn ${queue.size - index} thẻ")
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (card == null) {
                val (title, detail) = when {
                    store.all().isEmpty() -> "Chưa có thẻ ôn nào" to "Học xong một bài, các cụm sẽ xuất hiện ở đây."
                    queue.isEmpty() -> "Hôm nay không có thẻ đến hạn" to "Bạn có ${store.all().size} thẻ, chúng sẽ quay lại sau."
                    else -> "Hôm nay ôn xong rồi" to "${queue.size} thẻ, +${XpStreak.reviewXp(queue.size)} XP."
                }
                Text(title, Modifier.fillMaxWidth().padding(top = 32.dp), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(detail, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            } else {
                LinearProgressIndicator({ index / queue.size.toFloat() }, Modifier.fillMaxWidth())
                Card(Modifier.fillMaxWidth().heightIn(min = 260.dp)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Hộp ${card.schedule.level + 1}/${SpacedRepetition.INTERVALS.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Nói cụm tiếng Anh có nghĩa là:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(card.meaning, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        if (flipped) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(card.text, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                                TextButton({ speak(card.text) }) { Text("🔊 Nghe") }
                            }
                            Notebook.source(card, chunks)?.let { Text("Ví dụ: ${it.example}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        } else {
                            Text("Thử nói thành tiếng trước khi lật thẻ.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text("Chưa nhớ cũng không sao: thẻ sẽ quay lại sớm hơn, không bị trừ gì cả.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
            val main = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            when {
                card == null -> Button(onDone, main) { Text("Về trang IELTS") }
                !flipped -> Button({ flipped = true }, main) { Text("Lật thẻ") }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton({ rate(card, false) }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Chưa nhớ") }
                    Button({ rate(card, true) }, Modifier.weight(1f).heightIn(min = 52.dp)) { Text("Nhớ rồi") }
                }
            }
        }
    }
}
