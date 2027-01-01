package com.example.studyheros.ui.vocab

import android.os.SystemClock
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.HintState
import com.example.studyheros.domain.TypingResult
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.delay
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.compositeOver
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.appFieldColors
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.readableOn

private class TypingSession(val words: List<VocabEntry>, val sameMeaning: Map<Int, List<VocabEntry>>)

/** Thời gian để đọc đáp án của từ gõ sai trước khi tự sang từ tiếp theo. */
private const val SHOW_ANSWER_MS = 2_000L

/** Từ vừa hiện chưa lâu bằng chừng này thì bỏ qua "Hiện đáp án": nút nằm đúng chỗ "Từ tiếp theo" của từ trước nên dễ bấm nhầm. */
private const val REVEAL_GUARD_MS = 600L

/*
 * MÀN: Gõ chữ (thấy nghĩa, gõ từ tiếng Anh)
 *
 * AI MỞ MÀN NÀY
 *  - Nút "Gõ chữ" ở màn bộ từ: AppRoot (Screen.VocabTyping).
 * Lấy từ qua FlashCardViewModel.session và sameMeaning; ghi lịch ôn từng từ qua FlashCardViewModel.review -> bảng vocab_progress.
 *
 * THAO TÁC TRÊN MÀN                  | CHẠY GÌ           | KẾT QUẢ
 * Gõ vào ô "Gõ từ tiếng Anh…"        | input = it        | chưa chấm
 * Phím Done trên bàn phím            | check             | như "Kiểm tra"
 * "Kiểm tra"                         | check -> finish   | chấm, ghi lịch ôn
 * "Hiện đáp án"                      | reveal -> finish  | hiện đáp án, tính là quên
 * "Gợi ý (n/3)"                      | hints.next(...)   | hiện gợi ý (đúng nhờ gợi ý là chưa chắc)
 * "Từ tiếp theo" / "Hoàn thành"      | next              | sang từ sau hoặc trang tổng kết
 * "Xong"                             | onBack            | về màn bộ từ
 * Mũi tên quay lại                   | onBack            | về màn bộ từ
 * Gõ sai thì sau 2 giây tự gọi next.
 */
/**
 * Gõ chữ: thấy nghĩa, gõ từ tiếng Anh, mỗi từ chỉ trả lời một lần. Đúng và không dùng gợi ý mới tính là nhớ.
 * Lịch ôn ghi ngay lúc kiểm tra hoặc hiện đáp án, không đợi sang từ sau, để thoát giữa chừng không mất lần sai.
 */
@Composable
fun FlashCardTypingScreen(deck: FlashDeck, skipped: Set<Int>, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var session by remember { mutableStateOf<TypingSession?>(null) }
    // giữ khi xoay màn hình: id các từ của phiên, từ đang làm, chữ đang gõ và kết quả/gợi ý của từ đó
    var ids by rememberSaveable { mutableStateOf<List<Int>?>(null) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var input by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf(TypingResult.WAITING) }
    var hintLevels by rememberSaveable { mutableStateOf(emptyMap<String, Int>()) }
    val hints = HintState(hintLevels)
    var remembered by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        val saved = ids
        val words = if (saved == null) vm.session(deck, skipped) else vm.words(saved)
        if (saved != null && words.size != saved.size) {
            val left = words.mapTo(HashSet()) { it.id }
            // từ đang làm đã mất: bỏ chữ đã gõ và trạng thái của nó
            if (saved.getOrNull(index) !in left) { input = ""; result = TypingResult.WAITING; hintLevels = emptyMap() }
            index = saved.take(index).count { it in left }
        }
        ids = words.map { it.id }
        session = TypingSession(words, vm.sameMeaning(words))
    }
    val s = session
    val done = s != null && index >= s.words.size
    val shownAt = remember(index) { SystemClock.uptimeMillis() }

    // chỉ được gọi khi từ chưa xong, và kết quả được giữ khi xoay màn hình, nên mỗi từ chỉ ghi một lần
    fun finish(e: VocabEntry, to: TypingResult) {
        result = to
        to.recall(hints.anyUsed)?.let { vm.review(listOf(e), it) }
    }

    fun check() {
        val e = s?.words?.getOrNull(index) ?: return
        if (result.done) return
        finish(e, result.answer(Vocab.isCorrect(input, e, s.sameMeaning[e.id].orEmpty())))
    }

    fun reveal() {
        val e = s?.words?.getOrNull(index) ?: return
        if (result.done) return
        finish(e, result.reveal())
    }

    // bấm hai lần hoặc bấm đúng lúc tự sang: lần gọi sau gặp từ mới chưa trả lời nên bị bỏ qua
    fun next() {
        if (s?.words?.getOrNull(index) == null) return
        if (!result.done) return
        if (result.remembered(hints.anyUsed)) remembered++
        index++; input = ""; result = TypingResult.WAITING; hintLevels = emptyMap()
    }

    // khoá có s vì sau khi xoay màn hình phiên được nạp lại, có index để hai từ sai liên tiếp vẫn hẹn lại
    LaunchedEffect(s, index, result) {
        if (s != null && result.movesOn) {
            delay(SHOW_ANSWER_MS)
            next()
        }
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader("Gõ chữ", if (s == null) "Đang tải…" else "Từ ${minOf(index + 1, s.words.size)}/${s.words.size} · gõ từ tiếng Anh theo nghĩa", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (s != null && !done) {
                val e = s.words[index]
                AppProgress(index / s.words.size.toFloat())
                AppCard {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(e.meaning, style = if (e.meaning.length > 100) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    }
                }
                OutlinedTextField(
                    // [Ô nhập] -> đổi input; phím Done -> check
                    input, { input = it }, Modifier.fillMaxWidth(), placeholder = { Text("Gõ từ tiếng Anh…") }, singleLine = true,
                    enabled = !result.done, isError = result.done && result != TypingResult.RIGHT, shape = FieldShape,
                    textStyle = MaterialTheme.typography.titleMedium, colors = appFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (input.isNotBlank()) check() }),
                )
                when (result) {
                    TypingResult.RIGHT -> Feedback("Chính xác: ${e.word}", Teal500, R.drawable.sym_check_circle)
                    TypingResult.WRONG -> Feedback("Chưa đúng. Đáp án: ${e.word}", Rose500)
                    TypingResult.REVEALED -> Feedback("Đáp án: ${e.word}", Rose500)
                    TypingResult.WAITING -> {}
                }
                // [Nút "Gợi ý"] nằm trong HintBar -> đổi hintLevels
                if (!result.done) HintBar(e.toChunk(), hints, { hintLevels = it.levels })
            } else if (done && s!!.words.isEmpty()) {
                EmptyState(R.drawable.sym_style, "Không còn từ để học")
            } else if (done) {
                EmptyState(R.drawable.sym_celebration, "Hoàn thành", "Bạn nhớ $remembered/${s!!.words.size} từ.", tint = Amber500)
            }
        }
        BottomActions {
            when {
                s == null -> {}
                // [Nút "Xong"] -> onBack
                done -> PrimaryButton("Xong", onBack)
                // [Nút "Từ tiếp theo" / "Hoàn thành"] -> next; hiện sau khi từ đã chấm
                result.done -> PrimaryButton(if (index == s.words.lastIndex) "Hoàn thành" else "Từ tiếp theo", ::next)
                else -> {
                    // [Nút "Kiểm tra"] -> check; chỉ bấm được khi đã gõ chữ
                    PrimaryButton("Kiểm tra", ::check, enabled = input.isNotBlank())
                    // [Nút "Hiện đáp án"] -> reveal; bỏ qua cú bấm quá sớm (REVEAL_GUARD_MS)
                    SecondaryButton("Hiện đáp án", { if (SystemClock.uptimeMillis() - shownAt > REVEAL_GUARD_MS) reveal() })
                }
            }
        }
    }
}

/** Dòng báo đúng/sai nền nhạt theo [color], tự cuộn vào tầm nhìn khi hiện ra. */
@Composable
private fun Feedback(text: String, color: androidx.compose.ui.graphics.Color, @DrawableRes icon: Int? = null) {
    // màn hình ngang: đáp án nằm dưới mép màn hình mà từ gõ sai thì tự sang sau 2 giây, nên phải cuộn tới ngay
    val view = remember { BringIntoViewRequester() }
    LaunchedEffect(text) { view.bringIntoView() }
    val fill = color.copy(alpha = 0.12f).compositeOver(MaterialTheme.colorScheme.surface)
    val ink = color.readableOn(fill)
    Row(
        Modifier.fillMaxWidth().bringIntoViewRequester(view).clip(TileShape).background(fill).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon?.let { AppIcon(it, size = 20.dp, tint = ink) }
        Text(text, color = ink, fontWeight = FontWeight.Bold)
    }
}
