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
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.Vocab
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.games.MatchGameScreen

private const val PAIRS = 5

/** Nối từ với nghĩa: 2 vòng × 5 cặp, dùng lại MatchGameScreen của phần cụm. Vòng không nhầm lần nào mới tính là nhớ. */
@Composable
fun VocabMatchScreen(lesson: Int?, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var rounds by remember { mutableStateOf<List<List<Chunk>>?>(null) }
    // giữ khi xoay màn hình: id các từ theo từng vòng, vòng đang chơi và tiến độ trong vòng
    var roundIds by rememberSaveable { mutableStateOf<List<List<Int>>?>(null) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    var perfect by rememberSaveable { mutableIntStateOf(0) }
    var matched by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var mistakes by rememberSaveable { mutableIntStateOf(0) }
    var hints by rememberSaveable { mutableStateOf(emptyMap<String, Int>()) }
    LaunchedEffect(Unit) {
        val picked = roundIds?.map { vm.words(it) }
            ?: if (lesson != null) Vocab.rounds(vm.lesson(lesson), PAIRS) else vm.pick(distinctMeanings = true).chunked(PAIRS)
        roundIds = picked.map { r -> r.map { it.id } }
        // hint mức 3 của MatchGameScreen hiện "example", nên đưa phiên âm vào đó
        rounds = picked.map { r -> r.map { Chunk(it.id.toString(), "vocab", it.word, it.meaning, it.ipa.ifEmpty { it.word }) } }
    }
    val r = rounds
    when {
        r == null -> Column(modifier.fillMaxSize()) { GradientHeader("Nối từ", "Đang tải…", onBack = onBack) }
        round < r.size -> key(round) {
            MatchGameScreen(
                chunks = r[round], onBack = onBack,
                onFinish = { ok, _ ->
                    vm.review(r[round].map { it.id.toInt() }, ok)
                    if (ok) perfect++
                    round++
                    matched = emptyList(); mistakes = 0; hints = emptyMap()
                },
                modifier = modifier,
                progress = GameProgress(matched = matched, mistakes = mistakes, hints = hints),
                onProgress = { matched = it.matched; mistakes = it.mistakes; hints = it.hints },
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
