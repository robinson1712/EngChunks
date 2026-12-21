package com.example.englishstudyapp.ui.journey

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.englishstudyapp.R
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.Question
import com.example.englishstudyapp.data.SessionResultStore
import com.example.englishstudyapp.data.SessionStore
import com.example.englishstudyapp.data.Topic
import com.example.englishstudyapp.data.UserStatsRepository
import com.example.englishstudyapp.domain.Journey
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import java.time.LocalDate

/** Một chặng núi cho mỗi chủ đề, từ chân núi lên đỉnh; màu nền đổi dần theo độ cao. */
private val STAGES = listOf(
    "Làng chân núi" to Color(0xFFD5F0DF), "Đồi cỏ" to Color(0xFFC7EBD5), "Rừng thông" to Color(0xFFBCE2D4),
    "Hồ trên núi" to Color(0xFFCBE7F6), "Vách đá" to Color(0xFFCADAEA), "Đỉnh mây" to Color(0xFFE4F2FD),
)

private sealed interface MapRow {
    val key: String
    val stage: Int

    data class Stop(override val stage: Int, val question: Question, val t: Int) : MapRow {
        override val key get() = question.id
    }

    /** Biển tên chặng, nằm trên trạm cuối của chặng; [t] là điểm đường mòn đi qua. */
    data class Sign(override val stage: Int, val topic: Topic, val t: Float) : MapRow {
        override val key get() = "sign-${topic.id}"
    }
}

/** Các hàng theo thứ tự đi (phần tử đầu nằm dưới cùng). */
private fun mapRows(): List<MapRow> {
    var t = 0
    return ContentRepository.topics().flatMapIndexed { i, topic ->
        val stops = ContentRepository.questions(topic.id).map { MapRow.Stop(i, it, t++) }
        stops + MapRow.Sign(i, topic, t - 0.5f)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyScreen(onContinue: (questionId: String) -> Unit, onSpeakNow: (questionId: String) -> Unit, onGiot: (questionId: String) -> Unit, onOpenProfile: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val today = remember { LocalDate.now(XpStreak.VN) }
    val stats = remember { UserStatsRepository.stats(context, today) }
    val due = remember { Notebook.due(CardStore(context).all(), today).size }
    val done = remember { SessionResultStore(context).all().map { it.questionId }.toSet() }
    val rows = remember { mapRows() }
    val next = remember { Journey.suggested(rows.filterIsInstance<MapRow.Stop>().map { it.question.id }, done) }
    // Mở ở trạm gợi ý: hàng ngay trước nó nằm sát đáy màn.
    val list = rememberLazyListState((rows.indexOfFirst { it.key == next } - 1).coerceAtLeast(0))
    var openId by rememberSaveable { mutableStateOf<String?>(null) }

    val streak = XpStreak.displayStreak(stats.streak, stats.lastStudy, today)
    val atRisk = if (XpStreak.atRisk(stats.lastStudy, today)) " (sắp mất!)" else ""
    val current = remember { SessionStore(context).unfinished?.let(ContentRepository::question) }

    Column(modifier.fillMaxSize()) {
        Box {
            GradientHeader("IELTS Speaking", "Chuỗi $streak ngày$atRisk · ${stats.weeklyXp} XP tuần này · $due cụm cần ôn", Modifier.padding(end = 56.dp))
            FilledIconButton(onOpenProfile, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)) {
                Icon(painterResource(R.drawable.ic_person), contentDescription = "Hồ sơ & cài đặt")
            }
        }
        if (current != null) {
            Card(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Đang học dở", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(current.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { onContinue(current.id) }) { Text("Tiếp tục") }
                }
            }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, reverseLayout = true) {
            items(rows, key = { it.key }) { row ->
                val ground = STAGES[row.stage % STAGES.size].second
                when (row) {
                    is MapRow.Stop -> MapStop(
                        t = row.t, ground = ground, done = row.question.id in done, suggested = row.question.id == next,
                        number = row.t % 4 + 1, label = "Part ${row.question.part}",
                        description = "Part ${row.question.part}: ${row.question.text}" + if (row.question.id in done) ", đã học" else "",
                    ) { openId = row.question.id }
                    is MapRow.Sign -> ContentRepository.questions(row.topic.id).let { q ->
                        MapSign(
                            t = row.t, ground = ground, emoji = row.topic.emoji,
                            caption = "Chặng ${row.stage + 1} · ${STAGES[row.stage % STAGES.size].first}",
                            title = row.topic.name, progress = "${q.count { it.id in done }}/${q.size}",
                        )
                    }
                }
            }
        }
    }

    openId?.let(ContentRepository::question)?.let { q ->
        ModalBottomSheet(onDismissRequest = { openId = null }) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp)) {
                val topic = ContentRepository.topics().first { it.id == q.topicId }
                Text("${topic.name} · Part ${q.part}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(q.text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 8.dp))
                Text(q.textVi, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { openId = null; onGiot(q.id) }, Modifier.fillMaxWidth().padding(top = 16.dp).height(52.dp)) {
                    Text("Học cùng Giọt")
                }
                OutlinedButton(onClick = { openId = null; onSpeakNow(q.id) }, Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)) {
                    Text("Nói ngay")
                }
                OutlinedButton(onClick = { openId = null; onContinue(q.id) }, Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)) {
                    Text("Học cụm trước")
                }
            }
        }
    }
}

/** Đoạn đường mòn từ vị trí [from] (đáy hàng) tới [to] (đỉnh hàng). */
private fun DrawScope.trail(from: Float, to: Float, bank: Color, water: Color) {
    val amp = minOf(size.width * 0.26f, 110.dp.toPx())
    val path = Path()
    // Vẽ lấn sang hàng bên một chút để các đoạn nối liền, không hở ở mép.
    for (i in -1..13) {
        val x = size.width / 2 + amp * Journey.sway(from + (to - from) * i / 12f)
        val y = size.height * (1 - i / 12f)
        if (i == -1) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, bank, style = Stroke(22.dp.toPx(), cap = StrokeCap.Butt))
    drawPath(path, water, style = Stroke(16.dp.toPx(), cap = StrokeCap.Butt))
}

private fun DrawScope.pine(x: Float, y: Float) {
    val w = 14.dp.toPx()
    drawLine(Color(0xFF5E7A8C), Offset(x, y), Offset(x, y + w), strokeWidth = 4.dp.toPx())
    listOf(0f to Color(0xFF5FB395), -w * 0.7f to Color(0xFF46987C)).forEach { (dy, color) ->
        drawPath(Path().apply { moveTo(x - w, y + dy); lineTo(x + w, y + dy); lineTo(x, y + dy - w * 1.5f); close() }, color)
    }
}

/** Một trạm trên bản đồ; dùng chung cho đường núi (IELTS) và dòng sông (Giao tiếp). */
@Composable
internal fun MapStop(
    t: Int, ground: Color, done: Boolean, suggested: Boolean, number: Int, label: String, description: String,
    bank: Color = Color(0xFFD2E1EE), water: Color = Color.White, onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().height(124.dp).background(ground), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            trail(t - 0.5f, t + 0.5f, bank, water)
            // Cây mọc ở phía đối diện đường mòn.
            pine(if (Journey.sway(t.toFloat()) > 0) size.width * 0.12f else size.width * 0.88f, size.height * 0.6f)
        }
        val x = 110.dp * Journey.sway(t.toFloat())
        BoxWithConstraints(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
            val shift = x.coerceIn(-maxWidth * 0.26f, maxWidth * 0.26f)
            Column(Modifier.offset(x = shift), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    onClick = onClick,
                    shape = CircleShape,
                    color = when { done -> scheme.secondary; suggested -> scheme.primary; else -> scheme.surface },
                    contentColor = when { done || suggested -> scheme.onPrimary; else -> scheme.primary },
                    shadowElevation = if (suggested) 8.dp else 2.dp,
                    modifier = Modifier.size(72.dp).semantics {
                        contentDescription = description
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(if (done) "✓" else "$number", style = MaterialTheme.typography.headlineSmall)
                    }
                }
                Surface(shape = CircleShape, color = scheme.surface, modifier = Modifier.padding(top = 4.dp)) {
                    Text(label, Modifier.padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
internal fun MapSign(
    t: Float, ground: Color, emoji: String, caption: String, title: String, progress: String,
    bank: Color = Color(0xFFD2E1EE), water: Color = Color.White,
) {
    // Vẽ đè lên hàng bên và gần kín hàng để hai đầu đường mòn khuất gọn phía sau.
    Box(Modifier.zIndex(1f).fillMaxWidth().height(112.dp).background(ground), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize().clipToBounds()) { trail(t, t, bank, water) }
        Card(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, style = MaterialTheme.typography.headlineMedium)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(caption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(title, style = MaterialTheme.typography.titleLarge)
                }
                Text(progress, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
