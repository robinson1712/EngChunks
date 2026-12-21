package com.example.englishstudyapp.ui.talk

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.TalkLesson
import com.example.englishstudyapp.data.TalkRepository
import com.example.englishstudyapp.data.TalkStore
import com.example.englishstudyapp.data.TalkTopic
import com.example.englishstudyapp.domain.Journey
import com.example.englishstudyapp.ui.components.GradientHeader
import com.example.englishstudyapp.ui.journey.MapSign
import com.example.englishstudyapp.ui.journey.MapStop

/** Dòng sông chảy từ nguồn (đáy bản đồ) ra biển (đỉnh); màu bờ đổi dần từ xanh lá sang xanh biển. */
private val GROUNDS = listOf(Color(0xFFDDF2E4), Color(0xFFD3EFE3), Color(0xFFD6F0EC), Color(0xFFD2EDF3), Color(0xFFD3E9F8), Color(0xFFC6E2F7))
private val BANK = Color(0xFF8CC4E8)
private val WATER = Color(0xFFBFE3FB)

private sealed interface RiverRow {
    val key: String
    val stage: Int

    data class Stop(override val stage: Int, val lesson: TalkLesson, val number: Int, val t: Int) : RiverRow {
        override val key get() = lesson.id
    }

    data class Sign(override val stage: Int, val topic: TalkTopic, val t: Float) : RiverRow {
        override val key get() = "sign-${topic.id}"
    }
}

/** Các hàng theo thứ tự đi (phần tử đầu nằm dưới cùng). */
private fun riverRows(): List<RiverRow> {
    var t = 0
    return TalkRepository.topics.flatMapIndexed { i, topic ->
        topic.lessons.mapIndexed { n, lesson -> RiverRow.Stop(i, lesson, n + 1, t++) } + RiverRow.Sign(i, topic, t - 0.5f)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TalkScreen(onStart: (lessonId: String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val done = remember { TalkStore(context).done() }
    val rows = remember { riverRows() }
    val next = remember { Journey.suggested(TalkRepository.lessons.map { it.id }, done) }
    val list = rememberLazyListState((rows.indexOfFirst { it.key == next } - 1).coerceAtLeast(0))
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxSize()) {
        GradientHeader("Giao tiếp", "Cụm nói chuyện hằng ngày · đã học ${done.size * 3}/${TalkRepository.lessons.size * 3} cụm")
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, reverseLayout = true) {
            items(rows, key = { it.key }) { row ->
                val ground = GROUNDS[row.stage % GROUNDS.size]
                when (row) {
                    is RiverRow.Stop -> MapStop(
                        t = row.t, ground = ground, done = row.lesson.id in done, suggested = row.lesson.id == next,
                        number = row.number, label = row.lesson.title,
                        description = "Bài ${row.lesson.title}" + if (row.lesson.id in done) ", đã học" else "",
                        bank = BANK, water = WATER,
                    ) { openId = row.lesson.id }
                    is RiverRow.Sign -> MapSign(
                        t = row.t, ground = ground, emoji = row.topic.emoji, caption = "Chặng ${row.stage + 1} · ${row.topic.place}",
                        title = row.topic.title, progress = "${row.topic.lessons.count { it.id in done }}/${row.topic.lessons.size}",
                        bank = BANK, water = WATER,
                    )
                }
            }
        }
    }

    openId?.let(TalkRepository::lesson)?.let { lesson ->
        ModalBottomSheet(onDismissRequest = { openId = null }) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp)) {
                Text(TalkRepository.topics.first { it.id == lesson.topicId }.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(lesson.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 8.dp))
                lesson.chunks.forEach {
                    Text(it.text, fontWeight = FontWeight.Bold)
                    Text(it.meaning, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                }
                Text("Cuối bài: ${lesson.situation}", style = MaterialTheme.typography.bodySmall)
                Button(onClick = { openId = null; onStart(lesson.id) }, Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp)) {
                    Text("Bắt đầu")
                }
            }
        }
    }
}
