package com.example.studyheros.ui.review

import androidx.activity.compose.BackHandler
import com.example.studyheros.ui.common.UnsavedWork
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.R
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.domain.MatchState
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.ReviewGame
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewPlan
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.games.LessonFillBlankScreen
import com.example.studyheros.ui.games.LessonMatchScreen
import com.example.studyheros.ui.games.LessonSentenceBuildScreen
import com.example.studyheros.ui.games.TypingGame
import com.example.studyheros.ui.speaking.LessonSpeakingScreen
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Rose500
import com.example.studyheros.ui.theme.Teal500
import java.time.LocalDate

private fun titleOf(style: ReviewStyle) = when (style) {
    ReviewStyle.FULL -> "Ôn tập toàn diện"
    ReviewStyle.MATCH -> "Nối từ"
    ReviewStyle.TYPING -> "Gõ chữ"
    ReviewStyle.FLIP -> "Lật thẻ"
}

/*
 * MÀN: Lượt "Ôn tập toàn diện", "Nối từ" hoặc "Gõ chữ" của tab Ôn tập
 *
 * AI MỞ MÀN NÀY
 *  - Màn Ôn tập, nút "Ôn tập toàn diện" hoặc ô "Nối từ", "Gõ chữ": AppRoot.
 *  - Màn Chọn từ hoặc Từ cần ôn, hộp thoại "Chọn cách ôn": AppRoot.
 * Dữ liệu lấy và ghi qua ReviewGameViewModel -> ReviewRepository -> bảng vocab_progress, progress, day_xp.
 * Các trò dùng lại màn của Bài học (LessonMatchScreen, LessonFillBlankScreen, LessonSentenceBuildScreen, LessonSpeakingScreen) và TypingGame.
 *
 * THAO TÁC TRÊN MÀN                 | CHẠY GÌ                      | KẾT QUẢ
 * Trả lời trong trò chơi            | vm.answered                  | ghi lịch ôn theo luật của ReviewRound
 * Xong hoặc "Bỏ qua" một trò        | vm.finishStage               | ghi các từ đã chấm xong, sang trò sau
 * "Ôn tiếp" / "Ôn lại lượt nữa"     | vm.restart                   | lượt mới cùng cách ôn
 * "Về Ôn tập"                       | onBack                       | về màn Ôn tập
 * Quay lại giữa toàn diện           | hộp thoại "Dừng lượt ôn này?" | "Dừng": về màn Ôn tập; "Ôn tiếp": ở lại. Chỉ hỏi khi còn từ chưa ghi
 * Bấm thông báo mở Ôn tập           | UnsavedWork                  | toàn diện còn từ chưa ghi thì AppRoot hỏi "Sang Ôn tập?"
 */
/**
 * Một lượt Ôn tập toàn diện, Nối từ hoặc Gõ chữ của nhánh [mode]: chơi lần lượt từng màn bằng các màn trò chơi của Bài học và Flash card,
 * xong thì hiện tổng kết. [style] khác [ReviewStyle.FLIP] (lật thẻ là ReviewSessionScreen). [skipped] = từ bị bỏ tick ở App gợi ý.
 */
@Composable
fun ReviewGameScreen(mode: ReviewMode, style: ReviewStyle, onBack: () -> Unit, skipped: Set<Int> = emptySet(), modifier: Modifier = Modifier) {
    val vm: ReviewGameViewModel = viewModel()
    LaunchedEffect(mode, style) { vm.start(mode, style, skipped) }
    val ui = vm.state.collectAsState().value
    var confirm by rememberSaveable { mutableStateOf(false) }

    if (ui == null) {
        Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { GradientHeader(titleOf(style), "Đang tải…", onBack = onBack) }
        return
    }
    val stage = ui.round.stage
    if (ui.items.isEmpty()) {
        Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            GradientHeader(titleOf(style), "Không có thẻ cần ôn", onBack = onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (mode == ReviewMode.PICKED) EmptyState(R.drawable.sym_touch_app, "Bạn chưa chọn từ nào", "Quay lại và bấm “Chọn từ” để thêm từ muốn ôn.")
                else EmptyState(R.drawable.sym_partly_cloudy_day, "Hôm nay không có thẻ nào đến hạn", "Học thêm một bài mới hoặc quay lại vào ngày mai nhé!")
            }
            BottomActions { SecondaryButton("Về Ôn tập", onBack) }
        }
        return
    }
    if (stage == null) {
        ReviewGameSummary(ui, style, vm.today, onAgain = vm::restart, onBack = onBack, modifier = modifier)
        return
    }

    // Nối từ và Gõ chữ riêng rời màn là về luôn (AC-24), chỉ toàn diện mới hỏi
    val risky = style == ReviewStyle.FULL && ui.round.unsaved
    val leave = { if (risky) confirm = true else onBack() }
    BackHandler(enabled = risky) { confirm = true }
    UnsavedWork(risky)

    val at = ui.round.at
    val step = when {
        style == ReviewStyle.FULL -> "Bước ${ui.round.step}/${ui.round.steps}"
        style == ReviewStyle.MATCH && ui.round.stages.size > 1 -> "Vòng ${at + 1}/${ui.round.stages.size}"
        else -> null
    }
    val scored = style == ReviewStyle.FULL
    // chunk id của cụm dựng từ VocabEntry chính là id từ; cụm đệm bị ReviewRound bỏ qua
    val answered = { chunkId: String, recall: Recall -> vm.answered(at, chunkId.toInt(), recall) }
    // mỗi màn chơi có trạng thái riêng, sang màn mới thì dựng lại từ đầu
    key(at) {
        when (stage.game) {
            ReviewGame.MATCH -> LessonMatchScreen(
                chunks = (stage.words + stage.fillers).map { it.toChunk() },
                onBack = leave,
                onFinish = { _, _ -> vm.finishStage(at) },
                onSkip = if (scored) ({ vm.finishStage(at) }) else null,
                failAfter = if (scored) LessonScore.MAX_MISTAKES else null,
                resetFrom = if (scored) null else MatchState.RESET_FROM,
                modifier = modifier,
                progress = ui.progress,
                onProgress = { vm.saveProgress(at, it) },
                onAnswer = answered,
                step = step,
            )
            ReviewGame.FILL_BLANK -> LessonFillBlankScreen(
                chunks = stage.words.map { it.toChunk() },
                onBack = leave,
                onFinish = { _, _ -> vm.finishStage(at) },
                onSkip = { vm.finishStage(at) },
                modifier = modifier,
                progress = ui.progress,
                onProgress = { vm.saveProgress(at, it) },
                onAnswer = answered,
                options = { c -> stage.words.firstOrNull { it.id.toString() == c.id }?.let { w -> stage.options(w).map { it.toChunk() } }.orEmpty() },
                step = step,
            )
            ReviewGame.TYPING -> TypingGame(
                stage.words, ui.sameMeaning,
                onBack = leave,
                onAnswer = { w, recall -> vm.answered(at, w.id, recall) },
                onFinish = { vm.finishStage(at) },
                modifier = modifier,
                progress = ui.typing,
                onProgress = { vm.saveTyping(at, it) },
                step = step,
                onSkip = if (scored) ({ vm.finishStage(at) }) else null,
            )
            ReviewGame.BUILD -> LessonSentenceBuildScreen(
                chunks = stage.words.map { it.toChunk() },
                onBack = leave,
                onFinish = { _, _ -> vm.finishStage(at) },
                onSkip = { vm.finishStage(at) },
                modifier = modifier,
                progress = ui.progress,
                onProgress = { vm.saveProgress(at, it) },
                onAnswer = answered,
                step = step,
            )
            ReviewGame.SPEAK -> LessonSpeakingScreen(
                chunks = stage.words.map { it.toChunk() },
                onBack = leave,
                onDone = { vm.finishStage(at) },
                onSkip = { vm.finishStage(at) },
                modifier = modifier,
                progress = ui.progress,
                onProgress = { vm.saveProgress(at, it) },
                step = step,
            )
        }
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Dừng lượt ôn này?") },
        text = { Text("Các từ chưa làm xong sẽ không được ghi vào lịch ôn.") },
        confirmButton = { TextButton({ confirm = false; onBack() }) { Text("Dừng") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Ôn tiếp") } },
    )
}

/**
 * Trang tổng kết của một lượt (AC-28 tới AC-30). Không đọc ViewModel để xem và test riêng được.
 * - Tiêu đề: "Xong {n} từ" (n = số từ có trả lời) hoặc "Chưa ôn từ nào".
 * - Dòng phụ, nối bằng " · ": "nhớ {a}/{n} từ", "+{xp} XP" (khi > 0), rồi một câu trạng thái theo thứ tự xét: đang ghi thì "đang lưu lịch ôn…";
 *   còn từ thì "còn {k} thẻ đến hạn" (App gợi ý) hoặc "còn {k} từ chưa ôn" (Từ bạn chọn); có từ đổi lịch thì "lịch ôn đã được cập nhật";
 *   còn lại "hôm nay đã ôn rồi, lịch ôn giữ nguyên". Chưa ôn từ nào thì chỉ có câu "còn {k} …" nếu còn.
 * - Mỗi từ của lượt một dòng: chữ, nhãn "Nhớ" / "Chưa chắc" / "Sai" / "Chưa ôn", và "còn nhớ {p}% · {ReviewPlan.dueText}" theo lịch mới nhất
 *   (từ mới chưa có lịch thì "Từ mới").
 * - Nút: "Ôn tiếp" khi còn từ, không thì "Ôn lại lượt nữa" ở Từ bạn chọn -> [onAgain] (khoá khi đang ghi); luôn có "Về Ôn tập" -> [onBack].
 */
@Composable
internal fun ReviewGameSummary(
    ui: ReviewGameUiState, style: ReviewStyle, today: LocalDate, onAgain: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier,
) {
    val results = ui.items.mapNotNull { ui.round.results[it.word.id] }
    val done = results.size
    val left = ui.remaining(today)
    val more = if (left <= 0) null else if (ui.mode == ReviewMode.SMART) "còn $left thẻ đến hạn" else "còn $left từ chưa ôn"
    val body = if (done == 0) more else listOfNotNull(
        "nhớ ${results.count { it == Recall.REMEMBERED }}/$done từ",
        if (ui.xp > 0) "+${ui.xp} XP" else null,
        // chưa ghi xong thì chưa biết còn bao nhiêu từ và lịch có đổi không
        if (ui.writing > 0) "đang lưu lịch ôn…"
        else more ?: if (ui.changed) "lịch ôn đã được cập nhật" else "hôm nay đã ôn rồi, lịch ôn giữ nguyên",
    ).joinToString(" · ")

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader(titleOf(style), "Tổng kết", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EmptyState(
                if (done > 0) R.drawable.sym_celebration else R.drawable.sym_partly_cloudy_day,
                if (done > 0) "Xong $done từ" else "Chưa ôn từ nào", body, tint = Amber500,
            )
            ui.items.forEach { item ->
                val schedule = ui.schedules[item.word.id] ?: item.schedule
                val (label, color) = when (ui.round.results[item.word.id]) {
                    Recall.REMEMBERED -> "Nhớ" to Teal500
                    Recall.SHAKY -> "Chưa chắc" to Amber500
                    Recall.FORGOT -> "Sai" to Rose500
                    null -> "Chưa ôn" to MaterialTheme.colorScheme.onSurfaceVariant
                }
                AppCard {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(item.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                schedule?.let { "còn nhớ ${ForgettingCurve.percent(it, today)}% · ${ReviewPlan.dueText(it, today)}" } ?: "Từ mới",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Pill(label, color)
                    }
                }
            }
        }
        BottomActions {
            // khoá khi đang ghi: chưa ghi xong thì số từ còn lại chưa đúng
            if (left > 0) PrimaryButton("Ôn tiếp", onAgain, enabled = ui.writing == 0)
            else if (ui.mode == ReviewMode.PICKED) PrimaryButton("Ôn lại lượt nữa", onAgain, enabled = ui.writing == 0)
            SecondaryButton("Về Ôn tập", onBack)
        }
    }
}
