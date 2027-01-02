package com.example.studyheros.ui.games

import android.os.SystemClock
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.R
import com.example.studyheros.domain.HintState
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.TypingProgress
import com.example.studyheros.domain.TypingResult
import com.example.studyheros.domain.Vocab
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.components.SkipButton
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.components.appFieldColors
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import com.example.studyheros.ui.theme.readableOn
import kotlinx.coroutines.delay

/** Thời gian để đọc đáp án của từ gõ sai trước khi tự sang từ tiếp theo. */
private const val SHOW_ANSWER_MS = 2_000L

/** Từ vừa hiện chưa lâu bằng chừng này thì bỏ qua "Hiện đáp án": nút nằm đúng chỗ "Từ tiếp theo" của từ trước nên dễ bấm nhầm. */
private const val REVEAL_GUARD_MS = 600L

/*
 * MÀN: Gõ chữ (thấy nghĩa, gõ từ tiếng Anh)
 *
 * AI MỞ MÀN NÀY
 *  - "Gõ chữ" của Flash card: FlashCardTypingScreen.
 *  - "Gõ chữ" và "Ôn tập toàn diện" của tab Ôn tập: ReviewGameScreen.
 * Màn không tự lưu: báo ra ngoài qua onProgress, onAnswer, onFinish, onSkip.
 *
 * THAO TÁC TRÊN MÀN                  | CHẠY GÌ           | KẾT QUẢ
 * Gõ vào ô "Gõ từ tiếng Anh…"        | update(input)     | chưa chấm
 * Phím Done trên bàn phím            | check             | như "Kiểm tra"
 * "Kiểm tra"                         | check -> finish   | chấm, onAnswer
 * "Hiện đáp án"                      | reveal -> finish  | hiện đáp án, tính là quên
 * "Gợi ý (n/3)"                      | hints.next(...)   | hiện gợi ý (đúng nhờ gợi ý là chưa chắc)
 * "Từ tiếp theo" / "Hoàn thành"      | next              | sang từ sau; rời từ cuối thì onFinish
 * "Bỏ qua" (chỉ khi có onSkip)       | onSkip            | bỏ cả trò
 * Mũi tên quay lại                   | onBack            | rời màn
 * Gõ sai thì sau 2 giây tự gọi next.
 */
/**
 * Trò Gõ chữ dùng chung cho Flash card và Ôn tập: thấy nghĩa, gõ từ tiếng Anh, mỗi từ chỉ trả lời một lần (AC việc 85).
 * Tách từ FlashCardTypingScreen; màn này KHÔNG tự lưu, chỉ báo ra ngoài.
 * [words] không rỗng; [sameMeaning] = các từ khác cùng nghĩa của từng từ, gõ chúng cũng đúng.
 * [progress] chỉ đọc lúc dựng màn; [onProgress] nhận tiến độ mới ngay khi đổi. [onAnswer] được gọi đúng một lần cho mỗi từ, lúc chấm.
 * [onFinish] được gọi một lần, khi rời từ cuối. [step] = chữ đứng trước dòng phụ của đầu màn ("Bước 3/5"); [onSkip] null thì không có "Bỏ qua".
 */
@Composable
fun TypingGame(
    words: List<VocabEntry>,
    sameMeaning: Map<Int, List<VocabEntry>>,
    onBack: () -> Unit,
    onAnswer: (word: VocabEntry, recall: Recall) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    progress: TypingProgress = TypingProgress(),
    onProgress: (TypingProgress) -> Unit = {},
    step: String? = null,
    onSkip: (() -> Unit)? = null,
) {
    var state by remember { mutableStateOf(progress) }
    val index = state.index
    val result = state.result
    val hints = HintState(state.hints)
    val shownAt = remember(index) { SystemClock.uptimeMillis() }
    // cú bấm quá sớm sau khi sang từ mới là bấm trễ vào nút của từ trước
    fun tooSoon() = SystemClock.uptimeMillis() - shownAt <= REVEAL_GUARD_MS

    // báo ra ngay lúc đổi, không đợi vẽ lại, để xoay màn hình không chấm một từ hai lần
    fun update(next: TypingProgress) {
        state = next
        onProgress(next)
    }

    // chỉ được gọi khi từ chưa xong nên mỗi từ chỉ báo một lần
    fun finish(e: VocabEntry, to: TypingResult) {
        update(state.copy(result = to))
        to.recall(state.hintUsed)?.let { onAnswer(e, it) }
    }

    fun check() {
        val e = words.getOrNull(state.index) ?: return
        if (state.result.done) return
        finish(e, state.result.answer(Vocab.isCorrect(state.input, e, sameMeaning[e.id].orEmpty())))
    }

    fun reveal() {
        val e = words.getOrNull(state.index) ?: return
        if (state.result.done) return
        finish(e, state.result.reveal())
    }

    // bấm hai lần hoặc bấm đúng lúc tự sang: lần gọi sau gặp từ mới chưa trả lời nên bị bỏ qua
    fun next() {
        if (words.getOrNull(state.index) == null) return
        if (!state.result.done) return
        update(state.next())
        if (state.index >= words.size) onFinish()
    }

    // có index để hai từ sai liên tiếp vẫn hẹn lại
    LaunchedEffect(index, result) {
        if (result.movesOn) {
            delay(SHOW_ANSWER_MS)
            next()
        }
    }

    val e = words.getOrNull(index)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader(
            "Gõ chữ", listOfNotNull(step, "Từ ${minOf(index + 1, words.size)}/${words.size} · gõ từ tiếng Anh theo nghĩa").joinToString(" · "),
            onBack = onBack,
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (e != null) {
                AppProgress(index / words.size.toFloat())
                AppCard {
                    Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(e.meaning, style = if (e.meaning.length > 100) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                    }
                }
                OutlinedTextField(
                    // [Ô nhập] -> đổi input; phím Done -> check
                    state.input, { update(state.copy(input = it)) }, Modifier.fillMaxWidth(), placeholder = { Text("Gõ từ tiếng Anh…") }, singleLine = true,
                    enabled = !result.done, isError = result.done && result != TypingResult.RIGHT, shape = FieldShape,
                    textStyle = MaterialTheme.typography.titleMedium, colors = appFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { if (state.input.isNotBlank()) check() }),
                )
                when (result) {
                    TypingResult.RIGHT -> Feedback("Chính xác: ${e.word}", Teal500, R.drawable.sym_check_circle)
                    TypingResult.WRONG -> Feedback("Chưa đúng. Đáp án: ${e.word}", Rose500)
                    TypingResult.REVEALED -> Feedback("Đáp án: ${e.word}", Rose500)
                    TypingResult.WAITING -> {}
                }
                // [Nút "Gợi ý"] nằm trong HintBar -> đổi hints
                if (!result.done) HintBar(e.toChunk(), hints, { update(state.copy(hints = it.levels)) })
            }
        }
        BottomActions {
            when {
                e == null -> {}
                // [Nút "Từ tiếp theo" / "Hoàn thành"] -> next; hiện sau khi từ đã chấm
                result.done -> PrimaryButton(if (index == words.lastIndex) "Hoàn thành" else "Từ tiếp theo", ::next)
                else -> {
                    // [Nút "Kiểm tra"] -> check; chỉ bấm được khi đã gõ chữ
                    PrimaryButton("Kiểm tra", ::check, enabled = state.input.isNotBlank())
                    // [Nút "Hiện đáp án"] -> reveal; bỏ qua cú bấm quá sớm (REVEAL_GUARD_MS)
                    SecondaryButton("Hiện đáp án", { if (!tooSoon()) reveal() })
                    // [Nút "Bỏ qua"] -> onSkip; nằm đúng chỗ "Từ tiếp theo" nên cũng bỏ qua cú bấm quá sớm
                    onSkip?.let { skip -> SkipButton({ if (!tooSoon()) skip() }) }
                }
            }
        }
    }
}

/** Dòng báo đúng/sai nền nhạt theo [color], tự cuộn vào tầm nhìn khi hiện ra. */
@Composable
private fun Feedback(text: String, color: Color, @DrawableRes icon: Int? = null) {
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
