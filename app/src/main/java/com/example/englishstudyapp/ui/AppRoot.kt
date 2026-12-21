package com.example.englishstudyapp.ui

import androidx.activity.compose.BackHandler
import com.example.englishstudyapp.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.SessionResultStore
import com.example.englishstudyapp.data.SessionStore
import com.example.englishstudyapp.domain.SessionResult
import com.example.englishstudyapp.domain.SessionRules
import com.example.englishstudyapp.ui.result.ResultScreen
import com.example.englishstudyapp.domain.XpStreak
import java.time.LocalDate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.ui.chunks.ChunkPickerScreen
import com.example.englishstudyapp.ui.games.FillBlankGameScreen
import com.example.englishstudyapp.ui.games.MatchGameScreen
import com.example.englishstudyapp.ui.games.SentenceBuildGameScreen
import com.example.englishstudyapp.ui.notebook.NotebookScreen
import com.example.englishstudyapp.ui.profile.ProfileScreen
import com.example.englishstudyapp.ui.review.ReviewScreen
import com.example.englishstudyapp.ui.vocab.VocabFlashcardScreen
import com.example.englishstudyapp.ui.vocab.VocabLessonScreen
import com.example.englishstudyapp.ui.vocab.VocabLessonsScreen
import com.example.englishstudyapp.ui.vocab.VocabHubScreen
import com.example.englishstudyapp.ui.vocab.VocabMatchScreen
import com.example.englishstudyapp.ui.vocab.VocabTypingScreen
import com.example.englishstudyapp.ui.speaking.SpeakingScreen
import com.example.englishstudyapp.ui.journey.JourneyScreen

sealed interface Screen {
    data object Ielts : Screen
    data object Profile : Screen
    data object Notebook : Screen
    data object Review : Screen
    data object Vocab : Screen
    data object VocabLessons : Screen
    data class VocabLesson(val lesson: Int) : Screen
    /** [lesson] = null: học nhanh 10 từ ngẫu nhiên; ngược lại học trọn bài. */
    data class VocabFlash(val lesson: Int? = null) : Screen
    data class VocabMatch(val lesson: Int? = null) : Screen
    data class VocabTyping(val lesson: Int? = null) : Screen
    data class Chunks(val questionId: String) : Screen
    data class Match(val questionId: String, val chunkIds: List<String>) : Screen
    data class FillBlank(val questionId: String, val chunkIds: List<String>) : Screen
    data class Build(val questionId: String, val chunkIds: List<String>) : Screen
    data class Speak(val questionId: String, val chunkIds: List<String>) : Screen
    data class Result(val chunkIds: List<String>, val result: SessionResult) : Screen
}

/** Dạng chuỗi của màn đang học dở ("Kind|questionId|id,id"); màn khác không lưu. */
fun Screen.encode(): String? = when (this) {
    is Screen.Chunks -> "Chunks|$questionId|"
    is Screen.Match -> "Match|$questionId|${chunkIds.joinToString(",")}"
    is Screen.FillBlank -> "FillBlank|$questionId|${chunkIds.joinToString(",")}"
    is Screen.Build -> "Build|$questionId|${chunkIds.joinToString(",")}"
    is Screen.Speak -> "Speak|$questionId|${chunkIds.joinToString(",")}"
    else -> null
}

fun decodeScreen(s: String?): Screen? {
    val p = s?.split('|') ?: return null
    if (p.size != 3 || ContentRepository.question(p[1]) == null) return null
    val ids = p[2].split(',').filter { it.isNotEmpty() }
    return when (p[0]) {
        "Chunks" -> Screen.Chunks(p[1])
        "Match" -> Screen.Match(p[1], ids)
        "FillBlank" -> Screen.FillBlank(p[1], ids)
        "Build" -> Screen.Build(p[1], ids)
        "Speak" -> Screen.Speak(p[1], ids)
        else -> null
    }.takeIf { it !is Screen.Match && it !is Screen.FillBlank && it !is Screen.Build || ids.isNotEmpty() }
}

private fun backTarget(s: Screen): Screen = when (s) {
    is Screen.VocabFlash -> s.lesson?.let { Screen.VocabLesson(it) } ?: Screen.Vocab
    is Screen.VocabMatch -> s.lesson?.let { Screen.VocabLesson(it) } ?: Screen.Vocab
    is Screen.VocabTyping -> s.lesson?.let { Screen.VocabLesson(it) } ?: Screen.Vocab
    is Screen.VocabLesson -> Screen.VocabLessons
    Screen.VocabLessons -> Screen.Vocab
    else -> Screen.Ielts
}

// shortcut: state-based navigation (no back stack, not saved on process death); move to navigation-compose when screens > ~8.
@Composable
fun AppRoot(startOnReview: Boolean = false) {
    val store = SessionStore(LocalContext.current)
    var screen by remember { mutableStateOf(if (startOnReview) Screen.Review else decodeScreen(store.saved) ?: Screen.Ielts) }
    val context = LocalContext.current
    // kết quả 3 trò của lượt hiện tại: nối cụm, điền cụm, ghép câu
    val games = remember { mutableListOf<Boolean>() }
    LaunchedEffect(screen) {
        val encoded = screen.encode()
        store.saved = encoded
        encoded?.let { store.unfinished = it.split('|')[1] }
    }
    BackHandler(enabled = screen !is Screen.Ielts) { screen = backTarget(screen) }
    val tabs = listOf(
        Tab(Screen.Ielts, "IELTS", R.drawable.ic_ielts),
        Tab(Screen.Vocab, "Từ vựng", R.drawable.ic_book),
        Tab(Screen.Review, "Ôn tập", R.drawable.ic_review),
        Tab(Screen.Notebook, "Sổ tay", R.drawable.ic_bookmark),
    )
    val showBar = tabs.any { it.screen == screen }
    Column(Modifier.fillMaxSize()) {
    // Thanh điều hướng đã chừa vùng hệ thống nên màn bên trong không chừa lần nữa.
    Box(Modifier.weight(1f).then(if (showBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) {
    when (val s = screen) {
        Screen.Ielts -> JourneyScreen(
            onContinue = { screen = Screen.Chunks(it) },
            onSpeakNow = { screen = Screen.Speak(it, emptyList()) },
            onOpenProfile = { screen = Screen.Profile },
        )
        Screen.Profile -> ProfileScreen(onBack = { screen = Screen.Ielts })
        Screen.Notebook -> NotebookScreen()
        Screen.Review -> ReviewScreen(onDone = { screen = Screen.Ielts })
        Screen.Vocab -> VocabHubScreen(
            modes = listOf(
                Triple("📖 Học theo bài", "492 bài, mỗi bài ~20 từ rải đều chữ cái đầu") { screen = Screen.VocabLessons },
                Triple("🃏 Flashcard", "Xem từ, lật xem nghĩa, tự chấm nhớ/chưa nhớ") { screen = Screen.VocabFlash() },
                Triple("🔗 Nối từ", "Nối từ tiếng Anh với nghĩa, 5 cặp mỗi vòng") { screen = Screen.VocabMatch() },
                Triple("⌨️ Gõ chữ", "Thấy nghĩa tiếng Việt, gõ từ tiếng Anh") { screen = Screen.VocabTyping() },
            ),
        )
        Screen.VocabLessons -> VocabLessonsScreen(onOpen = { screen = Screen.VocabLesson(it) }, onBack = { screen = backTarget(s) })
        is Screen.VocabLesson -> VocabLessonScreen(
            lesson = s.lesson,
            onMode = { screen = when (it) { 0 -> Screen.VocabFlash(s.lesson); 1 -> Screen.VocabMatch(s.lesson); else -> Screen.VocabTyping(s.lesson) } },
            onBack = { screen = backTarget(s) },
        )
        is Screen.VocabFlash -> VocabFlashcardScreen(s.lesson, onBack = { screen = backTarget(s) })
        is Screen.VocabMatch -> VocabMatchScreen(s.lesson, onBack = { screen = backTarget(s) })
        is Screen.VocabTyping -> VocabTypingScreen(s.lesson, onBack = { screen = backTarget(s) })
        is Screen.Chunks -> ChunkPickerScreen(
            question = ContentRepository.question(s.questionId)!!,
            onBack = { screen = Screen.Ielts },
            onContinue = { screen = Screen.Match(s.questionId, it.map { c -> c.id }) },
        )
        is Screen.Match -> MatchGameScreen(
            chunks = ContentRepository.chunks(ContentRepository.question(s.questionId)!!).filter { it.id in s.chunkIds },
            onBack = { screen = Screen.Chunks(s.questionId) },
            onFinish = { games.clear(); games += it; screen = Screen.FillBlank(s.questionId, s.chunkIds) },
        )
        is Screen.FillBlank -> FillBlankGameScreen(
            chunks = ContentRepository.chunks(ContentRepository.question(s.questionId)!!).filter { it.id in s.chunkIds },
            onBack = { screen = Screen.Match(s.questionId, s.chunkIds) },
            onFinish = { games += it; screen = Screen.Build(s.questionId, s.chunkIds) },
        )
        is Screen.Build -> SentenceBuildGameScreen(
            chunks = ContentRepository.chunks(ContentRepository.question(s.questionId)!!).filter { it.id in s.chunkIds },
            onBack = { screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            onFinish = { games += it; screen = Screen.Speak(s.questionId, s.chunkIds) },
        )
        is Screen.Speak -> {
            val q = ContentRepository.question(s.questionId)!!
            val picked = ContentRepository.chunks(q).filter { it.id in s.chunkIds }
            SpeakingScreen(
                question = q,
                chunks = picked,
                onBack = { screen = if (s.chunkIds.isEmpty()) Screen.Ielts else Screen.Build(s.questionId, s.chunkIds) },
                onDone = { text, _ ->
                    // Nói ngay: nhận ra mọi cụm của chủ đề mà người học tự dùng.
                    val pool = picked.ifEmpty { ContentRepository.chunks(q) }
                    val played = if (s.chunkIds.isEmpty()) emptyList() else games.toList()
                    val result = SessionRules.result(q.id, text, pool, played, LocalDate.now(XpStreak.VN).toString())
                    CardStore(context).addChunks(picked.ifEmpty { pool.filter { it.id in result.usedChunkIds } }, LocalDate.now(XpStreak.VN))
                    SessionResultStore(context).add(result)
                    store.unfinished = null
                    screen = Screen.Result(s.chunkIds, result)
                },
            )
        }
        is Screen.Result -> {
            val q = ContentRepository.question(s.result.questionId)!!
            ResultScreen(
                question = q,
                // Nói ngay: hiện cụm đã tự dùng và thêm vài cụm đáng thử.
                chunks = ContentRepository.chunks(q).let { all ->
                    if (s.chunkIds.isNotEmpty()) all.filter { it.id in s.chunkIds }
                    else all.partition { it.id in s.result.usedChunkIds }.let { (used, rest) -> used + rest.take(2) }
                },
                result = s.result,
                onRetry = { screen = Screen.Speak(q.id, s.chunkIds) },
                onDone = { screen = Screen.Ielts },
            )
        }
    }
    }
    if (showBar) NavigationBar(Modifier.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))) {
        tabs.forEach { t ->
            NavigationBarItem(
                selected = t.screen == screen,
                onClick = { screen = t.screen },
                icon = { Icon(painterResource(t.icon), contentDescription = null) },
                label = { Text(t.label, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
    }
}

private class Tab(val screen: Screen, val label: String, val icon: Int)
