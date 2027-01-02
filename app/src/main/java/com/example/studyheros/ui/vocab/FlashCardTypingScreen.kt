package com.example.studyheros.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.R
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.TypingProgress
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.games.TypingGame
import com.example.studyheros.ui.theme.Amber500

private class TypingSession(val words: List<VocabEntry>, val sameMeaning: Map<Int, List<VocabEntry>>)

/*
 * MÀN: Gõ chữ của một bộ từ
 *
 * AI MỞ MÀN NÀY
 *  - Nút "Gõ chữ" ở màn bộ từ: AppRoot (Screen.VocabTyping).
 * Lấy từ qua FlashCardViewModel.session và sameMeaning; phần chơi vẽ bằng TypingGame; ghi lịch ôn từng từ qua
 * FlashCardViewModel.review -> bảng vocab_progress.
 *
 * THAO TÁC TRÊN MÀN                  | CHẠY GÌ           | KẾT QUẢ
 * Gõ, kiểm tra, gợi ý (TypingGame)   | onAnswer, onProgress | chấm tới đâu ghi lịch ôn tới đó; giữ tiến độ
 * "Xong" (hết từ)                    | onBack            | về màn bộ từ
 * Mũi tên quay lại                   | onBack            | về màn bộ từ
 */
/**
 * Gõ chữ: thấy nghĩa, gõ từ tiếng Anh, mỗi từ chỉ trả lời một lần. Đúng và không dùng gợi ý mới tính là nhớ.
 * Lịch ôn ghi ngay lúc kiểm tra hoặc hiện đáp án, không đợi sang từ sau, để thoát giữa chừng không mất lần sai.
 */
@Composable
fun FlashCardTypingScreen(deck: FlashDeck, skipped: Set<Int>, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var session by remember { mutableStateOf<TypingSession?>(null) }
    // giữ khi xoay màn hình: id các từ của phiên và tiến độ trong phiên
    var ids by rememberSaveable { mutableStateOf<List<Int>?>(null) }
    var progress by rememberSaveable { mutableStateOf(TypingProgress()) }
    LaunchedEffect(Unit) {
        val saved = ids
        val words = if (saved == null) vm.session(deck, skipped) else vm.words(saved)
        if (saved != null && words.size != saved.size) progress = progress.keep(saved, words.mapTo(HashSet()) { it.id })
        ids = words.map { it.id }
        session = TypingSession(words, vm.sameMeaning(words))
    }
    val s = session
    val done = s != null && progress.index >= s.words.size

    if (s != null && !done) {
        TypingGame(
            s.words, s.sameMeaning, onBack = onBack,
            onAnswer = { e, recall -> vm.review(listOf(e), recall) },
            // hết từ thì màn này tự chuyển sang trang hoàn thành theo progress
            onFinish = {},
            modifier = modifier, progress = progress, onProgress = { progress = it },
        )
    } else Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader(
            "Gõ chữ", if (s == null) "Đang tải…" else "Từ ${minOf(progress.index + 1, s.words.size)}/${s.words.size} · gõ từ tiếng Anh theo nghĩa",
            onBack = onBack,
        )
        Column(Modifier.weight(1f)) {
            if (s != null && s.words.isEmpty()) EmptyState(R.drawable.sym_style, "Không còn từ để học")
            else if (s != null) EmptyState(R.drawable.sym_celebration, "Hoàn thành", "Bạn nhớ ${progress.remembered}/${s.words.size} từ.", tint = Amber500)
        }
        // [Nút "Xong"] -> onBack
        BottomActions { if (s != null) PrimaryButton("Xong", onBack) }
    }
}
