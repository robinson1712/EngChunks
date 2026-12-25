package com.example.studyheros.ui

import androidx.activity.compose.BackHandler
import com.example.studyheros.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.studyheros.ui.components.FunNavBar
import com.example.studyheros.ui.components.NavItem
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalContext
import com.example.studyheros.data.AppScope
import com.example.studyheros.data.CardStore
import com.example.studyheros.ui.common.ScreenScope
import kotlinx.coroutines.launch
import com.example.studyheros.data.ProgressStore
import com.example.studyheros.data.SessionResultStore
import com.example.studyheros.data.SessionStore
import com.example.studyheros.domain.LessonRun
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.domain.SessionRules
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.studyheros.data.ContentRepository
import com.example.studyheros.ui.chunks.ChunkPickerScreen
import com.example.studyheros.ui.home.HomeScreen
import com.example.studyheros.ui.games.FillBlankGameScreen
import com.example.studyheros.ui.games.MatchGameScreen
import com.example.studyheros.ui.games.SentenceBuildGameScreen
import com.example.studyheros.ui.notebook.NotebookScreen
import com.example.studyheros.ui.profile.ProfileScreen
import com.example.studyheros.ui.review.ReviewScreen
import com.example.studyheros.ui.vocab.VocabFlashcardScreen
import com.example.studyheros.ui.vocab.VocabLessonScreen
import com.example.studyheros.ui.vocab.VocabLessonsScreen
import com.example.studyheros.ui.vocab.VocabHubScreen
import com.example.studyheros.ui.vocab.VocabMode
import com.example.studyheros.ui.vocab.VocabMatchScreen
import com.example.studyheros.ui.vocab.VocabTypingScreen
import com.example.studyheros.ui.speaking.SpeakingScreen
import com.example.studyheros.ui.questions.QuestionPickerScreen
import com.example.studyheros.ui.result.LessonResultScreen

sealed interface Screen {
    data object Home : Screen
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
    data class Questions(val topicId: String? = null) : Screen
    data class Chunks(val questionId: String) : Screen
    data class Match(val questionId: String, val chunkIds: List<String>) : Screen
    data class FillBlank(val questionId: String, val chunkIds: List<String>) : Screen
    data class Build(val questionId: String, val chunkIds: List<String>) : Screen
    data class Speak(val questionId: String, val chunkIds: List<String>) : Screen
    data class Result(val questionId: String, val scores: List<Int?>) : Screen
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

/** Dạng chuỗi của mọi màn, để giữ màn đang mở khi xoay màn hình hoặc hệ thống tạm huỷ Activity. */
fun Screen.route(): String = encode() ?: when (this) {
    Screen.Home -> "Home"
    Screen.Profile -> "Profile"
    Screen.Notebook -> "Notebook"
    Screen.Review -> "Review"
    Screen.Vocab -> "Vocab"
    Screen.VocabLessons -> "VocabLessons"
    is Screen.VocabLesson -> "VocabLesson|$lesson"
    is Screen.VocabFlash -> "VocabFlash|${lesson ?: ""}"
    is Screen.VocabMatch -> "VocabMatch|${lesson ?: ""}"
    is Screen.VocabTyping -> "VocabTyping|${lesson ?: ""}"
    is Screen.Questions -> "Questions|${topicId ?: ""}"
    is Screen.Result -> "Result|$questionId|${scores.joinToString(",") { (it ?: -1).toString() }}"
    else -> "Home"
}

fun screenFromRoute(r: String): Screen {
    decodeScreen(r)?.let { return it }
    val p = r.split('|')
    val arg = p.getOrNull(1).orEmpty()
    return when (p[0]) {
        "Profile" -> Screen.Profile
        "Notebook" -> Screen.Notebook
        "Review" -> Screen.Review
        "Vocab" -> Screen.Vocab
        "VocabLessons" -> Screen.VocabLessons
        "VocabLesson" -> arg.toIntOrNull()?.let { Screen.VocabLesson(it) } ?: Screen.VocabLessons
        "VocabFlash" -> Screen.VocabFlash(arg.toIntOrNull())
        "VocabMatch" -> Screen.VocabMatch(arg.toIntOrNull())
        "VocabTyping" -> Screen.VocabTyping(arg.toIntOrNull())
        "Questions" -> Screen.Questions(arg.ifEmpty { null })
        "Result" -> Screen.Result(arg, p.getOrNull(2).orEmpty().split(',').filter { it.isNotEmpty() }.map { s -> s.toInt().takeIf { it >= 0 } })
        else -> Screen.Home
    }
}

private val ScreenSaver = androidx.compose.runtime.saveable.Saver<androidx.compose.runtime.MutableState<Screen>, String>(
    save = { it.value.route() },
    restore = { mutableStateOf(screenFromRoute(it)) },
)

private fun backTarget(s: Screen): Screen = when (s) {
    is Screen.VocabFlash -> s.lesson?.let { Screen.VocabLesson(it) } ?: Screen.Vocab
    is Screen.VocabMatch -> s.lesson?.let { Screen.VocabLesson(it) } ?: Screen.Vocab
    is Screen.VocabTyping -> s.lesson?.let { Screen.VocabLesson(it) } ?: Screen.Vocab
    is Screen.VocabLesson -> Screen.VocabLessons
    Screen.VocabLessons -> Screen.Vocab
    else -> Screen.Home
}

// shortcut: state-based navigation (no back stack, not saved on process death); move to navigation-compose when screens > ~8.
@Composable
fun AppRoot(startOnReview: Boolean = false) {
    val store = SessionStore(LocalContext.current)
    // tắt app giữa bài thì mở lại đúng bài; đã rời bài về Trang chủ thì mở Trang chủ (có thẻ tiếp tục)
    // rememberSaveable: xoay màn hình vẫn ở đúng màn đang mở
    var screen by androidx.compose.runtime.saveable.rememberSaveable(saver = ScreenSaver) {
        mutableStateOf(if (startOnReview) Screen.Review else store.inLesson.takeIf { it }?.let { decodeScreen(store.saved) } ?: Screen.Home)
    }
    val context = LocalContext.current
    // kết quả và điểm từng bài của lượt hiện tại, ghi theo vị trí bài nên làm lại không cộng dư
    var run by remember { mutableStateOf(LessonRun()) }
    LaunchedEffect(screen) {
        val code = screen.encode()
        if (code != null) store.saved = code
        else if (screen is Screen.Result) store.saved = null // học xong thì không còn bài dở
        store.inLesson = code != null
    }
    // Vào học là tính streak: bỏ dở giữa chừng vẫn giữ chuỗi ngày.
    val inLesson = screen is Screen.Match || screen is Screen.FillBlank || screen is Screen.Build || screen is Screen.Speak
    LaunchedEffect(inLesson) { if (inLesson) AppScope.launch { ProgressStore(context).record(0) } }
    BackHandler(enabled = screen !is Screen.Home) { screen = backTarget(screen) }
    val tabs = listOf(
        Tab(Screen.Home, "Trang chủ", R.drawable.ic_home, Color(0xFF3B82F6)),
        Tab(Screen.Vocab, "Từ vựng", R.drawable.ic_book, Color(0xFF8B5CF6)),
        Tab(Screen.Review, "Ôn tập", R.drawable.ic_review, Color(0xFF22B573)),
        Tab(Screen.Notebook, "Sổ tay", R.drawable.ic_bookmark, Color(0xFFFF8A3D)),
        Tab(Screen.Profile, "Hồ sơ", R.drawable.ic_person, Color(0xFFF0508C)),
    )
    val showBar = tabs.any { it.screen == screen }
    Column(Modifier.fillMaxSize()) {
    // Thanh điều hướng đã chừa vùng hệ thống nên màn bên trong không chừa lần nữa.
    Box(Modifier.weight(1f).then(if (showBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) {
    // mỗi lần mở một màn là một phạm vi ViewModel riêng (key: đổi màn thì tạo phạm vi mới)
    key(screen) { ScreenScope {
    when (val s = screen) {
        Screen.Home -> HomeScreen(
            onOpenTopic = { screen = Screen.Questions(it) },
            onContinue = { decodeScreen(store.saved)?.let { screen = it } },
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
                VocabMode("📖", "Học theo bài", "Mỗi bài ~20 từ, rải đều chữ cái đầu") { screen = Screen.VocabLessons },
                VocabMode("🃏", "Flashcard", "Xem từ, lật xem nghĩa, tự chấm nhớ/chưa nhớ") { screen = Screen.VocabFlash() },
                VocabMode("🔗", "Nối từ", "Nối từ tiếng Anh với nghĩa, 5 cặp mỗi vòng") { screen = Screen.VocabMatch() },
                VocabMode("⌨️", "Gõ chữ", "Thấy nghĩa tiếng Việt, gõ từ tiếng Anh") { screen = Screen.VocabTyping() },
            ),
            onBack = { screen = Screen.Home },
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
        is Screen.Questions -> QuestionPickerScreen(
            initialTopicId = s.topicId,
            onBack = { screen = Screen.Home },
            onContinue = { screen = Screen.Chunks(it.id) },
        )
        is Screen.Chunks -> ChunkPickerScreen(
            question = ContentRepository.question(s.questionId)!!,
            onBack = { screen = Screen.Questions() },
            onContinue = { run = LessonRun(); screen = Screen.Match(s.questionId, it.map { c -> c.id }) },
        )
        is Screen.Match -> MatchGameScreen(
            chunks = ContentRepository.chunks(ContentRepository.question(s.questionId)!!).filter { it.id in s.chunkIds },
            onBack = { screen = Screen.Chunks(s.questionId) },
            onFinish = { ok, score -> run = run.finishGame(0, ok, score); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            onSkip = { run = run.skip(0); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            failAfter = LessonScore.MAX_MISTAKES,
        )
        is Screen.FillBlank -> FillBlankGameScreen(
            chunks = ContentRepository.chunks(ContentRepository.question(s.questionId)!!).filter { it.id in s.chunkIds },
            onBack = { screen = Screen.Match(s.questionId, s.chunkIds) },
            onFinish = { ok, score -> run = run.finishGame(1, ok, score); screen = Screen.Build(s.questionId, s.chunkIds) },
            onSkip = { run = run.skip(1); screen = Screen.Build(s.questionId, s.chunkIds) },
        )
        is Screen.Build -> SentenceBuildGameScreen(
            chunks = ContentRepository.chunks(ContentRepository.question(s.questionId)!!).filter { it.id in s.chunkIds },
            onBack = { screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            onFinish = { ok, score -> run = run.finishGame(2, ok, score); screen = Screen.Speak(s.questionId, s.chunkIds) },
            onSkip = { run = run.skip(2); screen = Screen.Speak(s.questionId, s.chunkIds) },
        )
        is Screen.Speak -> {
            val q = ContentRepository.question(s.questionId)!!
            val picked = ContentRepository.chunks(q).filter { it.id in s.chunkIds }
            fun finishSession(text: String, speakScore: Int?) {
                val done = run.finishSpeaking(speakScore)
                run = done
                val result = SessionRules.result(q.id, text, picked, done.gameResults, LocalDate.now(XpStreak.VN).toString(), done.scores)
                // ghi ở phạm vi app: rời màn kết quả ngay vẫn lưu đủ
                AppScope.launch {
                    CardStore(context).addChunks(picked, LocalDate.now(XpStreak.VN))
                    SessionResultStore(context).add(result)
                    ProgressStore(context).record(result.xp)
                }
                screen = Screen.Result(q.id, done.scores)
            }
            SpeakingScreen(
                chunks = picked,
                onBack = { screen = Screen.Build(s.questionId, s.chunkIds) },
                onSkip = { finishSession("", null) },
                onDone = { said -> finishSession(said.joinToString(" "), LessonScore.speaking(picked.map { it.example }, said)) },
            )
        }
        is Screen.Result -> LessonResultScreen(
            question = ContentRepository.question(s.questionId)?.text.orEmpty(),
            scores = s.scores,
            onHome = { screen = Screen.Home },
            onNextQuestion = { screen = Screen.Questions(ContentRepository.question(s.questionId)?.topicId) },
        )
    }
    }
    } }
    if (showBar) FunNavBar(tabs.map { t -> NavItem(t.label, t.icon, t.color, t.screen == screen) { screen = t.screen } })
    }
}

private class Tab(val screen: Screen, val label: String, val icon: Int, val color: Color)
