package com.example.englishstudyapp.ui.giot

import java.time.LocalDate
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.domain.RepeatResult
import com.example.englishstudyapp.data.ReviewLog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.mutableStateMapOf
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.GiotLesson
import com.example.englishstudyapp.data.GiotRepository
import com.example.englishstudyapp.data.Question
import com.example.englishstudyapp.domain.GiotPicks
import com.example.englishstudyapp.ui.common.GiotMascot
import com.example.englishstudyapp.ui.common.GiotMood
import com.example.englishstudyapp.ui.components.GradientHeader

private enum class Step { START, IDEAS, REPEAT, SAMPLES, SAMPLE, SAMPLE_DONE }

/** Từ khoá của các ý đã chọn, để nhắc ở màn trả lời cả câu hỏi. */
fun giotKeywords(questionId: String, picks: List<String>): List<String> {
    val options = GiotRepository.lesson(questionId)?.ideas?.flatMap { it.options }?.associateBy { it.id }.orEmpty()
    return GiotPicks.keywords(picks.mapNotNull { options[it]?.keywords })
}

/**
 * "Học cùng Giọt": Giọt hỏi, người học chạm chọn ý, nghe rồi nhắc câu chứa cụm, sau đó trả lời cả câu hỏi.
 * [initialPicks] khác rỗng khi quay lại từ màn trả lời.
 */
@Composable
fun GiotScreen(question: Question, initialPicks: List<String>, onBack: () -> Unit, onAnswer: (picks: List<String>) -> Unit, modifier: Modifier = Modifier) {
    val lesson = remember(question.id) { GiotRepository.lesson(question.id)!! }
    val chunks = remember(question.id) { ContentRepository.chunks(question) }
    var step by rememberSaveable { mutableStateOf(if (initialPicks.isEmpty()) Step.START else Step.IDEAS) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    var ideaId by rememberSaveable { mutableStateOf<String?>(null) }
    var sentence by rememberSaveable { mutableStateOf("") }
    var picks by rememberSaveable { mutableStateOf(initialPicks.joinToString(",")) }
    val picked = picks.split(',').filter { it.isNotEmpty() }
    val idea = lesson.ideas.firstOrNull { it.id == ideaId }
    val context = LocalContext.current
    var sampleId by rememberSaveable { mutableStateOf<String?>(null) }
    var line by rememberSaveable { mutableIntStateOf(0) }
    val sample = lesson.samples.firstOrNull { it.id == sampleId }
    // Lần nhắc tốt nhất của từng câu trong bài mẫu đang luyện.
    val tries = remember { mutableStateMapOf<Int, RepeatResult>() }

    fun nextLine(count: Int) {
        if (line + 1 < count) { line++; return }
        // Lượt chỉ nhắc mẫu vẫn giữ chuỗi ngày học nhưng không đánh dấu xong trạm.
        if (tries.isNotEmpty()) ReviewLog(context).add(LocalDate.now(XpStreak.VN), tries.size)
        step = Step.SAMPLE_DONE
    }

    fun back() {
        when {
            step == Step.REPEAT -> step = Step.IDEAS
            step == Step.IDEAS && ideaId != null -> ideaId = null
            step == Step.IDEAS || step == Step.SAMPLES || step == Step.SAMPLE_DONE -> step = Step.START
            step == Step.SAMPLE -> step = Step.SAMPLES
            else -> onBack()
        }
    }
    BackHandler(onBack = ::back)

    fun say(text: String) {
        sentence = text
        ideaId = null
        step = Step.REPEAT
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Học cùng Giọt", question.text, onBack = ::back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (step) {
                Step.START -> {
                    Bubble(lesson.ask)
                    BigChoice("💡 Gợi ý cho mình", "Chạm chọn ý, có ngay một câu để nói") { step = Step.IDEAS }
                    BigChoice("🎧 Nghe một bài mẫu", "Nghe một câu rồi nhắc lại ngay") { step = Step.SAMPLES }
                }
                Step.IDEAS -> if (idea == null) {
                    Bubble(lesson.ask)
                    GiotPicks.page(lesson.ideas, page).forEach { item ->
                        Chip(item.vi, checked = item.options.any { it.id in picked }) { ideaId = item.id }
                    }
                    TextButton(onClick = { page++ }) { Text("🔄 Đổi gợi ý") }
                } else {
                    Bubble(idea.ask, GiotMood.HAPPY)
                    idea.options.forEach { option ->
                        Chip(option.vi, checked = option.id in picked) {
                            if (option.id !in picked) picks = (picked + option.id).joinToString(",")
                            say(option.en)
                        }
                    }
                    TextButton(onClick = { say(idea.en) }) { Text("Dùng ý này luôn →") }
                }
                Step.REPEAT -> {
                    Text(
                        if (picked.isEmpty()) "Chưa lưu ý nào vào khay từ khoá" else "Bạn đã có ${picked.size} ý",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RepeatCard(sentence, chunks)
                }
                Step.SAMPLES -> {
                    Text("Chọn một bài mẫu để nghe và nhắc lại", style = MaterialTheme.typography.titleMedium)
                    lesson.samples.forEach { s ->
                        BigChoice(s.title, "${s.sentences.size} câu") {
                            sampleId = s.id
                            line = 0
                            tries.clear()
                            step = Step.SAMPLE
                        }
                    }
                }
                Step.SAMPLE -> sample?.let { s ->
                    Text("Câu ${line + 1}/${s.sentences.size} · ${s.title}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    RepeatCard(s.sentences[line], chunks) { r ->
                        if (tries[line]?.complete != true) tries[line] = r
                    }
                }
                Step.SAMPLE_DONE -> sample?.let { s ->
                    Bubble("Bạn nhắc trọn ${tries.values.count { it.complete }}/${s.sentences.size} câu", GiotMood.HAPPY)
                    s.sentences.indices.filter { tries[it]?.complete != true }.forEach {
                        val missing = tries[it]?.missing
                        Text(if (missing == null) "Câu ${it + 1}: chưa nhắc" else "Câu ${it + 1}: còn thiếu $missing", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (step == Step.SAMPLE || step == Step.SAMPLE_DONE) sample?.let { s ->
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
                val main = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                if (step == Step.SAMPLE) Button(onClick = { nextLine(s.sentences.size) }, main) { Text(if (line + 1 < s.sentences.size) "Câu tiếp" else "Xem kết quả") }
                else {
                    Button(onClick = onBack, main) { Text("Xong") }
                    TextButton(onClick = { step = Step.START }, Modifier.fillMaxWidth()) { Text("Thử trả lời bằng ý của mình") }
                }
            }
        }
        if (step == Step.REPEAT || (step == Step.IDEAS && picked.isNotEmpty())) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
                Button(onClick = { onAnswer(picked) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Trả lời cả câu hỏi") }
                if (step == Step.REPEAT) TextButton(onClick = { step = Step.IDEAS }, Modifier.fillMaxWidth()) { Text("Thêm ý") }
            }
        }
    }
}

/** Giọt kèm lời thoại. */
@Composable
internal fun Bubble(text: String, mood: GiotMood = GiotMood.IDLE) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GiotMascot(mood = mood, size = 56.dp)
        Card(Modifier.weight(1f)) {
            Text(text, Modifier.padding(14.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun BigChoice(title: String, line: String, content: @Composable ColumnScope.() -> Unit = {}, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(line, color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

@Composable
private fun Chip(label: String, checked: Boolean, onClick: () -> Unit) {
    val shape = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    if (checked) FilledTonalButton(onClick, shape) { Text("$label  ✓") }
    else OutlinedButton(onClick, shape) { Text(label) }
}
