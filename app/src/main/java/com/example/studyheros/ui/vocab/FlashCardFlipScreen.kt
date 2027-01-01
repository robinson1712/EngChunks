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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.FlashRun
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.VocabEntry
import androidx.compose.ui.text.font.FontStyle
import com.example.studyheros.ui.common.rememberSpeaker
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.RecallButtons
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.flipCardMinHeight
import kotlinx.coroutines.launch
import com.example.studyheros.R
import com.example.studyheros.ui.components.TonalButton
import com.example.studyheros.ui.theme.Amber500

/*
 * MÀN: Lật thẻ (xem từ, lật xem nghĩa, tự chấm nhớ hay chưa)
 *
 * AI MỞ MÀN NÀY
 *  - Nút "Lật thẻ" ở màn bộ từ: AppRoot (Screen.VocabFlash).
 * Lấy từ qua FlashCardViewModel.session; mỗi lần chấm gọi FlashCardViewModel.review -> ScheduleStore -> bảng vocab_progress.
 *
 * THAO TÁC TRÊN MÀN                 | CHẠY GÌ                    | KẾT QUẢ
 * Chạm thẻ / "Lật thẻ"              | flipped = trang            | lật qua lại mặt từ và mặt nghĩa
 * "Nghe" (mặt trước)                | speak(từ)                  | đọc từ
 * Vuốt ngang                        | pager                      | đổi thẻ, không chấm
 * "Đã nhớ" / "Chưa nhớ" (mặt sau)   | vm.review, now.grade       | ghi lịch ôn, sang thẻ sau
 * "Thẻ tiếp theo" (thẻ đã chấm)     | next                       | sang thẻ sau
 * "Xong" (trang tổng kết)           | onBack                     | về màn bộ từ
 * Mũi tên quay lại                  | onBack                     | về màn bộ từ
 */
/**
 * Lật thẻ: thấy từ → lật xem nghĩa → tự chấm nhớ/chưa nhớ. Từ "chưa nhớ" được xếp lại cuối phiên.
 * Mỗi thẻ là một trang: vuốt sang trái để tới, sang phải để lùi, kể cả thẻ đã chấm hay chưa. Trang cuối là tổng kết.
 */
@Composable
fun FlashCardFlipScreen(deck: FlashDeck, skipped: Set<Int>, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var items by remember { mutableStateOf<Map<Int, VocabEntry>?>(null) }
    // giữ khi xoay màn hình: các thẻ kèm kết quả chấm và vị trí thẻ đang lật (-1 = không lật); trang đang xem do pager tự giữ
    var run by rememberSaveable { mutableStateOf<FlashRun?>(null) }
    var flipped by rememberSaveable { mutableIntStateOf(-1) }
    val pager = rememberPagerState { (run?.ids?.size ?: 0) + 1 }
    val scope = rememberCoroutineScope()
    val speak = rememberSpeaker()
    LaunchedEffect(Unit) {
        val saved = run
        val loaded = if (saved == null) vm.session(deck, skipped) else vm.words(saved.ids)
        val byId = loaded.associateBy { it.id }
        // thẻ đã mất thì lùi vị trí theo số thẻ còn lại đứng trước, không nhảy qua thẻ khác
        if (saved != null && loaded.size != saved.ids.size) {
            val page = pager.currentPage
            val moved = saved.ids.take(page).count { it in byId }
            flipped = if (flipped == page && saved.ids[page] in byId) moved else -1
            pager.requestScrollToPage(moved)
        }
        run = saved?.keep(byId.keys) ?: FlashRun(loaded.map { it.id })
        items = byId
    }
    // chỉ úp thẻ lại khi đã sang hẳn trang khác, để thẻ không đổi mặt lúc đang trượt
    LaunchedEffect(pager.settledPage) { if (flipped != pager.settledPage) flipped = -1 }

    val cards = items
    val r = run
    val ready = cards != null && r != null
    val size = r?.ids?.size ?: 0
    // targetPage đổi ngay khi bắt đầu trượt nên nút và số thẻ không nháy theo thẻ cũ
    val index = pager.targetPage
    fun next() { scope.launch { pager.animateScrollToPage(index + 1) } }

    val minHeight = flipCardMinHeight(280.dp)
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader("Lật thẻ", if (!ready) "Đang tải…" else "Thẻ ${minOf(index + 1, size)}/$size", onBack = onBack)
        if (cards != null && r != null) {
            if (size > 0) AppProgress(r.graded / size.toFloat(), Modifier.padding(horizontal = ScreenPadding, vertical = 8.dp))
            // [Vuốt ngang] -> đổi thẻ; trang cuối (page == size) là tổng kết
            HorizontalPager(pager, Modifier.weight(1f), verticalAlignment = Alignment.Top) { page ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    if (page < size) {
                        val e = cards.getValue(r.ids[page])
                        val back = flipped == page
                        val long = e.word.length > 60
                        val frontStyle = if (long) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall
                        AppCard(
                            // [Chạm thẻ] -> lật qua lại; không chấm, không lưu
                            Modifier.heightIn(min = minHeight).clickable(onClickLabel = "Lật thẻ") { flipped = if (back) -1 else page },
                            border = if (back) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        ) {
                            Column(
                                Modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = 28.dp, vertical = if (minHeight < 280.dp) 12.dp else 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
                            ) {
                                if (!back) {
                                    Text(e.word, style = frontStyle, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                    // [Nút "Nghe"] -> speak
                                    TonalButton("Nghe", R.drawable.sym_volume_up, { speak(e.word) }, Modifier.padding(top = 8.dp))
                                } else {
                                    val backStyle = if (e.meaning.length > 100) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.headlineSmall
                                    Text(e.meaning, style = backStyle, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                                    Text(e.word, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                                    if (e.example.isNotBlank()) Text("“${e.example}”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
                                }
                            }
                        }
                        val grade = r.grades[page]
                        Text(
                            when {
                                grade != null -> "Bạn đã chấm: ${if (grade) "Đã nhớ" else "Chưa nhớ"}"
                                back -> "Bạn đã nhớ từ này chưa?"
                                else -> "Chạm thẻ để xem nghĩa, vuốt ngang để đổi thẻ"
                            },
                            Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                        )
                    } else if (size == 0) {
                        EmptyState(R.drawable.sym_style, "Không còn thẻ để học")
                    } else if (r.graded < size) {
                        EmptyState(R.drawable.sym_style, "Còn ${size - r.graded} thẻ chưa chấm", "Bạn nhớ ${r.remembered}/$size thẻ. Vuốt sang phải để quay lại các thẻ còn lại.")
                    } else {
                        EmptyState(R.drawable.sym_celebration, "Xong phiên học", "Bạn nhớ ${r.remembered}/$size thẻ. Từ chưa nhớ sẽ được ôn lại sớm.", tint = Amber500)
                    }
                }
            }
        }
        if (cards != null && r != null) BottomActions {
            when {
                // [Nút "Xong"] -> onBack; ở trang tổng kết
                index >= size -> PrimaryButton("Xong", onBack)
                // [Nút "Thẻ tiếp theo"] -> next; thẻ đã chấm không chấm lại
                r.grades[index] != null -> PrimaryButton("Thẻ tiếp theo", ::next)
                // [Nút "Lật thẻ"] -> mở mặt nghĩa
                flipped != index -> PrimaryButton("Lật thẻ", { flipped = index })
                // [Nút "Chưa nhớ" / "Đã nhớ"] -> vm.review rồi FlashRun.grade; "Chưa nhớ" thì thẻ được xếp lại cuối phiên
                else -> RecallButtons({ ok ->
                    // đọc lại run: bấm đúp trước khi vẽ lại không được ghi lịch ôn hai lần
                    val now = run
                    if (now != null && now.grades[index] == null) {
                        vm.review(listOf(cards.getValue(now.ids[index])), Recall.of(ok))
                        run = now.grade(index, ok)
                        next()
                    }
                })
            }
        }
    }
}
