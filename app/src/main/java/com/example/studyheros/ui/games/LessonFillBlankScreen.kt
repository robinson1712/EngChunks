package com.example.studyheros.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.FillBlankState
import com.example.studyheros.domain.HintState
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.domain.Recall
import com.example.studyheros.ui.common.rememberSpeaker
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.ChoiceTile
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SkipButton
import com.example.studyheros.ui.components.TileState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.delay
import com.example.studyheros.ui.theme.readableOn

/*
 * MÀN: Điền cụm còn thiếu (trò 2: chọn cụm hợp với câu bị khuyết)
 *
 * AI MỞ MÀN NÀY
 *  - Xong hoặc bỏ qua trò Nối cụm: AppRoot (Screen.FillBlank).
 *  - Mũi tên quay lại ở màn Ghép câu, hoặc mở lại lượt đang dở: AppRoot.
 *  - Lượt "Ôn tập toàn diện": ReviewGameScreen (truyền thêm [options], [step]; kết quả do ReviewGameViewModel ghi).
 * Cụm và tiến độ đã lưu do AppRoot truyền vào. Màn không tự lưu, chỉ báo ra ngoài (onProgress, onAnswer, onFinish, onSkip);
 * AppRoot giao cho LessonViewModel -> SessionStore -> bảng lesson_session.
 *
 * THAO TÁC TRÊN MÀN                  | CHẠY GÌ                    | KẾT QUẢ
 * Ô đáp án                           | state.pick, onAnswer       | đúng: ô xanh, đọc cụm; sai: ô đỏ 0,5 giây, tính 1 lỗi
 * Nút loa trên ô đúng                | speak                      | nghe lại cụm
 * "Câu tiếp theo"                    | state.next                 | sang câu kế
 * "Gợi ý (n/3)"                      | hints.next                 | hiện gợi ý
 * "Bỏ qua"                           | onSkip                     | sang Ghép câu, trò này không có điểm
 * "Tiếp tục" hoặc "Sang bài tiếp theo" (cửa sổ điểm) | onFinish   | ghi điểm, sang Ghép câu
 * Mũi tên quay lại                   | onBack                     | về Nối cụm
 */

/**
 * Trò 2: điền cụm còn thiếu vào câu ví dụ. [onFinish] nhận (không nhầm và không dùng gợi ý, điểm bài).
 * Sai tổng cộng [LessonScore.MAX_MISTAKES] lần là trượt bài. Xong hoặc trượt thì hiện cửa sổ điểm.
 */
@Composable
fun LessonFillBlankScreen(
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onFinish: (clean: Boolean, score: Int) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    /** Tiến độ đã lưu để mở lại đúng câu đang làm; [onProgress] nhận tiến độ mới sau mỗi lần chọn. */
    progress: GameProgress = GameProgress(),
    onProgress: ((GameProgress) -> Unit)? = null,
    /** Gọi ngay mỗi lần chọn đáp án với id cụm đang hỏi và kết quả. */
    onAnswer: ((chunkId: String, recall: Recall) -> Unit)? = null,
    /** Các cụm làm đáp án khi hỏi một cụm; Ôn tập thêm cụm đệm vào đây mà không hỏi chúng. */
    options: (Chunk) -> List<Chunk> = { chunks },
    /** Chữ đứng trước dòng phụ của đầu màn ("Bước 2/5"). */
    step: String? = null,
) {
    var state by remember { mutableStateOf(FillBlankState(chunks, progress.index.coerceIn(0, chunks.lastIndex), progress.mistakes, progress.solved)) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var hints by remember { mutableStateOf(HintState(progress.hints)) }
    val speak = rememberSpeaker()
    LaunchedEffect(state, hints) { onProgress?.invoke(GameProgress(index = state.index, mistakes = state.mistakes, solved = state.solved, hints = hints.levels)) }
    LaunchedEffect(wrong) { if (wrong != null) { delay(500); wrong = null } }
    val failed = LessonScore.failed(state.mistakes)
    val last = state.index == chunks.lastIndex
    val showScore = rememberShowScore(failed || (state.solved && last))
    // [Nút trong cửa sổ điểm: "Tiếp tục" hoặc "Sang bài tiếp theo"] -> onFinish
    if (showScore) ScoreDialog("Điền cụm còn thiếu", state.mistakes) {
        onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.mistakes))
    }
    val choices = remember(state.index) { options(state.current).shuffled(java.util.Random(state.index.toLong() + 7)) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader(
            "Điền cụm còn thiếu", listOfNotNull(step, "Câu ${minOf(state.index + 1, chunks.size)}/${chunks.size} · chọn cụm hợp với câu").joinToString(" · "),
            onBack = onBack,
        )
        AppProgress(state.index / chunks.size.toFloat(), Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AppCard(
                border = if (state.solved) BorderStroke(2.dp, Teal500) else null,
                container = if (state.solved) Teal500.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (state.solved) state.current.example else state.sentence,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                        color = if (state.solved) Teal500.readableOn(MaterialTheme.colorScheme.surface) else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(state.current.exampleVi.ifBlank { state.current.meaning }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Chọn đáp án", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            choices.forEach { o ->
                val tile = when {
                    wrong == o.id -> TileState.Wrong
                    state.solved && o.id == state.current.id -> TileState.Correct
                    else -> TileState.Idle
                }
                // [Ô đáp án] -> state.pick; [Nút loa trên ô đúng] -> speak
                ChoiceTile(o.text, tile, onClick = {
                    // điền đúng thì đọc to cụm vừa chọn; nút loa trên ô để nghe lại
                    if (o.id == state.current.id) speak(o.text) else wrong = o.id
                    val asked = state.current.id
                    onAnswer?.invoke(asked, Recall.of(correct = o.id == asked, hintUsed = hints.level(asked) > 0))
                    state = state.pick(o.id)
                }, Modifier.fillMaxWidth(), enabled = !state.solved && !failed, onSpeak = if (tile == TileState.Correct) ({ speak(o.text) }) else null)
            }
        }
        BottomActions {
            if (state.solved && !last) {
                // [Nút "Câu tiếp theo"] -> state.next(); hiện khi đã điền đúng và chưa phải câu cuối
                PrimaryButton("Câu tiếp theo", { state = state.next() })
            } else if (!state.solved && !failed) {
                // [Nút "Gợi ý (n/3)"] -> đổi hints; dùng gợi ý thì bài không còn tính là sạch lỗi
                HintBar(state.current, hints, { hints = it })
                // [Nút "Bỏ qua"] -> onSkip; ẩn khi câu đã giải hoặc đã trượt
                SkipButton(onSkip)
            }
        }
    }
}
