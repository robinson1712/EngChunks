package com.example.englishstudyapp.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.VocabProgressStore
import com.example.englishstudyapp.data.VocabRepository
import com.example.englishstudyapp.domain.HintState
import com.example.englishstudyapp.domain.Vocab
import com.example.englishstudyapp.domain.VocabEntry
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import com.example.englishstudyapp.ui.components.HintBar
import com.example.englishstudyapp.ui.theme.Warning
import com.example.englishstudyapp.ui.theme.Success
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private class TypingSession(val words: List<VocabEntry>, val sameMeaning: Map<Int, List<VocabEntry>>)

/** Gõ chữ: thấy nghĩa tiếng Việt, gõ từ tiếng Anh. Đúng ngay lần đầu và không dùng gợi ý mới tính là nhớ. */
@Composable
fun VocabTypingScreen(lesson: Int?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val today = remember { LocalDate.now(XpStreak.VN) }
    var session by remember { mutableStateOf<TypingSession?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    var mistakes by remember { mutableIntStateOf(0) }
    var solved by remember { mutableStateOf(false) }
    var gaveUp by remember { mutableStateOf(false) }
    var hints by remember { mutableStateOf(HintState()) }
    var remembered by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        session = withContext(Dispatchers.IO) {
            val all = VocabRepository.all(context)
            val words = if (lesson != null) VocabRepository.lessons(context)[lesson] else Vocab.pick(all, VocabProgressStore(context).all(), today, VOCAB_SESSION_SIZE)
            val byMeaning = all.groupBy { it.meaning }
            TypingSession(words, words.associate { w -> w.id to byMeaning[w.meaning].orEmpty().filter { it.id != w.id } })
        }
    }
    val s = session
    val done = s != null && index >= s.words.size

    fun check() {
        val e = s!!.words[index]
        if (Vocab.isCorrect(input, e, s.sameMeaning[e.id].orEmpty())) solved = true else mistakes++
    }

    fun next() {
        val e = s!!.words[index]
        val ok = solved && mistakes == 0 && !hints.anyUsed
        VocabProgressStore(context).review(listOf(e.id), ok, today)
        if (ok) remembered++
        index++; input = ""; mistakes = 0; solved = false; gaveUp = false; hints = HintState()
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Gõ chữ", if (s == null) "Đang tải…" else "Từ ${minOf(index + 1, s.words.size)}/${s.words.size}", onBack = onBack)
        Column(Modifier.weight(1f).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (s != null && !done) {
                val e = s.words[index]
                LinearProgressIndicator({ index / s.words.size.toFloat() }, Modifier.fillMaxWidth())
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(e.meaning, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (e.pos.isNotEmpty()) Text("Loại từ: ${e.pos}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (e.ipa.isNotEmpty()) Text(e.ipa, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedTextField(
                    input, { input = it }, Modifier.fillMaxWidth(), label = { Text("Gõ từ tiếng Anh") }, singleLine = true,
                    enabled = !solved && !gaveUp, isError = mistakes > 0 && !solved,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { check() }),
                )
                when {
                    solved -> Text("✅ Chính xác: ${e.word}", color = Success, fontWeight = FontWeight.Bold)
                    gaveUp -> Text("Đáp án: ${e.word}", color = Warning, fontWeight = FontWeight.Bold)
                    mistakes > 0 -> Text("Chưa đúng, thử lại (nhầm $mistakes lần)", color = Warning)
                }
                if (!solved && !gaveUp) HintBar(Chunk(e.id.toString(), "vocab", e.word, e.meaning, e.ipa.ifEmpty { e.word }), hints, { hints = it })
            } else if (done) {
                Text("🎉 Nhớ $remembered/${s!!.words.size} từ ngay lần đầu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                s == null -> {}
                done -> Button(onBack, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Xong") }
                solved || gaveUp -> Button(::next, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text(if (index == s.words.lastIndex) "Hoàn thành" else "Từ tiếp theo") }
                else -> {
                    Button(::check, Modifier.fillMaxWidth(), enabled = input.isNotBlank(), shape = RoundedCornerShape(16.dp)) { Text("Kiểm tra") }
                    OutlinedButton({ gaveUp = true; mistakes++ }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Hiện đáp án") }
                }
            }
        }
    }
}
