package com.example.studyheros.ui.vocab

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.HintState
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500

private class TypingSession(val words: List<VocabEntry>, val sameMeaning: Map<Int, List<VocabEntry>>)

/** Gõ chữ: thấy nghĩa tiếng Việt, gõ từ tiếng Anh. Đúng ngay lần đầu và không dùng gợi ý mới tính là nhớ. */
@Composable
fun VocabTypingScreen(lesson: Int?, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var session by remember { mutableStateOf<TypingSession?>(null) }
    // giữ khi xoay màn hình: id các từ của phiên, từ đang làm, chữ đang gõ và số lần nhầm/gợi ý của từ đó
    var ids by rememberSaveable { mutableStateOf<List<Int>?>(null) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var input by rememberSaveable { mutableStateOf("") }
    var mistakes by rememberSaveable { mutableIntStateOf(0) }
    var solved by rememberSaveable { mutableStateOf(false) }
    var gaveUp by rememberSaveable { mutableStateOf(false) }
    var hintLevels by rememberSaveable { mutableStateOf(emptyMap<String, Int>()) }
    val hints = HintState(hintLevels)
    var remembered by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        val words = ids?.let { vm.words(it) } ?: vm.sessionWords(lesson)
        ids = words.map { it.id }
        val byMeaning = vm.all().groupBy { it.meaning }
        session = TypingSession(words, words.associate { w -> w.id to byMeaning[w.meaning].orEmpty().filter { it.id != w.id } })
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
        vm.review(listOf(e.id), ok)
        if (ok) remembered++
        index++; input = ""; mistakes = 0; solved = false; gaveUp = false; hintLevels = emptyMap()
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Gõ chữ", if (s == null) "Đang tải…" else "Từ ${minOf(index + 1, s.words.size)}/${s.words.size} · gõ từ tiếng Anh theo nghĩa", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (s != null && !done) {
                val e = s.words[index]
                AppProgress(index / s.words.size.toFloat())
                AppCard {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(e.meaning, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (e.pos.isNotEmpty()) Pill(e.pos, MaterialTheme.colorScheme.primary)
                            if (e.ipa.isNotEmpty()) Text(e.ipa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    input, { input = it }, Modifier.fillMaxWidth(), placeholder = { Text("Gõ từ tiếng Anh…") }, singleLine = true,
                    enabled = !solved && !gaveUp, isError = mistakes > 0 && !solved, shape = TileShape,
                    textStyle = MaterialTheme.typography.titleMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                        disabledContainerColor = MaterialTheme.colorScheme.surface, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) check() }),
                )
                when {
                    solved -> Feedback("✅  Chính xác: ${e.word}", Teal500)
                    gaveUp -> Feedback("Đáp án: ${e.word}", Rose500)
                    mistakes > 0 -> Feedback("Chưa đúng, thử lại (nhầm $mistakes lần)", Rose500)
                }
                if (solved || gaveUp) SaveToNotebookButton(e, Modifier.align(Alignment.CenterHorizontally))
                if (!solved && !gaveUp) HintBar(Chunk(e.id.toString(), "vocab", e.word, e.meaning, e.ipa.ifEmpty { e.word }), hints, { hintLevels = it.levels })
            } else if (done) {
                EmptyState("🎉", "Hoàn thành", "Bạn nhớ $remembered/${s!!.words.size} từ ngay lần đầu.")
            }
        }
        BottomActions {
            when {
                s == null -> {}
                done -> PrimaryButton("Xong", onBack)
                solved || gaveUp -> PrimaryButton(if (index == s.words.lastIndex) "Hoàn thành" else "Từ tiếp theo", ::next)
                else -> {
                    PrimaryButton("Kiểm tra", ::check, enabled = input.isNotBlank())
                    SecondaryButton("Hiện đáp án", { gaveUp = true; mistakes++ })
                }
            }
        }
    }
}

/** Dòng báo đúng/sai nền nhạt theo [color]. */
@Composable
private fun Feedback(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text, Modifier.fillMaxWidth().clip(TileShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 16.dp, vertical = 12.dp),
        color = color, fontWeight = FontWeight.Bold,
    )
}
