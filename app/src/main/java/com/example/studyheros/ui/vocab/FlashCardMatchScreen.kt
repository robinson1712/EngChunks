package com.example.studyheros.ui.vocab

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.MatchState
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.games.LessonMatchScreen
import com.example.studyheros.R
import com.example.studyheros.ui.theme.Amber500

/*
 * MÀN: Nối từ (nhiều vòng nối từ với nghĩa)
 *
 * AI MỞ MÀN NÀY
 *  - Nút "Nối từ" ở màn bộ từ: AppRoot (Screen.VocabMatch).
 * Lấy các vòng qua FlashCardViewModel.rounds; phần chơi vẽ bằng LessonMatchScreen; ghi lịch ôn qua FlashCardViewModel.review.
 *
 * THAO TÁC TRÊN MÀN                   | CHẠY GÌ             | KẾT QUẢ
 * Nối cặp, gợi ý (LessonMatchScreen)  | onAnswer, onProgress | nối sai ghi QUÊN ngay; giữ tiến độ vòng
 * "Tiếp tục" (xong một vòng)          | onFinish            | ghi lịch ôn các từ của vòng, sang vòng sau
 * "Xong" (hết các vòng)               | onBack              | về màn bộ từ
 * Mũi tên quay lại                    | onBack              | về màn bộ từ
 */
/**
 * Nối từ với nghĩa: mỗi vòng ≤ 5 cặp, dùng lại LessonMatchScreen của phần cụm. Nhầm nhiều thì phải nối lại (xem [MatchState.RESET_FROM]).
 * Lịch ôn ghi theo từng từ: nối sai thì ghi ngay một lần sai cho từ đang chọn ở cột trái; xong vòng thì từ có dùng gợi ý là chưa chắc,
 * còn lại là nhớ (từ đã sai trong vòng vẫn ở lại Ôn tập, xem SpacedRepetition.drill).
 */
@Composable
fun FlashCardMatchScreen(deck: FlashDeck, skipped: Set<Int>, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var rounds by remember { mutableStateOf<List<List<VocabEntry>>?>(null) }
    // giữ khi xoay màn hình: id theo từng vòng, vòng đang chơi và tiến độ trong vòng
    var roundIds by rememberSaveable { mutableStateOf<List<List<Int>>?>(null) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    var perfect by rememberSaveable { mutableIntStateOf(0) }
    var matched by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var mistakes by rememberSaveable { mutableIntStateOf(0) }
    var hints by rememberSaveable { mutableStateOf(emptyMap<String, Int>()) }
    LaunchedEffect(Unit) {
        val saved = roundIds
        var picked = saved?.map { vm.words(it) } ?: vm.rounds(deck, skipped)
        if (saved != null) {
            // bỏ vòng không còn từ nào và lùi số vòng tương ứng
            if (picked.getOrNull(round)?.isEmpty() == true) { matched = emptyList(); mistakes = 0; hints = emptyMap() }
            round = picked.take(round).count { it.isNotEmpty() }
        }
        picked = picked.filter { it.isNotEmpty() }
        roundIds = picked.map { r -> r.map { it.id } }
        rounds = picked
    }
    val r = rounds
    when {
        // [Mũi tên quay lại lúc đang tải] -> onBack
        r == null -> Column(modifier.fillMaxSize()) { GradientHeader("Nối từ", "Đang tải…", onBack = onBack) }
        round < r.size -> key(round) {
            val shown = round
            LessonMatchScreen(
                // [Mũi tên quay lại khi đang chơi] -> onBack; vòng chưa xong không ghi NHỚ
                chunks = r[round].map { it.toChunk() }, onBack = onBack,
                // [Nút "Tiếp tục"] trong LessonMatchScreen -> ghi CHƯA CHẮC cho từ có gợi ý, NHỚ cho từ còn lại
                onFinish = onFinish@{ ok, _ ->
                    // bấm "Tiếp tục" hai lần trước khi vẽ lại sẽ ghi ôn và bỏ qua luôn vòng sau
                    if (round != shown) return@onFinish
                    val (hinted, clean) = r[round].partition { it.id.toString() in hints }
                    if (hinted.isNotEmpty()) vm.review(hinted, Recall.SHAKY)
                    if (clean.isNotEmpty()) vm.review(clean, Recall.REMEMBERED)
                    if (ok) perfect++
                    round++
                    matched = emptyList(); mistakes = 0; hints = emptyMap()
                },
                resetFrom = MatchState.RESET_FROM,
                // nhớ và chưa chắc ghi một lần lúc xong vòng, chỉ lần sai là ghi ngay
                onAnswer = { id, recall -> if (recall == Recall.FORGOT) vm.review(r[shown].filter { it.id.toString() == id }, recall) },
                modifier = modifier,
                progress = GameProgress(matched = matched, mistakes = mistakes, hints = hints),
                onProgress = { matched = it.matched; mistakes = it.mistakes; hints = it.hints },
            )
        }
        else -> Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            // [Mũi tên quay lại ở trang hoàn thành] -> onBack
            GradientHeader("Nối từ", "Hoàn thành", onBack = onBack)
            Column(Modifier.weight(1f)) {
                EmptyState(R.drawable.sym_celebration, "Xong ${r.size} vòng nối từ", "$perfect/${r.size} vòng không nhầm lần nào.", tint = Amber500)
            }
            // [Nút "Xong"] -> onBack
            BottomActions { PrimaryButton("Xong", onBack) }
        }
    }
}
