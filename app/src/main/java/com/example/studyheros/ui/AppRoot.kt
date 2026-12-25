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
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.ui.common.ScreenScope
import kotlinx.coroutines.launch
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.SessionResultStore
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonSession
import com.example.studyheros.domain.LessonStep
import com.example.studyheros.ui.lesson.LessonViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import com.example.studyheros.domain.LessonRun
import com.example.studyheros.domain.LessonScore
import com.example.studyheros.domain.SessionRules
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.domain.model.Question
import com.example.studyheros.data.repository.UserRepository
import com.example.studyheros.data.local.LastAnswer
import com.example.studyheros.data.local.LastAnswerStore
import com.example.studyheros.ui.admin.AdminScreen
import com.example.studyheros.ui.leaderboard.LeaderboardScreen
import com.example.studyheros.ui.admin.LessonEditScreen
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
    /** Quản lý bài học (chỉ admin). */
    data object Leaderboard : Screen
    data object Admin : Screen
    /** Thêm ([questionId] = null) hoặc sửa câu hỏi (chỉ admin). */
    data class AdminEdit(val questionId: String? = null) : Screen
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
    Screen.Leaderboard -> "Leaderboard"
    Screen.Admin -> "Admin"
    is Screen.AdminEdit -> "AdminEdit|${questionId ?: ""}"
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
        "Leaderboard" -> Screen.Leaderboard
        "Admin" -> Screen.Admin
        "AdminEdit" -> Screen.AdminEdit(arg.ifEmpty { null })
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
    Screen.Leaderboard -> Screen.Home
    Screen.Admin -> Screen.Profile
    is Screen.AdminEdit -> Screen.Admin
    else -> Screen.Home
}

/** Màn ứng với bước của lượt học dở; null nếu câu hỏi không còn mở được. */
fun LessonSession.toScreen(): Screen? {
    if (ContentRepository.question(questionId) == null) return null
    return when (step) {
        LessonStep.CHUNKS -> Screen.Chunks(questionId)
        LessonStep.MATCH -> Screen.Match(questionId, chunkIds)
        LessonStep.FILL_BLANK -> Screen.FillBlank(questionId, chunkIds)
        LessonStep.BUILD -> Screen.Build(questionId, chunkIds)
        LessonStep.SPEAK -> Screen.Speak(questionId, chunkIds)
    }
}

/** Màn điều hướng chính. Lượt học đang dở do [LessonViewModel] giữ và ghi vào database (bảng lesson_session). */
@Composable
fun AppRoot(startOnReview: Boolean = false) {
    // mỗi tài khoản một LessonViewModel (AppRoot được dựng lại khi đổi tài khoản)
    val lesson: LessonViewModel = viewModel(key = "lesson-" + AccountScope.owner(AuthRepository.account))
    val loaded by lesson.loaded.collectAsState()
    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    AppContent(lesson, startOnReview)
}

@Composable
private fun AppContent(lesson: LessonViewModel, startOnReview: Boolean) {
    val session by lesson.session.collectAsState()
    // tắt app giữa bài thì mở lại đúng bài; đã rời bài về Trang chủ thì mở Trang chủ (có thẻ tiếp tục)
    // rememberSaveable: xoay màn hình vẫn ở đúng màn đang mở
    var screen by androidx.compose.runtime.saveable.rememberSaveable(saver = ScreenSaver) {
        mutableStateOf(if (startOnReview) Screen.Review else session?.takeIf { it.inLesson }?.toScreen() ?: Screen.Home)
    }
    val context = LocalContext.current
    // Vào học là tính streak: bỏ dở giữa chừng vẫn giữ chuỗi ngày.
    val inLesson = screen is Screen.Match || screen is Screen.FillBlank || screen is Screen.Build || screen is Screen.Speak
    LaunchedEffect(inLesson) { if (inLesson) AppScope.launch { ProgressStore(context).record(0) } }
    LaunchedEffect(screen) { lesson.setInLesson(screen.encode() != null) }
    BackHandler(enabled = screen !is Screen.Home) { screen = backTarget(screen) }
    val tabs = listOf(
        Tab(Screen.Home, "Trang chủ", R.drawable.ic_home, Color(0xFF3B82F6)),
        Tab(Screen.Vocab, "Từ vựng", R.drawable.ic_book, Color(0xFF8B5CF6)),
        Tab(Screen.Review, "Ôn tập", R.drawable.ic_review, Color(0xFF22B573)),
        Tab(Screen.Notebook, "Sổ tay", R.drawable.ic_bookmark, Color(0xFFFF8A3D)),
        Tab(Screen.Profile, "Hồ sơ", R.drawable.ic_person, Color(0xFFF0508C)),
    )
    val showBar = tabs.any { it.screen == screen }
    // câu hỏi và cụm của màn học hiện tại; câu bị ẩn giữa chừng thì về Trang chủ
    val lessonQuestion = when (val s = screen) {
        is Screen.Chunks -> s.questionId
        is Screen.Match -> s.questionId
        is Screen.FillBlank -> s.questionId
        is Screen.Build -> s.questionId
        is Screen.Speak -> s.questionId
        else -> null
    }?.let(ContentRepository::question)
    if (screen.encode() != null && lessonQuestion == null) { LaunchedEffect(Unit) { screen = Screen.Home }; return }
    // màn quản lý chỉ dành cho admin (bị bỏ quyền khi đang mở thì về Hồ sơ)
    if ((screen is Screen.Admin || screen is Screen.AdminEdit) && !UserRepository.isAdmin) { LaunchedEffect(Unit) { screen = Screen.Profile }; return }
    fun picked(ids: List<String>) = ContentRepository.chunks(lessonQuestion!!).filter { it.id in ids }
    // tiến độ trong bài: chỉ dùng khi lượt dở đúng là bài đang mở
    fun progressFor(step: LessonStep) = session?.takeIf { it.step == step && it.questionId == lessonQuestion?.id }?.progress ?: GameProgress()

    Column(Modifier.fillMaxSize()) {
    // Thanh điều hướng đã chừa vùng hệ thống nên màn bên trong không chừa lần nữa.
    Box(Modifier.weight(1f).then(if (showBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier)) {
    // mỗi lần mở một màn là một phạm vi ViewModel riêng (key: đổi màn thì tạo phạm vi mới)
    key(screen) { ScreenScope {
    when (val s = screen) {
        Screen.Home -> HomeScreen(
            onOpenTopic = { screen = Screen.Questions(it) },
            onContinue = { session?.toScreen()?.let { screen = it } },
            onOpenProfile = { screen = Screen.Profile },
            onOpenNotebook = { screen = Screen.Notebook },
            onOpenReview = { screen = Screen.Review },
            onOpenVocab = { screen = Screen.Vocab },
            onOpenLeaderboard = { screen = Screen.Leaderboard },
        )
        Screen.Leaderboard -> LeaderboardScreen(onBack = { screen = Screen.Home }, onLogin = { screen = Screen.Profile })
        Screen.Profile -> ProfileScreen(onBack = { screen = Screen.Home }, onOpenAdmin = { screen = Screen.Admin })
        Screen.Admin -> AdminScreen(onBack = { screen = Screen.Profile }, onEdit = { screen = Screen.AdminEdit(it) })
        is Screen.AdminEdit -> LessonEditScreen(s.questionId, onDone = { screen = Screen.Admin })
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
            onContinue = { lesson.openQuestion(it.id); screen = Screen.Chunks(it.id) },
        )
        is Screen.Chunks -> ChunkPickerScreen(
            question = lessonQuestion!!,
            onBack = { screen = Screen.Questions(lessonQuestion.topicId) },
            onContinue = { val ids = it.map { c -> c.id }; lesson.startGames(s.questionId, ids); screen = Screen.Match(s.questionId, ids) },
        )
        is Screen.Match -> MatchGameScreen(
            chunks = picked(s.chunkIds),
            onBack = { lesson.goTo(LessonStep.CHUNKS); screen = Screen.Chunks(s.questionId) },
            onFinish = { ok, score -> lesson.finishGame(0, ok, score, LessonStep.FILL_BLANK); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            onSkip = { lesson.skip(0, LessonStep.FILL_BLANK); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            failAfter = LessonScore.MAX_MISTAKES,
            progress = progressFor(LessonStep.MATCH),
            onProgress = { lesson.saveProgress(LessonStep.MATCH, it) },
        )
        is Screen.FillBlank -> FillBlankGameScreen(
            chunks = picked(s.chunkIds),
            onBack = { lesson.goTo(LessonStep.MATCH); screen = Screen.Match(s.questionId, s.chunkIds) },
            onFinish = { ok, score -> lesson.finishGame(1, ok, score, LessonStep.BUILD); screen = Screen.Build(s.questionId, s.chunkIds) },
            onSkip = { lesson.skip(1, LessonStep.BUILD); screen = Screen.Build(s.questionId, s.chunkIds) },
            progress = progressFor(LessonStep.FILL_BLANK),
            onProgress = { lesson.saveProgress(LessonStep.FILL_BLANK, it) },
        )
        is Screen.Build -> SentenceBuildGameScreen(
            chunks = picked(s.chunkIds),
            onBack = { lesson.goTo(LessonStep.FILL_BLANK); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            onFinish = { ok, score -> lesson.finishGame(2, ok, score, LessonStep.SPEAK); screen = Screen.Speak(s.questionId, s.chunkIds) },
            onSkip = { lesson.skip(2, LessonStep.SPEAK); screen = Screen.Speak(s.questionId, s.chunkIds) },
            progress = progressFor(LessonStep.BUILD),
            onProgress = { lesson.saveProgress(LessonStep.BUILD, it) },
        )
        is Screen.Speak -> {
            val chunks = picked(s.chunkIds)
            // AppContent đã đưa về Home nếu câu hỏi bị xoá/ẩn; dự phòng bằng câu hỏi rỗng
            val question = ContentRepository.question(s.questionId) ?: Question(s.questionId, "", "", s.chunkIds)
            fun finishSession(text: String, speakScore: Int?) {
                LastAnswerStore.save(context, LastAnswer(s.questionId, text, s.chunkIds))
                screen = Screen.Result(s.questionId, lesson.finish(text, speakScore, chunks))
            }
            SpeakingScreen(
                question = question,
                chunks = chunks,
                onBack = { lesson.goTo(LessonStep.BUILD); screen = Screen.Build(s.questionId, s.chunkIds) },
                onSkip = { finishSession("", null) },
                // lịch sử lưu câu tự trả lời (để đếm cụm đã dùng); điểm nói chấm theo phần đọc mẫu
                onDone = { r -> finishSession(r.answer, LessonScore.speaking(chunks.map { it.example }, r.readings)) },
                progress = progressFor(LessonStep.SPEAK),
                onProgress = { lesson.saveProgress(LessonStep.SPEAK, it) },
            )
        }
        is Screen.Result -> LessonResultScreen(
            questionId = s.questionId,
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
