package com.example.englishstudyapp.ui.drill

import com.example.englishstudyapp.ui.common.GiotMood
import com.example.englishstudyapp.ui.common.GiotMascot
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.Chunk
import com.example.englishstudyapp.data.TalkLesson
import com.example.englishstudyapp.domain.Drill
import com.example.englishstudyapp.domain.Exercise
import com.example.englishstudyapp.domain.Pick
import com.example.englishstudyapp.ui.common.rememberSpeaker
import com.example.englishstudyapp.ui.components.GradientHeader
import com.example.englishstudyapp.ui.theme.Success
import com.example.englishstudyapp.ui.theme.SuccessSoft
import com.example.englishstudyapp.ui.theme.Warning
import com.example.englishstudyapp.ui.theme.WarningSoft

private data class Verdict(val good: Boolean, val title: String, val lines: List<String>)

/**
 * Luyện cụm: mỗi màn một bài, một nút chính ở đáy. Làm sai không bị phạt, câu đó quay lại ở cuối.
 * [onDone] nhận id các cụm đã làm sai ít nhất một lần.
 * [reply]: bài giao tiếp kết thúc bằng việc đáp lại một người bạn thay vì đặt câu tự do.
 */
@Composable
fun DrillScreen(chunks: List<Chunk>, pool: List<Chunk>, onBack: () -> Unit, onDone: (missed: Set<String>) -> Unit, modifier: Modifier = Modifier, reply: TalkLesson? = null) {
    var run by remember { mutableStateOf(Drill.build(chunks, pool)) }
    var index by remember { mutableStateOf(0) }
    var missed by remember { mutableStateOf(emptySet<String>()) }
    val speak = rememberSpeaker()
    val exercise = run[index]

    // Trạng thái của riêng bài đang làm, đặt lại khi sang bài khác.
    var picked by remember(index) { mutableStateOf<String?>(null) }
    var placed by remember(index) { mutableStateOf(emptyList<Int>()) }
    var text by remember(index) { mutableStateOf("") }
    var writeWith by remember(index) { mutableStateOf(0) }
    var verdict by remember(index) { mutableStateOf<Verdict?>(null) }

    fun next() {
        if (index + 1 >= run.size) onDone(missed) else index++
    }

    fun judge(item: Chunk, good: Boolean, again: Boolean, right: List<String>, wrong: List<String>) {
        if (!good) {
            run = Drill.withRetry(run, index)
            missed = missed + item.id
        }
        verdict = if (good) Verdict(true, if (again) "Nhớ ra rồi!" else "Chính xác!", right)
        else Verdict(false, "Chưa đúng, không sao", wrong + "Câu này sẽ quay lại ở cuối để bạn thử lần nữa.")
    }

    fun check() {
        when (val e = exercise) {
            is Exercise.Choose -> {
                val good = picked == e.answer
                val item = e.item
                when (e.pick) {
                    Pick.MEANING, Pick.LISTEN -> judge(item, good, e.again, listOf("${item.text}: ${item.meaning}"), listOf("Đáp án: ${item.text} (${item.meaning})"))
                    // Luôn nghe lại câu đúng, dù chọn gì.
                    Pick.PHRASE -> { speak(item.example); judge(item, good, e.again, listOf(item.example), listOf("Đáp án: ${item.text}", item.example)) }
                    Pick.WORD -> { speak(item.text); listOf("Cả cụm: ${item.text}", item.meaning).let { judge(item, good, e.again, it, it) } }
                }
            }
            is Exercise.Order -> {
                val good = Drill.sameWords(placed.map { e.tiles[it] }, e.answer)
                if (good) speak(e.item.example)
                judge(e.item, good, e.again, listOf(e.item.example), listOf("Câu đúng: ${e.item.example}"))
            }
            is Exercise.Write -> {
                val used = Drill.ownSentence(text, e.items)
                verdict = if (used != null) Verdict(true, "Câu của chính bạn!", listOf("Bạn đã dùng “${used.text}”.", "So với câu mẫu: ${used.example}"))
                else Verdict(false, "Gần được rồi", listOf("Viết một câu ít nhất 4 từ có cụm “${e.items[writeWith].text}” nhé."))
            }
            else -> Unit
        }
    }

    LaunchedEffect(index) {
        val e = run[index]
        if (e is Exercise.Choose && e.pick == Pick.LISTEN) speak(e.item.text)
        if (e is Exercise.Write) reply?.let { speak(it.line) }
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        GradientHeader("Luyện cụm", title(exercise), onBack = onBack)
        LinearProgressIndicator(
            progress = { (index + if (verdict != null) 1 else 0) / run.size.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        key(index) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (val e = exercise) {
                    is Exercise.Intro -> Intro(e.item, speak)
                    is Exercise.Choose -> {
                        when (e.pick) {
                            Pick.MEANING -> Question(e.item.meaning)
                            Pick.LISTEN -> OutlinedButton({ speak(e.item.text) }, Modifier.fillMaxWidth().heightIn(min = 72.dp)) { Text("🔊 Nghe lại") }
                            else -> Question(e.sentence.replace("____", picked ?: "______"))
                        }
                        e.options.forEach { option ->
                            Option(
                                option,
                                state = when {
                                    verdict != null && option == e.answer -> OptionState.RIGHT
                                    verdict != null && option == picked -> OptionState.WRONG
                                    option == picked -> OptionState.SELECTED
                                    else -> OptionState.IDLE
                                },
                                enabled = verdict == null,
                            ) { picked = option }
                        }
                    }
                    is Exercise.Match -> Match(e) { verdict = Verdict(true, "Ghép đúng hết!", emptyList()) }
                    is Exercise.Order -> {
                        Text("${e.item.text}: ${e.item.meaning}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Tiles(e.tiles, placed, enabled = verdict == null) { placed = it }
                    }
                    is Exercise.Write -> {
                        if (reply != null) {
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(reply.situation, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("“${reply.line}”", style = MaterialTheme.typography.titleLarge)
                                    TextButton({ speak(reply.line) }) { Text("🔊 Nghe") }
                                }
                            }
                        }
                        Question(if (reply != null) "Trả lời bằng một cụm vừa học" else "Đặt một câu về chính bạn")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            e.items.forEachIndexed { i, c -> FilterChip(selected = i == writeWith, onClick = { writeWith = i }, label = { Text(c.text) }) }
                        }
                        Text("${e.items[writeWith].meaning}. Câu ngắn cũng được.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            text, { text = it }, Modifier.fillMaxWidth(), enabled = verdict == null, minLines = 3,
                            placeholder = { Text((if (reply != null) "…" else "I…") + " ${e.items[writeWith].text}…") },
                        )
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val result = verdict
            if (result != null) Banner(result)
            val main = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            when {
                exercise is Exercise.Intro -> Button(::next, main) { Text("Tiếp tục") }
                result != null && exercise is Exercise.Write && !result.good -> {
                    Button({ verdict = null }, main) { Text("Sửa lại câu") }
                    TextButton(::next, Modifier.fillMaxWidth()) { Text("Bỏ qua") }
                }
                result != null -> Button(::next, main) { Text(if (index + 1 >= run.size) "Hoàn thành" else "Tiếp tục") }
                exercise is Exercise.Match -> Unit
                else -> {
                    val ready = when (exercise) {
                        is Exercise.Order -> placed.isNotEmpty()
                        is Exercise.Write -> text.isNotBlank()
                        else -> picked != null
                    }
                    Button(::check, main, enabled = ready) { Text("Kiểm tra") }
                    if (exercise is Exercise.Choose && exercise.pick == Pick.LISTEN) TextButton(::next, Modifier.fillMaxWidth()) { Text("Không nghe được lúc này") }
                    if (exercise is Exercise.Write) TextButton(::next, Modifier.fillMaxWidth()) { Text("Bỏ qua") }
                }
            }
        }
    }
}

private fun title(e: Exercise) = when (e) {
    is Exercise.Intro -> "Cụm mới"
    is Exercise.Choose -> when (e.pick) {
        Pick.MEANING -> "Cụm nào có nghĩa là"
        Pick.LISTEN -> "Nghe và chọn cụm bạn nghe được"
        Pick.PHRASE -> "Chọn cụm hợp với chỗ trống"
        Pick.WORD -> "Điền từ còn thiếu trong cụm"
    } + if (e.again) " · thử lại" else ""
    is Exercise.Match -> "Ghép cụm với nghĩa của nó"
    is Exercise.Order -> "Xếp thành câu đúng" + if (e.again) " · thử lại" else ""
    is Exercise.Write -> "Đến lượt bạn"
}

@Composable
private fun Question(text: String) = Card(Modifier.fillMaxWidth()) {
    Text(text, Modifier.padding(20.dp), style = MaterialTheme.typography.titleLarge)
}

@Composable
private fun ColumnScope.Intro(item: Chunk, speak: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.text, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(item.meaning, style = MaterialTheme.typography.bodyLarge)
            TextButton({ speak(item.text) }) { Text("🔊 Nghe cụm") }
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Ví dụ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(item.example, style = MaterialTheme.typography.titleMedium)
            TextButton({ speak(item.example) }) { Text("🔊 Nghe câu") }
        }
    }
    Text("Nghe, đọc to một lần rồi bấm Tiếp tục. Ngay sau đây bạn sẽ thử nhớ lại cụm này.", color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private enum class OptionState { IDLE, SELECTED, RIGHT, WRONG }

@Composable
private fun Option(label: String, state: OptionState, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val (background, border) = when (state) {
        OptionState.IDLE -> scheme.surface to scheme.outlineVariant
        OptionState.SELECTED -> scheme.primaryContainer to scheme.primary
        OptionState.RIGHT -> SuccessSoft to Success
        OptionState.WRONG -> WarningSoft to Warning
    }
    // Không chỉ dựa vào màu: thêm dấu đúng/sai.
    val mark = when (state) { OptionState.RIGHT -> "  ✓"; OptionState.WRONG -> "  ✗"; else -> "" }
    Card(
        onClick = onClick,
        enabled = enabled,
        border = BorderStroke(2.dp, border),
        colors = CardDefaults.cardColors(containerColor = background, disabledContainerColor = background, contentColor = scheme.onSurface, disabledContentColor = scheme.onSurface),
        modifier = modifier.fillMaxWidth().semantics { role = Role.RadioButton; selected = state == OptionState.SELECTED },
    ) {
        Text(label + mark, Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(16.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
    }
}

/** Chạm một cụm rồi một nghĩa (thứ tự nào cũng được); đúng thì chuyển xanh. */
@Composable
private fun Match(e: Exercise.Match, onDone: () -> Unit) {
    var done by remember { mutableStateOf(emptySet<String>()) }
    var phrase by remember { mutableStateOf<String?>(null) }
    var meaning by remember { mutableStateOf<String?>(null) }
    var wrong by remember { mutableStateOf(false) }

    fun attempt() {
        val p = phrase ?: return
        val m = meaning ?: return
        val hit = e.pairs.find { it.text == p && it.meaning == m }
        wrong = hit == null
        phrase = null
        meaning = null
        if (hit != null) {
            done = done + hit.id
            if (done.size == e.pairs.size) onDone()
        }
    }

    fun state(solved: Boolean, chosen: Boolean) = when { solved -> OptionState.RIGHT; chosen -> OptionState.SELECTED; else -> OptionState.IDLE }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            e.pairs.forEach { c ->
                Option(c.text, state(c.id in done, phrase == c.text), enabled = c.id !in done) { phrase = c.text; attempt() }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            e.meanings.forEach { m ->
                val solved = e.pairs.any { it.meaning == m && it.id in done }
                Option(m, state(solved, meaning == m), enabled = !solved) { meaning = m; attempt() }
            }
        }
    }
    if (wrong) Text("Chưa khớp, thử cặp khác nhé.", color = Warning)
}

/** Chạm mảnh để đưa lên câu, chạm lại trên câu để trả về. */
@Composable
private fun Tiles(tiles: List<String>, placed: List<Int>, enabled: Boolean, onChange: (List<Int>) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        FlowRow(Modifier.fillMaxWidth().heightIn(min = 112.dp).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            placed.forEach { i -> Button({ onChange(placed - i) }, enabled = enabled) { Text(tiles[i]) } }
        }
    }
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        tiles.forEachIndexed { i, word ->
            OutlinedButton({ onChange(placed + i) }, enabled = enabled && i !in placed) {
                Text(word, color = if (i in placed) Color.Transparent else Color.Unspecified)
            }
        }
    }
}

@Composable
private fun Banner(v: Verdict) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (v.good) SuccessSoft else WarningSoft, contentColor = if (v.good) Success else Warning),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GiotMascot(mood = if (v.good) GiotMood.HAPPY else GiotMood.THINK, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(v.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                v.lines.forEach { Text(it) }
            }
        }
    }
}
