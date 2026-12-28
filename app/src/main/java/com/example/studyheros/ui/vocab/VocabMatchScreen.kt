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
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.games.MatchGameScreen

/** Nối từ với nghĩa: mỗi vòng ≤ 5 cặp, dùng lại MatchGameScreen của phần cụm. Vòng không nhầm lần nào mới tính là nhớ. */
@Composable
fun VocabMatchScreen(source: StudySource, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var rounds by remember { mutableStateOf<List<List<ReviewItem>>?>(null) }
    // giữ khi xoay màn hình: id theo từng vòng, vòng đang chơi và tiến độ trong vòng
    var roundIds by rememberSaveable { mutableStateOf<List<List<String>>?>(null) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    var perfect by rememberSaveable { mutableIntStateOf(0) }
    var matched by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var mistakes by rememberSaveable { mutableIntStateOf(0) }
    var hints by rememberSaveable { mutableStateOf(emptyMap<String, Int>()) }
    LaunchedEffect(Unit) {
        val saved = roundIds
        var picked = saved?.map { vm.items(source, it) } ?: vm.rounds(source)
        if (saved != null) {
            // bỏ vòng không còn thẻ nào và lùi số vòng tương ứng
            if (picked.getOrNull(round)?.isEmpty() == true) { matched = emptyList(); mistakes = 0; hints = emptyMap() }
            round = picked.take(round).count { it.isNotEmpty() }
        }
        picked = picked.filter { it.isNotEmpty() }
        roundIds = picked.map { r -> r.map { it.id } }
        rounds = picked
    }
    val r = rounds
    val deck = source is StudySource.Deck
    when {
        r == null -> Column(modifier.fillMaxSize()) { GradientHeader("Nối từ", "Đang tải…", onBack = onBack) }
        round < r.size -> key(round) {
            MatchGameScreen(
                chunks = r[round].map { it.toChunk() }, onBack = onBack,
                onFinish = { ok, _ ->
                    vm.review(r[round], ok)
                    if (ok) perfect++
                    round++
                    matched = emptyList(); mistakes = 0; hints = emptyMap()
                },
                modifier = modifier,
                progress = GameProgress(matched = matched, mistakes = mistakes, hints = hints),
                onProgress = { matched = it.matched; mistakes = it.mistakes; hints = it.hints },
                title = if (deck) "Nối thẻ" else "Nối cụm với nghĩa",
                subtitle = if (deck) "Chạm mặt trước bên trái, rồi chạm mặt sau đúng bên phải" else "Chạm cụm bên trái, rồi chạm nghĩa đúng bên phải",
            )
        }
        else -> Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            GradientHeader("Nối từ", "Hoàn thành", onBack = onBack)
            Column(Modifier.weight(1f)) {
                EmptyState("🎉", "Xong ${r.size} vòng nối từ", "$perfect/${r.size} vòng không nhầm lần nào.")
            }
            BottomActions { PrimaryButton("Xong", onBack) }
        }
    }
}
