package com.example.studyheros.ui.vocab

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.common.rememberSpeaker
import androidx.compose.material3.FilledTonalButton
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.RecallButtons
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.flipCardMinHeight

/** Flashcard: thấy từ → lật xem nghĩa → tự chấm nhớ/chưa nhớ. Từ "chưa nhớ" được xếp lại cuối phiên một lần. */
@Composable
fun VocabFlashcardScreen(lesson: Int?, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var queue by remember { mutableStateOf<List<VocabEntry>?>(null) }
    // giữ khi xoay màn hình: id các thẻ của phiên (kể cả thẻ xếp lại cuối), thẻ đang xem và số thẻ đã nhớ
    var ids by rememberSaveable { mutableStateOf<List<Int>?>(null) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var flipped by rememberSaveable { mutableStateOf(false) }
    var remembered by rememberSaveable { mutableIntStateOf(0) }
    val speak = rememberSpeaker()
    LaunchedEffect(Unit) {
        val words = ids?.let { vm.words(it) } ?: vm.sessionWords(lesson)
        ids = words.map { it.id }
        queue = words
    }
    val q = queue

    val minHeight = flipCardMinHeight(280.dp)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Flashcard", if (q == null) "Đang tải…" else "Thẻ ${minOf(index + 1, q.size)}/${q.size}", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (q != null && index < q.size) {
                val e = q[index]
                AppProgress(index / q.size.toFloat())
                AppCard(
                    Modifier.heightIn(min = minHeight).clickable(onClickLabel = "Lật thẻ") { flipped = !flipped },
                    border = if (flipped) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                ) {
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = 28.dp, vertical = if (minHeight < 280.dp) 12.dp else 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                    ) {
                        if (!flipped) {
                            Text(e.word, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            if (e.ipa.isNotEmpty()) Text(e.ipa, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (e.pos.isNotEmpty()) Pill(e.pos, MaterialTheme.colorScheme.primary)
                            FilledTonalButton({ speak(e.word) }, Modifier.padding(top = 8.dp)) { Text("🔊  Nghe") }
                        } else {
                            Text(e.meaning, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            Text(e.word, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                SaveToNotebookButton(e, Modifier.align(Alignment.CenterHorizontally))
                Text(
                    if (flipped) "Bạn đã nhớ từ này chưa?" else "Chạm thẻ để xem nghĩa",
                    Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            } else if (q != null) {
                EmptyState("🎉", "Xong phiên học", "Bạn nhớ $remembered/${q.size} thẻ. Từ chưa nhớ sẽ được ôn lại sớm.")
            }
        }
        BottomActions {
            if (q != null && index < q.size) {
                if (!flipped) PrimaryButton("Lật thẻ", { flipped = true })
                else RecallButtons({ ok ->
                    val e = q[index]
                    vm.review(listOf(e.id), ok)
                    if (ok) remembered++ else if (e !in q.drop(index + 1)) { queue = q + e; ids = (q + e).map { it.id } }
                    index++; flipped = false
                })
            } else if (q != null) PrimaryButton("Xong", onBack)
        }
    }
}
