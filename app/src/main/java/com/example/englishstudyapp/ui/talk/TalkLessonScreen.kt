package com.example.englishstudyapp.ui.talk

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Box
import com.example.englishstudyapp.ui.common.GiotMood
import com.example.englishstudyapp.ui.common.GiotMascot
import com.example.englishstudyapp.ui.common.Confetti
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.ReviewLog
import com.example.englishstudyapp.data.TalkLesson
import com.example.englishstudyapp.data.TalkRepository
import com.example.englishstudyapp.data.TalkStore
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import com.example.englishstudyapp.ui.drill.DrillScreen
import java.time.LocalDate

/** Luyện ba cụm rồi đáp lại một người bạn; xong thì cụm vào sổ tay và được cộng XP. */
@Composable
fun TalkLessonScreen(lesson: TalkLesson, onBack: () -> Unit, onReview: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var missed by remember { mutableStateOf<Set<String>?>(null) }
    var xp by remember { mutableStateOf(0) }
    val missedNow = missed

    if (missedNow == null) {
        DrillScreen(
            chunks = lesson.chunks,
            pool = remember { TalkRepository.pool(lesson) },
            reply = lesson,
            onBack = onBack,
            onDone = {
                val today = LocalDate.now(XpStreak.VN)
                xp = XpStreak.sessionXp(lesson.chunks.map { c -> c.id !in it }, 0)
                ReviewLog(context).addXp(today, xp)
                CardStore(context).addChunks(lesson.chunks, today)
                TalkStore(context).complete(lesson.id)
                missed = it
            },
            modifier = modifier,
        )
        return
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Column(Modifier.fillMaxSize()) {
        GradientHeader("Xong bài “${lesson.title}”!", "+$xp XP · ${lesson.chunks.size} cụm đã vào sổ tay")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GiotMascot(Modifier.align(Alignment.CenterHorizontally), GiotMood.HAPPY, 88.dp)
            lesson.chunks.forEach {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(it.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(it.meaning, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (it.id in missedNow) Text("Cần ôn thêm", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Text("Tab Ôn tập sẽ nhắc lại đúng lúc bạn sắp quên.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
            Button(onBack, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Về dòng sông") }
            TextButton(onReview, Modifier.fillMaxWidth()) { Text("Ôn tập các cụm") }
        }
    }
    Confetti(Modifier.matchParentSize())
    }
}
