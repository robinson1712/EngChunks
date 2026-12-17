package com.example.englishstudyapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.SessionResultStore
import com.example.englishstudyapp.data.SessionStore
import com.example.englishstudyapp.domain.SessionRules
import com.example.englishstudyapp.domain.XpStreak
import java.time.LocalDate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.ui.chunks.ChunkPickerScreen
import com.example.englishstudyapp.ui.home.HomeScreen
import com.example.englishstudyapp.ui.games.FillBlankGameScreen
import com.example.englishstudyapp.ui.games.MatchGameScreen
import com.example.englishstudyapp.ui.games.SentenceBuildGameScreen
import com.example.englishstudyapp.ui.notebook.NotebookScreen
import com.example.englishstudyapp.ui.profile.ProfileScreen
import com.example.englishstudyapp.ui.review.ReviewScreen
import com.example.englishstudyapp.ui.vocab.VocabFlashcardScreen
import com.example.englishstudyapp.ui.vocab.VocabHubScreen
import com.example.englishstudyapp.ui.vocab.VocabMatchScreen
import com.example.englishstudyapp.ui.vocab.VocabTypingScreen
import com.example.englishstudyapp.ui.speaking.SpeakingScreen
import com.example.englishstudyapp.ui.questions.QuestionPickerScreen

sealed interface Screen {
    data object Home : Screen
    data object Profile : Screen
    data object Notebook : Screen
    data object Review : Screen
    data object Vocab : Screen
    data object VocabFlash : Screen
    data object VocabMatch : Screen
    data object VocabTyping : Screen
    data class Questions(val topicId: String? = null) : Screen
    data class Chunks(val questionId: String) : Screen
    data class Match(val questionId: String, val chunkIds: List<String>) : Screen
    data class FillBlank(val questionId: String, val chunkIds: List<String>) : Screen
    data class Build(val questionId: String, val chunkIds: List<String>) : Screen
    data class Speak(val questionId: String, val chunkIds: List<String>) : Screen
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
    }.takeIf { it !is Screen.Match && it !is Screen.FillBlank && it !is Screen.Build && it !is Screen.Speak || ids.isNotEmpty() }
}

// shortcut: state-based navigation (no back stack, not saved on process death); move to navigation-compose when screens > ~8.
@Composable
fun AppRoot(startOnReview: Boolean = false) {
    val store = SessionStore(LocalContext.current)
    var screen by remember { mutableStateOf(if (startOnReview) Screen.Review else decodeScreen(store.saved) ?: Screen.Home) }
    val context = LocalContext.current
    // kết quả 3 trò của lượt hiện tại: nối cụm, điền cụm, ghép câu
    val games = remember { mutableListOf<Boolean>() }
    LaunchedEffect(screen) { store.saved = screen.encode() }
    BackHandler(enabled = screen !is Screen.Home) { screen = if (screen is Screen.VocabFlash || screen is Screen.VocabMatch || screen is Screen.VocabTyping) Screen.Vocab else Screen.Home }
    when (val s = screen) {
        Screen.Home -> HomeScreen(
            onOpenTopic = { screen = Screen.Questions(it) },
            onContinue = { screen = Screen.Chunks(it) },
            onOpenProfile = { screen = Screen.Profile },
            onOpenNotebook = { screen = Screen.Notebook },
            onOpenReview = { screen = Screen.Review },
            onOpenVocab = { screen = Screen.Vocab },
        )
        Screen.Profile -> ProfileScreen(onBack = { screen = Screen.Home })
        Screen.Notebook -> NotebookScreen(onBack = { screen = Screen.Home })
        Screen.Review -> ReviewScreen(onBack = { screen = Screen.Home })
        Screen.Vocab -> VocabHubScreen(
            modes = listOf(
                Triple("🃏 Flashcard", "Xem từ, lật xem nghĩa, tự chấm nhớ/chưa nhớ") { screen = Screen.VocabFlash },
                Triple("🔗 Nối từ", "Nối từ tiếng Anh với nghĩa, 5 cặp mỗi vòng") { screen = Screen.VocabMatch },
                Triple("⌨️ Gõ chữ", "Thấy nghĩa tiếng Việt, gõ từ tiếng Anh") { screen = Screen.VocabTyping },
            ),
            onBack = { screen = Screen.Home },
        )
        Screen.VocabFlash -> VocabFlashcardScreen(onBack = { screen = Screen.Vocab })
        Screen.VocabMatch -> VocabMatchScreen(onBack = { screen = Screen.Vocab })
        Screen.VocabTyping -> VocabTypingScreen(onBack = { screen = Screen.Vocab })
        is Screen.Questions -> QuestionPickerScreen(
            initialTopicId = s.topicId,
            onBack = { screen = Screen.Home },
            onContinue = { screen = Screen.Chunks(it.id) },
        )
        is Screen.Chunks -> ChunkPickerScreen(
            question = ContentRepository.question(s.questionId)!!,
            onBack = { screen = Screen.Questions() },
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
                onBack = { screen = Screen.Build(s.questionId, s.chunkIds) },
                onDone = { text, _ ->
                    CardStore(context).addChunks(picked, LocalDate.now(XpStreak.VN))
                    SessionResultStore(context).add(SessionRules.result(q.id, text, picked, games.toList(), LocalDate.now(XpStreak.VN).toString()))
                    screen = Screen.Home
                },
            )
        }
    }
}
