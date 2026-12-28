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
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.StudyMode
import androidx.compose.ui.text.font.FontStyle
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

/** Flashcard: thấy mặt trước → lật xem mặt sau → tự chấm nhớ/chưa nhớ. Mục "chưa nhớ" được xếp lại cuối phiên. */
@Composable
fun VocabFlashcardScreen(source: StudySource, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var queue by remember { mutableStateOf<List<ReviewItem>?>(null) }
    // giữ khi xoay màn hình: id các thẻ của phiên (kể cả thẻ xếp lại cuối), thẻ đang xem và số thẻ đã nhớ
    var ids by rememberSaveable { mutableStateOf<List<String>?>(null) }
    var index by rememberSaveable { mutableIntStateOf(0) }
    var flipped by rememberSaveable { mutableStateOf(false) }
    var remembered by rememberSaveable { mutableIntStateOf(0) }
    val speak = rememberSpeaker()
    val deck = source is StudySource.Deck
    LaunchedEffect(Unit) {
        val saved = ids
        val items = if (saved == null) vm.session(source, StudyMode.FLASHCARD) else vm.items(source, saved)
        // thẻ đã mất thì lùi vị trí theo số thẻ còn lại đứng trước, không nhảy qua thẻ khác
        if (saved != null && items.size != saved.size) {
            val left = items.mapTo(HashSet()) { it.id }
            if (saved.getOrNull(index) !in left) flipped = false
            index = saved.take(index).count { it in left }
        }
        ids = items.map { it.id }
        queue = items
    }
    val q = queue

    val minHeight = flipCardMinHeight(280.dp)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Flashcard", if (q == null) "Đang tải…" else "Thẻ ${minOf(index + 1, q.size)}/${q.size}", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            if (q != null && index < q.size) {
                val e = q[index]
                val long = e.text.length > 60
                val frontStyle = if (long) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall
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
                            Text(e.text, style = frontStyle, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            e.vocab?.let { v ->
                                if (v.ipa.isNotEmpty()) Text(v.ipa, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (v.pos.isNotEmpty()) Pill(v.pos, MaterialTheme.colorScheme.primary)
                            }
                            FilledTonalButton({ speak(e.text) }, Modifier.padding(top = 8.dp)) { Text("🔊  Nghe") }
                        } else {
                            val backStyle = if (e.meaning.length > 100) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall
                            Text(e.meaning, style = backStyle, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            Text(e.text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                            e.card?.example?.takeIf { it.isNotBlank() }?.let {
                                Text("“$it”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                e.vocab?.let { SaveToNotebookButton(it, Modifier.align(Alignment.CenterHorizontally)) }
                Text(
                    if (flipped) "Bạn đã nhớ ${if (deck) "thẻ" else "từ"} này chưa?" else "Chạm thẻ để xem ${if (deck) "mặt sau" else "nghĩa"}",
                    Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            } else if (q != null && q.isEmpty()) {
                EmptyState("🃏", "Không còn thẻ để học")
            } else if (q != null) {
                EmptyState("🎉", "Xong phiên học", "Bạn nhớ $remembered/${q.size} thẻ. ${if (deck) "Thẻ" else "Từ"} chưa nhớ sẽ được ôn lại sớm.")
            }
        }
        BottomActions {
            if (q != null && index < q.size) {
                if (!flipped) PrimaryButton("Lật thẻ", { flipped = true })
                else RecallButtons({ ok ->
                    val e = q[index]
                    vm.review(listOf(e), ok)
                    // thẻ của bộ chỉ quay lại đúng một lần (AC-22); từ có sẵn giữ cách xếp lại như trước
                    val again = if (deck) q.count { it.id == e.id } == 1 else q.drop(index + 1).none { it.id == e.id }
                    if (ok) remembered++ else if (again) { queue = q + e; ids = (q + e).map { it.id } }
                    index++; flipped = false
                })
            } else if (q != null) PrimaryButton("Xong", onBack)
        }
    }
}
