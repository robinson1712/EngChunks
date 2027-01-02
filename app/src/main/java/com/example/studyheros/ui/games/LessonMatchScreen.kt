package com.example.studyheros.ui.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.domain.MatchState
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.meaningOwner
import com.example.studyheros.domain.HintState
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.ChoiceTile
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.TileState
import com.example.studyheros.ui.components.HintBar
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Teal500
import com.example.studyheros.ui.theme.readableOn

/*
 * MÀN: Nối cụm với nghĩa (cột trái là cụm, cột phải là nghĩa)
 *
 * AI MỞ MÀN NÀY
 *  - Bài học và Ôn luyện toàn diện: AppRoot (Screen.Match). Kết quả giao cho LessonViewModel -> SessionStore
 *    -> bảng lesson_session; học xong cả lượt mới ghi lịch ôn.
 *  - "Nối từ" (Flash card): FlashCardMatchScreen. Kết quả giao cho FlashCardViewModel.review -> ScheduleStore -> bảng vocab_progress.
 *  - Nối từ và Ôn tập toàn diện của tab Ôn tập: ReviewGameScreen (kết quả do ReviewGameViewModel ghi).
 * Màn này KHÔNG tự lưu và không gọi repository: nó chỉ báo ra ngoài qua onProgress, onAnswer, onFinish.
 *
 * THAO TÁC TRÊN MÀN                  | CHẠY GÌ                    | KẾT QUẢ
 * Chạm ô cụm (trái)                  | picked = c.id              | ô được chọn, chưa lưu gì
 * Chạm ô nghĩa (phải)                | state.answer(...), onAnswer | đúng: hai ô xanh; sai: hai ô đỏ 0,5 giây
 * "Gợi ý (n/3)"                      | hints.next(...)            | hiện gợi ý cho cụm đang chọn (chưa chọn: cụm đầu tiên chưa nối)
 * "Bỏ qua" (chỉ khi có onSkip)       | onSkip                     | bỏ bài, sang bài sau
 * "Tiếp tục" (khi không tính điểm)   | onFinish                   | sang vòng sau
 * Cửa sổ điểm (chỉ trong bài học)    | onFinish                   | "Tiếp tục" hoặc "Sang bài tiếp theo"
 * Mũi tên quay lại                   | onBack                     | rời màn
 */
/**
 * Trò 1: chạm một cụm bên trái rồi chạm nghĩa tương ứng bên phải. [onFinish] nhận (không nhầm và không dùng gợi ý, điểm bài).
 * Có [failAfter] thì bài được tính điểm; sai đủ [LessonScore.MAX_MISTAKES] lần là trượt bài: cửa sổ điểm báo 0 điểm, bấm nút mới sang bài sau.
 * Có [resetFrom] thì từ lần sai đó trở đi mỗi lần sai đều phải nối lại từ đầu (xem [MatchState]).
 */
@Composable
fun LessonMatchScreen(
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onFinish: (clean: Boolean, score: Int) -> Unit,
    onSkip: (() -> Unit)? = null,
    failAfter: Int? = null,
    resetFrom: Int? = null,
    modifier: Modifier = Modifier,
    /** Tiến độ đã lưu để mở lại đúng chỗ; [onProgress] nhận tiến độ mới sau mỗi lần chạm. */
    progress: GameProgress = GameProgress(),
    onProgress: ((GameProgress) -> Unit)? = null,
    /** Gọi ngay mỗi lần nối với id cụm đang chọn ở cột trái và kết quả; null = không cần biết kết quả từng cụm. */
    onAnswer: ((chunkId: String, recall: Recall) -> Unit)? = null,
    /** Chữ đứng trước dòng phụ của đầu màn ("Bước 1/5", "Vòng 2/4"). */
    step: String? = null,
) {
    // Cột phải: nghĩa được xáo thứ tự (cùng bộ cụm thì thứ tự xáo luôn như nhau)
    val meanings = remember(chunks) { chunks.shuffled(java.util.Random(chunks.joinToString { it.id }.hashCode().toLong())) }
    // state: cặp đã nối đúng và số lần sai, mở lại từ tiến độ đã lưu
    var state by remember { mutableStateOf(MatchState(chunks.size, progress.matched.filter { id -> chunks.any { it.id == id } }.toSet(), progress.mistakes, resetFrom)) }
    // picked: cụm bên trái đang được chọn
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    // cặp vừa nối sai (id cụm bên trái, id cụm của nghĩa bên phải): cả hai ô tô đỏ trong chốc lát
    var wrong by remember { mutableStateOf<Pair<String, String>?>(null) }
    var hints by remember { mutableStateOf(HintState(progress.hints)) }
    // Mỗi lần nối hoặc xem gợi ý: báo tiến độ ra ngoài để nơi mở màn lưu lại
    LaunchedEffect(state, hints) { onProgress?.invoke(GameProgress(matched = state.matched.toList(), mistakes = state.mistakes, hints = hints.levels)) }
    LaunchedEffect(wrong) { if (wrong != null) { delay(500); wrong = null } }
    val scored = failAfter != null
    val failed = scored && LessonScore.failed(state.mistakes) && !state.done
    val showScore = rememberShowScore(scored && (failed || state.done))
    // [Cửa sổ điểm] chỉ có khi tính điểm (bài học): bấm nút trong cửa sổ -> onFinish
    if (showScore) ScoreDialog("Nối cụm với nghĩa", state.mistakes) {
        onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.mistakes))
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader("Nối cụm với nghĩa", listOfNotNull(step, "Chạm cụm bên trái, rồi chạm nghĩa đúng bên phải").joinToString(" · "), onBack = onBack)
        AppProgress(
            state.matched.size / state.total.toFloat(),
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // xếp theo hàng để ô cụm và ô nghĩa cùng hàng cao bằng nhau; meanings là chunks xáo lại nên số ô luôn bằng nhau
            chunks.forEachIndexed { i, c ->
                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val cell = Modifier.weight(1f).fillMaxHeight()
                    // [Ô cụm, cột trái] chạm -> chỉ chọn cụm, chưa chấm
                    Tile(c.text, matched = c.id in state.matched, selected = picked == c.id, wrong = wrong?.first == c.id, modifier = cell) {
                        if (c.id !in state.matched && !failed) picked = c.id
                    }
                    val m = meanings[i]
                    // [Ô nghĩa, cột phải] chạm -> chấm cặp (cụm đang chọn, nghĩa vừa chạm) bằng MatchState.answer
                    Tile(m.meaning, matched = m.id in state.matched, selected = false, wrong = wrong?.second == m.id, modifier = cell) {
                        if (failed) return@Tile
                        val p = picked ?: return@Tile
                        if (m.id in state.matched) return@Tile
                        val owner = meaningOwner(chunks, p, m.id)
                        state = state.answer(p, owner)
                        if (p != owner) wrong = p to m.id
                        onAnswer?.invoke(p, Recall.of(correct = p == owner, hintUsed = hints.level(p) > 0))
                        picked = null
                    }
                }
            }
        }
        BottomActions {
            if (state.done && !scored) {
                // không chấm điểm (nối từ vựng): giữ lời khen và nút tiếp tục như cũ
                Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val perfect = state.correctWithoutHint
                    AppIcon(
                        if (perfect) R.drawable.sym_celebration else R.drawable.sym_check_circle,
                        tint = (if (perfect) Amber500 else Teal500).readableOn(MaterialTheme.colorScheme.surface, 3f),
                    )
                    Text(
                        if (perfect) "Tuyệt vời, không nhầm lần nào!" else "Xong rồi, nhầm ${state.mistakes} lần",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    )
                }
                // [Nút "Tiếp tục"] -> onFinish(không sai và không dùng gợi ý, điểm)
                PrimaryButton("Tiếp tục", { onFinish(state.correctWithoutHint && !hints.anyUsed, LessonScore.game(state.mistakes)) })
            } else if (!state.done && !failed) {
                // gợi ý cho cụm đang chọn, nếu chưa chọn thì cho cụm đầu tiên chưa nối
                // [Nút "Gợi ý"] nằm trong HintBar -> đổi hints
                chunks.firstOrNull { it.id == picked || (picked == null && it.id !in state.matched) }?.let { HintBar(it, hints, { h -> hints = h }) }
                if (!scored) MistakeCount(state.mistakes, resetFrom)
                // [Nút "Bỏ qua"] -> onSkip; không truyền onSkip thì không có nút
                onSkip?.let { com.example.studyheros.ui.components.SkipButton(it) }
            }
        }
    }
}

/** Số lần nhầm; có [resetFrom] thì kèm số lần còn được bỏ qua để việc mất các cặp đã nối không bị coi là lỗi. */
@Composable
private fun MistakeCount(mistakes: Int, resetFrom: Int?) {
    val free = resetFrom?.minus(1)
    val text = when {
        free == null -> "Nhầm: $mistakes"
        mistakes < free -> "Nhầm: $mistakes/$free"
        mistakes == free -> "Nhầm: $mistakes/$free · sai nữa sẽ phải nối lại từ đầu"
        else -> "Nhầm: $mistakes · mỗi lần sai phải nối lại từ đầu"
    }
    Text(text, color = if (free != null && mistakes >= free) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Tile(text: String, matched: Boolean, selected: Boolean, wrong: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val state = when { wrong -> TileState.Wrong; matched -> TileState.Correct; selected -> TileState.Selected; else -> TileState.Idle }
    ChoiceTile(text, state, onClick, modifier)
}
