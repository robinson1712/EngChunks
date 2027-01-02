package com.example.studyheros.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.SentenceBuildState
import com.example.studyheros.domain.HintState
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.domain.Recall
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.ChoiceTile
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.common.rememberSpeaker
import com.example.studyheros.ui.components.SkipButton
import com.example.studyheros.ui.components.SpeakButton
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.components.TileState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import com.example.studyheros.ui.components.HintBar
import com.example.studyheros.ui.theme.Teal500
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.example.studyheros.ui.theme.readableOn

/*
 * MÀN: Ghép câu (trò 3: chạm các từ theo đúng thứ tự để thành câu ví dụ)
 *
 * AI MỞ MÀN NÀY
 *  - Xong hoặc bỏ qua trò Điền cụm: AppRoot (Screen.Build).
 *  - Mũi tên quay lại ở màn Luyện nói, hoặc mở lại lượt đang dở: AppRoot.
 *  - Lượt "Ôn tập toàn diện": ReviewGameScreen (kết quả do ReviewGameViewModel ghi).
 * Cụm và tiến độ đã lưu do AppRoot truyền vào. Màn không tự lưu, chỉ báo ra ngoài (onProgress, onAnswer, onFinish, onSkip);
 * AppRoot giao cho LessonViewModel -> SessionStore -> bảng lesson_session.
 *
 * THAO TÁC TRÊN MÀN                  | CHẠY GÌ                    | KẾT QUẢ
 * Ô từ                               | state.tap, onAnswer        | đúng: từ vào câu; sai: ô đỏ 0,5 giây (2 lần sai = 1 lỗi)
 * Nút loa (khi ghép xong)            | speak                      | nghe lại cả câu
 * "Câu tiếp theo"                    | state.next                 | sang câu kế
 * "Gợi ý (n/3)"                      | hints.next                 | hiện gợi ý
 * "Bỏ qua"                           | onSkip                     | sang Luyện nói, trò này không có điểm
 * "Tiếp tục" hoặc "Sang bài tiếp theo" (cửa sổ điểm) | onFinish   | ghi điểm, sang Luyện nói
 * Mũi tên quay lại                   | onBack                     | về Điền cụm
 */

/**
 * Trò 3: ghép mảnh thành câu. [onFinish] nhận (không chạm sai lần nào và không dùng gợi ý, điểm bài).
 * 2 lần chạm sai tính 1 lỗi; đủ [LessonScore.MAX_MISTAKES] lỗi là trượt bài. Xong hoặc trượt thì hiện cửa sổ điểm.
 */
@Composable
fun LessonSentenceBuildScreen(
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onFinish: (clean: Boolean, score: Int) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    /** Tiến độ đã lưu để mở lại đúng câu và các từ đã xếp; [onProgress] nhận tiến độ mới sau mỗi lần chạm. */
    progress: GameProgress = GameProgress(),
    onProgress: ((GameProgress) -> Unit)? = null,
    /** Gọi ngay khi lần chạm làm đổi kết quả của cụm đang ghép (xem [SentenceBuildState.recallAfter]). */
    onAnswer: ((chunkId: String, recall: Recall) -> Unit)? = null,
    /** Chữ đứng trước dòng phụ của đầu màn ("Bước 4/5"). */
    step: String? = null,
) {
    var state by remember {
        val start = SentenceBuildState(chunks, progress.index.coerceIn(0, chunks.lastIndex), mistakes = progress.mistakes)
        // chỉ giữ các từ đã xếp nếu vẫn hợp lệ với câu hiện tại
        mutableStateOf(start.copy(placed = progress.placed.filter { it in start.words.indices }.distinct().take(start.words.size)))
    }
    var hints by remember { mutableStateOf(HintState(progress.hints)) }
    val speak = rememberSpeaker()
    LaunchedEffect(state, hints) { onProgress?.invoke(GameProgress(index = state.index, mistakes = state.mistakes, placed = state.placed, hints = hints.levels)) }
    var wrong by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(wrong) { if (wrong != null) { delay(500); wrong = null } }
    val words = state.words
    val failed = LessonScore.failed(state.scoredMistakes)
    val showScore = rememberShowScore(failed || (state.solved && state.last))
    // [Nút trong cửa sổ điểm: "Tiếp tục" hoặc "Sang bài tiếp theo"] -> onFinish
    if (showScore) ScoreDialog("Ghép câu", state.scoredMistakes) {
        onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.scoredMistakes))
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader("Ghép câu", listOfNotNull(step, "Câu ${state.index + 1}/${chunks.size} · chạm các từ theo đúng thứ tự").joinToString(" · "), onBack = onBack)
        AppProgress(state.index / chunks.size.toFloat(), Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            AppCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(state.current.exampleVi.ifEmpty { "Sắp xếp các từ bên dưới thành câu hoàn chỉnh." }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            // ô câu trả lời: các từ đã chọn, viền xanh khi ghép đúng
            Row(
                Modifier.fillMaxWidth().heightIn(min = 72.dp).clip(TileShape)
                    .background(if (state.solved) Teal500.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface)
                    .border(if (state.solved) 2.dp else 1.dp, if (state.solved) Teal500 else MaterialTheme.colorScheme.outlineVariant, TileShape)
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    state.placed.joinToString(" ") { words[it] }.ifEmpty { "Câu của bạn sẽ hiện ở đây…" },
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                    color = when {
                        state.solved -> Teal500.readableOn(MaterialTheme.colorScheme.surface)
                        state.placed.isEmpty() -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
                // [Nút loa] -> đọc lại câu; chỉ hiện khi ghép xong
                if (state.solved) SpeakButton({ speak(state.current.example) })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.pool.filter { it !in state.placed }.forEach { i ->
                    // [Ô từ] -> state.tap; từ đã xếp thì biến khỏi danh sách nên không gỡ ra được
                    ChoiceTile(
                        words[i], if (wrong == i) TileState.Wrong else TileState.Idle,
                        onClick = {
                            val next = state.tap(i)
                            if (next.mistakes > state.mistakes) wrong = i
                            val asked = state.current.id
                            next.recallAfter(state, hintUsed = hints.level(asked) > 0)?.let { onAnswer?.invoke(asked, it) }
                            if (next.solved) speak(next.current.example) // ghép xong thì đọc to cả câu
                            state = next
                        },
                        enabled = !failed, shape = RoundedCornerShape(12.dp),
                    )
                }
            }
        }
        BottomActions {
            if (state.solved && !state.last) {
                // [Nút "Câu tiếp theo"] -> state.next(); hiện khi ghép xong và chưa phải câu cuối
                PrimaryButton("Câu tiếp theo", { state = state.next() })
            } else if (!state.solved && !failed) {
                // [Nút "Gợi ý (n/3)"] -> đổi hints
                HintBar(state.current, hints, { hints = it })
                // [Nút "Bỏ qua"] -> onSkip; ẩn khi câu đã ghép xong hoặc đã trượt
                SkipButton(onSkip)
            }
        }
    }
}
