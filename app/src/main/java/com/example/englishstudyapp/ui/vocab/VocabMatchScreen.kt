package com.example.englishstudyapp.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.VocabProgressStore
import com.example.englishstudyapp.data.VocabRepository
import com.example.englishstudyapp.domain.Vocab
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import com.example.englishstudyapp.ui.games.MatchGameScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private const val PAIRS = 5

/** Nối từ với nghĩa: 2 vòng × 5 cặp, dùng lại MatchGameScreen của phần cụm. Vòng không nhầm lần nào mới tính là nhớ. */
@Composable
fun VocabMatchScreen(lesson: Int?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val today = remember { LocalDate.now(XpStreak.VN) }
    var rounds by remember { mutableStateOf<List<List<Chunk>>?>(null) }
    var round by remember { mutableIntStateOf(0) }
    var perfect by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        rounds = withContext(Dispatchers.IO) {
            val picked = if (lesson != null) Vocab.rounds(VocabRepository.lessons(context)[lesson], PAIRS)
            else Vocab.pick(VocabRepository.all(context), VocabProgressStore(context).all(), today, VOCAB_SESSION_SIZE, distinctMeanings = true).chunked(PAIRS)
            // hint mức 3 của MatchGameScreen hiện "example", nên đưa phiên âm vào đó
            picked.map { r -> r.map { Chunk(it.id.toString(), "vocab", it.word, it.meaning, it.ipa.ifEmpty { it.word }) } }
        }
    }
    val r = rounds
    when {
        r == null -> Column(modifier.fillMaxSize()) { GradientHeader("Nối từ", "Đang tải…", onBack = onBack) }
        round < r.size -> key(round) {
            MatchGameScreen(
                chunks = r[round], onBack = onBack,
                onFinish = { ok ->
                    VocabProgressStore(context).review(r[round].map { it.id.toInt() }, ok, today)
                    if (ok) perfect++
                    round++
                },
                modifier = modifier,
            )
        }
        else -> Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            GradientHeader("Nối từ", "Hoàn thành", onBack = onBack)
            Column(Modifier.weight(1f).padding(20.dp)) {
                Text("🎉 $perfect/${r.size} vòng không nhầm lần nào", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onBack, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Xong") }
            }
        }
    }
}
