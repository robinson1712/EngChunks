package com.example.englishstudyapp.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.VocabProgressStore
import com.example.englishstudyapp.data.VocabRepository
import com.example.englishstudyapp.domain.Vocab
import com.example.englishstudyapp.domain.VocabEntry
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.common.rememberSpeaker
import com.example.englishstudyapp.ui.components.GradientHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

const val VOCAB_SESSION_SIZE = 10

/** Flashcard: thấy từ → lật xem nghĩa → tự chấm nhớ/chưa nhớ. Từ "chưa nhớ" được xếp lại cuối phiên một lần. */
@Composable
fun VocabFlashcardScreen(lesson: Int?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val today = remember { LocalDate.now(XpStreak.VN) }
    var queue by remember { mutableStateOf<List<VocabEntry>?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    var remembered by remember { mutableIntStateOf(0) }
    val speak = rememberSpeaker()
    LaunchedEffect(Unit) {
        queue = withContext(Dispatchers.IO) {
            if (lesson != null) VocabRepository.lessons(context)[lesson]
            else Vocab.pick(VocabRepository.all(context), VocabProgressStore(context).all(), today, VOCAB_SESSION_SIZE)
        }
    }
    val q = queue

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Flashcard", if (q == null) "Đang tải…" else "Thẻ ${minOf(index + 1, q.size)}/${q.size}", onBack = onBack)
        Column(Modifier.weight(1f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (q != null && index < q.size) {
                val e = q[index]
                LinearProgressIndicator({ index / q.size.toFloat() }, Modifier.fillMaxWidth())
                Card(Modifier.fillMaxWidth().heightIn(min = 220.dp).clip(RoundedCornerShape(24.dp)).clickable { flipped = !flipped }, shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!flipped) {
                            Text(e.word, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            if (e.pos.isNotEmpty()) Text(e.pos, color = MaterialTheme.colorScheme.primary)
                            if (e.ipa.isNotEmpty()) Text(e.ipa, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton({ speak(e.word) }) { Text("🔊 Nghe") }
                            Text("Chạm thẻ để xem nghĩa", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            Text(e.meaning, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            Text(e.word, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else if (q != null) {
                Text("🎉 Xong phiên: nhớ $remembered/${q.size} thẻ", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp)) {
            if (q != null && index < q.size) {
                if (!flipped) Button({ flipped = true }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Lật thẻ") }
                else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((label, ok) in listOf("Chưa nhớ" to false, "Đã nhớ" to true)) {
                        val click = {
                            val e = q[index]
                            VocabProgressStore(context).review(listOf(e.id), ok, today)
                            if (ok) remembered++ else if (e !in q.drop(index + 1)) queue = q + e
                            index++; flipped = false
                        }
                        if (ok) Button(click, Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) { Text(label) }
                        else OutlinedButton(click, Modifier.weight(1f), shape = RoundedCornerShape(16.dp)) { Text(label) }
                    }
                }
            } else if (q != null) Button(onBack, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Xong") }
        }
    }
}
