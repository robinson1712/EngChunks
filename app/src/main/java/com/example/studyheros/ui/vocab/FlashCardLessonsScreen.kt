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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.ui.components.GradientHeader

/*
 * MÀN: Các bài của một chủ đề (tiêu đề là tên chủ đề)
 *
 * AI MỞ MÀN NÀY
 *  - Bấm một chủ đề ở "Ôn theo chủ đề": AppRoot (Screen.FlashLessons).
 * Lấy bài và tiến độ qua FlashCardViewModel; không ghi gì. Chủ đề không còn bài nào thì tự gọi onBack.
 *
 * THAO TÁC TRÊN MÀN    | CHẠY GÌ       | KẾT QUẢ
 * Thẻ một bài          | onOpen(deck)  | sang màn bộ từ của bài
 * Mũi tên quay lại     | onBack        | về danh sách chủ đề
 */
/** Các bài của một chủ đề, mỗi bài là một bộ từ để luyện. */
@Composable
fun FlashCardLessonsScreen(topicId: String, onOpen: (FlashDeck) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: FlashCardViewModel = viewModel()) {
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    val topic = remember(topicId) { vm.topics().firstOrNull { it.id == topicId } }
    val decks = remember(topicId) { vm.lessonDecks(topicId) }
    LaunchedEffect(Unit) { progress = vm.progress() }
    // chủ đề vừa bị ẩn hoặc hết bài thì quay lại danh sách
    LaunchedEffect(topicId) { if (decks.isEmpty()) onBack() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack (về danh sách chủ đề)
        GradientHeader(topic?.title ?: "Flash card", "${decks.size} bài · ${topic?.words?.size ?: 0} từ", onBack = onBack)
        // giữ số bài trên huy hiệu cả khi đã thuộc hết, để còn biết là bài nào
        // [Thẻ một bài] -> onOpen(deck); chỗ bấm thật nằm trong DeckList
        val rows = decks.map { d -> DeckRow(d.deck.encode(), d.icon, d.title, d.words, keepIcon = true) { onOpen(d.deck) } }
        DeckList(rows, progress, Modifier.weight(1f))
    }
}
