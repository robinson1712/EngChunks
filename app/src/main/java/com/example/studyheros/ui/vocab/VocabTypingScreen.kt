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
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.StudyMode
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

private class TypingSession(val words: List<ReviewItem>, val sameMeaning: Map<String, List<VocabEntry>>)

/** Gõ chữ: thấy nghĩa (mặt sau), gõ từ (mặt trước). Đúng ngay lần đầu và không dùng gợi ý mới tính là nhớ. */
@Composable
fun VocabTypingScreen(source: StudySource, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var session by remember { mutableStateOf<TypingSession?>(null) }
    // giữ khi xoay màn hình: id các từ của phiên, từ đang làm, chữ đang gõ và số lần nhầm/gợi ý của từ đó
    var ids by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var input by rememberSaveable { mutableStateOf("") }
    var mistakes by rememberSaveable { mutableIntStateOf(0) }
    var solved by rememberSaveable { mutableStateOf(false) }
    var gaveUp by rememberSaveable { mutableStateOf(false) }
    var hintLevels by rememberSaveable { mutableStateOf(emptyMap<String, Int>()) }
    val hints = HintState(hintLevels)
    var remembered by rememberSaveable { mutableIntStateOf(0) }
    val deck = source is StudySource.Deck
    val noun = if (deck) "Thẻ" else "Từ"
    LaunchedEffect(Unit) {
        val saved = ids
        val words = if (saved == null) vm.session(source, StudyMode.TYPING) else vm.items(source, saved)
        if (saved != null && words.size != saved.size) {
            val left = words.mapTo(HashSet()) { it.id }
            // thẻ đang làm đã mất: bỏ chữ đã gõ và trạng thái của nó
            if (saved.getOrNull(index) !in left) { input = ""; mistakes = 0; solved = false; gaveUp = false; hintLevels = emptyMap() }
            index = saved.take(index).count { it in left }
        }
        ids = words.map { it.id }
        session = TypingSession(words, vm.sameMeaning(source, words))
    }
    val s = session
    val done = s != null && index >= s.words.size

    fun check() {
        val e = s!!.words[index]
        val answer = e.vocab ?: VocabEntry(0, e.text, "", "", e.meaning)
        if (Vocab.isCorrect(input, answer, s.sameMeaning[e.id].orEmpty())) solved = true else mistakes++
    }

    fun next() {
        val e = s!!.words[index]
        val ok = solved && mistakes == 0 && !hints.anyUsed
        vm.review(listOf(e), ok)
        if (ok) remembered++
        index++; input = ""; mistakes = 0; solved = false; gaveUp = false; hintLevels = emptyMap()
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Gõ chữ", if (s == null) "Đang tải…" else "$noun ${minOf(index + 1, s.words.size)}/${s.words.size} · " + if (deck) "gõ mặt trước theo mặt sau" else "gõ từ tiếng Anh theo nghĩa", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (s != null && !done) {
                val e = s.words[index]
                AppProgress(index / s.words.size.toFloat())
                AppCard {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(e.meaning, style = if (e.meaning.length > 100) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            e.vocab?.pos?.takeIf { it.isNotEmpty() }?.let { Pill(it, MaterialTheme.colorScheme.primary) }
                            e.vocab?.ipa?.takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
                OutlinedTextField(
                    input, { input = it }, Modifier.fillMaxWidth(), placeholder = { Text(if (deck) "Gõ mặt trước…" else "Gõ từ tiếng Anh…") }, singleLine = true,
                    enabled = !solved && !gaveUp, isError = mistakes > 0 && !solved, shape = TileShape,
                    textStyle = MaterialTheme.typography.titleMedium,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                        disabledContainerColor = MaterialTheme.colorScheme.surface, unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) check() }),
                )
                when {
                    solved -> Feedback("✅  Chính xác: ${e.text}", Teal500)
                    gaveUp -> Feedback("Đáp án: ${e.text}", Rose500)
                    mistakes > 0 -> Feedback("Chưa đúng, thử lại (nhầm $mistakes lần)", Rose500)
                }
                if (solved || gaveUp) e.vocab?.let { SaveToNotebookButton(it, Modifier.align(Alignment.CenterHorizontally)) }
                if (!solved && !gaveUp) HintBar(e.toChunk(), hints, { hintLevels = it.levels })
            } else if (done && s!!.words.isEmpty()) {
                EmptyState("🃏", "Không còn thẻ để học")
            } else if (done) {
                EmptyState("🎉", "Hoàn thành", "Bạn nhớ $remembered/${s!!.words.size} ${noun.lowercase()} ngay lần đầu.")
            }
        }
        BottomActions {
            when {
                s == null -> {}
                done -> PrimaryButton("Xong", onBack)
                solved || gaveUp -> PrimaryButton(if (index == s.words.lastIndex) "Hoàn thành" else "$noun tiếp theo", ::next)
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
