package com.example.studyheros.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import com.example.studyheros.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.studyheros.ui.components.FunNavBar
import com.example.studyheros.ui.components.NavItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import com.example.studyheros.ui.common.ScreenScope
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.FullPractice
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonSession
import com.example.studyheros.domain.LessonStep
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.ui.lesson.LessonViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import com.example.studyheros.domain.LessonScore
import androidx.compose.runtime.mutableStateOf
import com.example.studyheros.ui.admin.AdminScreen
import com.example.studyheros.ui.leaderboard.LeaderboardScreen
import com.example.studyheros.ui.admin.LessonEditScreen
import com.example.studyheros.ui.chunks.ChunkPickerScreen
import com.example.studyheros.ui.home.HomeScreen
import com.example.studyheros.ui.games.FillBlankGameScreen
import com.example.studyheros.ui.games.MatchGameScreen
import com.example.studyheros.ui.games.SentenceBuildGameScreen
import com.example.studyheros.ui.notebook.NotebookScreen
import com.example.studyheros.ui.notebook.CardPickScreen
import com.example.studyheros.ui.notebook.NotebookFilter
import com.example.studyheros.domain.CardStudy
import com.example.studyheros.ui.profile.ProfileScreen
import com.example.studyheros.ui.review.ReviewHubScreen
import com.example.studyheros.ui.review.ReviewScreen
import com.example.studyheros.ui.review.VocabPickScreen
import com.example.studyheros.ui.vocab.DeckMode
import com.example.studyheros.ui.vocab.FlashDeckScreen
import com.example.studyheros.ui.vocab.FlashTopicsScreen
import com.example.studyheros.ui.vocab.MyLessonEditScreen
import com.example.studyheros.ui.vocab.MyLessonsScreen
import com.example.studyheros.ui.vocab.VocabFlashcardScreen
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
    /** Học thẻ trong Sổ tay: chọn thẻ và cách học; [ids] = thẻ chọn sẵn. */
    data class CardPick(val ids: List<String> = emptyList()) : Screen
    /** Ôn tập: chọn nhánh app gợi ý hoặc từ tự chọn. */
    data object Review : Screen
    data class ReviewSession(val mode: ReviewMode) : Screen
    /** Chọn từ vựng muốn ôn. */
    data object VocabPick : Screen
    /** Flash card: chọn ôn theo chủ đề hoặc bài học của bạn. */
    data object Vocab : Screen
    data object FlashTopics : Screen
    data object MyLessons : Screen
    /** Thêm ([lessonId] = null) hoặc sửa bài học tự tạo. */
    data class MyLessonEdit(val lessonId: String? = null) : Screen
    /** Danh sách từ của một chủ đề hoặc bài học tự tạo, và các cách luyện. */
    data class Deck(val deck: FlashDeck) : Screen
    data class VocabFlash(val deck: FlashDeck) : Screen
    data class VocabMatch(val deck: FlashDeck) : Screen
    data class VocabTyping(val deck: FlashDeck) : Screen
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

/** [hasQuestion]: câu hỏi còn mở được không (bài bị ẩn/xoá thì không khôi phục). */
fun decodeScreen(s: String?, hasQuestion: (String) -> Boolean): Screen? {
    val p = s?.split('|') ?: return null
    if (p.size != 3 || !hasQuestion(p[1])) return null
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
    is Screen.CardPick -> "CardPick|${ids.joinToString(",")}"
    Screen.Review -> "Review"
    is Screen.ReviewSession -> "ReviewSession|${mode.name}"
    Screen.VocabPick -> "VocabPick"
    Screen.Vocab -> "Vocab"
    Screen.FlashTopics -> "FlashTopics"
    Screen.MyLessons -> "MyLessons"
    is Screen.MyLessonEdit -> "MyLessonEdit|${lessonId ?: ""}"
    is Screen.Deck -> "Deck|${deck.encode()}"
    is Screen.VocabFlash -> "VocabFlash|${deck.encode()}"
    is Screen.VocabMatch -> "VocabMatch|${deck.encode()}"
    is Screen.VocabTyping -> "VocabTyping|${deck.encode()}"
    is Screen.Questions -> "Questions|${topicId ?: ""}"
    is Screen.Result -> "Result|$questionId|${scores.joinToString(",") { (it ?: -1).toString() }}"
    Screen.Leaderboard -> "Leaderboard"
    Screen.Admin -> "Admin"
    is Screen.AdminEdit -> "AdminEdit|${questionId ?: ""}"
    else -> "Home"
}

fun screenFromRoute(r: String, hasQuestion: (String) -> Boolean): Screen {
    decodeScreen(r, hasQuestion)?.let { return it }
    val p = r.split('|')
    val arg = p.getOrNull(1).orEmpty()
    fun deck(open: (FlashDeck) -> Screen) = FlashDeck.decode(arg)?.let(open) ?: Screen.Vocab
    return when (p[0]) {
        "Profile" -> Screen.Profile
        "Notebook" -> Screen.Notebook
        "CardPick" -> Screen.CardPick(arg.split(',').filter { it.isNotEmpty() })
        "Review" -> Screen.Review
        "ReviewSession" -> Screen.ReviewSession(ReviewMode.of(arg))
        "VocabPick" -> Screen.VocabPick
        "Vocab" -> Screen.Vocab
        "FlashTopics" -> Screen.FlashTopics
        "MyLessons" -> Screen.MyLessons
        "MyLessonEdit" -> Screen.MyLessonEdit(arg.ifEmpty { null })
        "Deck" -> deck { Screen.Deck(it) }
        "VocabFlash" -> deck { Screen.VocabFlash(it) }
        "VocabMatch" -> deck { Screen.VocabMatch(it) }
        "VocabTyping" -> deck { Screen.VocabTyping(it) }
        "Questions" -> Screen.Questions(arg.ifEmpty { null })
        "Result" -> Screen.Result(arg, p.getOrNull(2).orEmpty().split(',').filter { it.isNotEmpty() }.map { s -> s.toInt().takeIf { it >= 0 } })
        "Leaderboard" -> Screen.Leaderboard
        "Admin" -> Screen.Admin
        "AdminEdit" -> Screen.AdminEdit(arg.ifEmpty { null })
        else -> Screen.Home
    }
}

private fun screenSaver(hasQuestion: (String) -> Boolean) = androidx.compose.runtime.saveable.Saver<androidx.compose.runtime.MutableState<Screen>, String>(
    save = { it.value.route() },
    restore = { mutableStateOf(screenFromRoute(it, hasQuestion)) },
)

/** Màn bài tự tạo ứng với [questionId] của lượt học; null nếu là câu hỏi của chủ đề. */
private fun ownDeck(questionId: String): Screen? = FullPractice.lessonId(questionId)?.let { Screen.Deck(FlashDeck.Mine(it)) }

/** Màn chọn cách học của [deck]: thẻ Sổ tay thì về màn chọn thẻ với đúng các thẻ đó. */
private fun deckHome(deck: FlashDeck): Screen = if (deck is FlashDeck.Cards) Screen.CardPick(deck.ids) else Screen.Deck(deck)

/** Màn thuộc luồng học thẻ: còn ở trong luồng này thì giữ bộ lọc Sổ tay để lùi về. */
private fun Screen.inCardStudy(): Boolean = when (this) {
    is Screen.CardPick -> true
    is Screen.VocabMatch -> deck is FlashDeck.Cards
    is Screen.VocabTyping -> deck is FlashDeck.Cards
    is Screen.Match -> questionId == CardStudy.QUESTION_ID
    is Screen.FillBlank -> questionId == CardStudy.QUESTION_ID
    is Screen.Build -> questionId == CardStudy.QUESTION_ID
    is Screen.Speak -> questionId == CardStudy.QUESTION_ID
    else -> false
}

private fun backTarget(s: Screen): Screen = when (s) {
    is Screen.VocabFlash -> deckHome(s.deck)
    is Screen.VocabMatch -> deckHome(s.deck)
    is Screen.VocabTyping -> deckHome(s.deck)
    is Screen.CardPick -> Screen.Notebook
    // thẻ đã được chọn ở Sổ tay nên trò đầu lùi về đó, không qua màn chọn cụm của chủ đề
    is Screen.Match -> if (s.questionId == CardStudy.QUESTION_ID) Screen.CardPick(s.chunkIds) else Screen.Home
    is Screen.Deck -> if (s.deck is FlashDeck.Mine) Screen.MyLessons else Screen.FlashTopics
    is Screen.MyLessonEdit -> s.lessonId?.let { Screen.Deck(FlashDeck.Mine(it)) } ?: Screen.MyLessons
    Screen.FlashTopics, Screen.MyLessons -> Screen.Vocab
    is Screen.ReviewSession, Screen.VocabPick -> Screen.Review
    Screen.Leaderboard -> Screen.Home
    // Ôn luyện toàn diện mở từ bài tự tạo nên lùi về đúng bài đó
    is Screen.Chunks -> ownDeck(s.questionId) ?: Screen.Home
    is Screen.Result -> if (s.questionId == CardStudy.QUESTION_ID) Screen.Notebook else ownDeck(s.questionId) ?: Screen.Home
    Screen.Admin -> Screen.Profile
    is Screen.AdminEdit -> Screen.Admin
    else -> Screen.Home
}

/** Màn ứng với bước của lượt học dở; null nếu câu hỏi không còn mở được. */
fun LessonSession.toScreen(hasQuestion: (String) -> Boolean): Screen? {
    if (!hasQuestion(questionId)) return null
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
    val app: AppViewModel = viewModel()
    // mỗi tài khoản một LessonViewModel (AppRoot được dựng lại khi đổi tài khoản)
    val lesson: LessonViewModel = viewModel(key = "lesson-" + AccountScope.owner(app.account))
    val loaded by lesson.loaded.collectAsState()
    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    AppContent(app, lesson, startOnReview)
}

@Composable
private fun AppContent(app: AppViewModel, lesson: LessonViewModel, startOnReview: Boolean) {
    val session by lesson.session.collectAsState()
    val hasQuestion: (String) -> Boolean = { lesson.question(it) != null }
    val scope = rememberCoroutineScope()
    // tắt app giữa bài thì mở lại đúng bài; đã rời bài về Trang chủ thì mở Trang chủ (có thẻ tiếp tục)
    // rememberSaveable: xoay màn hình vẫn ở đúng màn đang mở
    var screen by androidx.compose.runtime.saveable.rememberSaveable(saver = screenSaver(hasQuestion)) {
        mutableStateOf(if (startOnReview) Screen.ReviewSession(ReviewMode.SMART) else session?.takeIf { it.inLesson }?.toScreen(hasQuestion) ?: Screen.Home)
    }
    // Vào học là tính streak: bỏ dở giữa chừng vẫn giữ chuỗi ngày.
    val inLesson = screen is Screen.Match || screen is Screen.FillBlank || screen is Screen.Build || screen is Screen.Speak
    LaunchedEffect(inLesson) { if (inLesson) lesson.markStudiedToday() }
    LaunchedEffect(screen) { lesson.setInLesson(screen.encode() != null) }
    // bộ lọc Sổ tay lúc bấm "Học thẻ"; rời luồng học thẻ sang chỗ khác thì mở Sổ tay với bộ lọc mới như thường
    var notebookFilter by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(NotebookFilter()) }
    LaunchedEffect(screen) { if (screen != Screen.Notebook && !screen.inCardStudy()) notebookFilter = NotebookFilter() }
    BackHandler(enabled = screen !is Screen.Home) { screen = backTarget(screen) }
    val tabs = listOf(
        Tab(Screen.Home, "Trang chủ", R.drawable.ic_home, Color(0xFF3B82F6)),
        Tab(Screen.Vocab, "Flash card", R.drawable.ic_book, Color(0xFF8B5CF6)),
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
    }?.let(lesson::question)
    if (screen.encode() != null && lessonQuestion == null) { LaunchedEffect(Unit) { screen = Screen.Home }; return }
    // màn quản lý chỉ dành cho admin (bị bỏ quyền khi đang mở thì về Hồ sơ)
    if ((screen is Screen.Admin || screen is Screen.AdminEdit) && !app.isAdmin) { LaunchedEffect(Unit) { screen = Screen.Profile }; return }
    fun picked(ids: List<String>) = lesson.chunks(lessonQuestion!!, ids)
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
            onContinue = { session?.toScreen(hasQuestion)?.let { screen = it } },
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
        Screen.Notebook -> NotebookScreen(
            onBack = { screen = Screen.Home },
            onStudy = { notebookFilter = it; screen = Screen.CardPick() },
            initialFilter = notebookFilter,
        )
        is Screen.CardPick -> CardPickScreen(
            initialFilter = notebookFilter,
            initialPicked = s.ids,
            onTyping = { screen = Screen.VocabTyping(FlashDeck.Cards(it)) },
            onMatch = { screen = Screen.VocabMatch(FlashDeck.Cards(it)) },
            onPractice = { ids -> scope.launch { if (lesson.openCards(ids)) screen = Screen.Match(CardStudy.QUESTION_ID, ids) } },
            onBack = { screen = backTarget(s) },
        )
        Screen.Review -> ReviewHubScreen(
            onStart = { screen = Screen.ReviewSession(it) },
            onPick = { screen = Screen.VocabPick },
            onLockScreen = { screen = Screen.Profile },
            onBack = { screen = Screen.Home },
        )
        is Screen.ReviewSession -> ReviewScreen(s.mode, onBack = { screen = backTarget(s) })
        Screen.VocabPick -> VocabPickScreen(onStart = { screen = Screen.ReviewSession(ReviewMode.PICKED) }, onBack = { screen = backTarget(s) })
        Screen.Vocab -> VocabHubScreen(
            modes = listOf(
                VocabMode("📚", "Ôn theo chủ đề", "Từ và cụm trong các chủ đề bài học") { screen = Screen.FlashTopics },
                VocabMode("📝", "Bài học của bạn", "Tự thêm bài học với các từ bạn muốn nhớ") { screen = Screen.MyLessons },
            ),
            onBack = { screen = Screen.Home },
        )
        Screen.FlashTopics -> FlashTopicsScreen(onOpen = { screen = Screen.Deck(it) }, onBack = { screen = backTarget(s) })
        Screen.MyLessons -> MyLessonsScreen(onOpen = { screen = Screen.Deck(it) }, onAdd = { screen = Screen.MyLessonEdit() }, onBack = { screen = backTarget(s) })
        is Screen.MyLessonEdit -> MyLessonEditScreen(s.lessonId, onSaved = { lesson.myLessonChanged(it); screen = Screen.Deck(FlashDeck.Mine(it)) }, onBack = { screen = backTarget(s) })
        is Screen.Deck -> FlashDeckScreen(
            deck = s.deck,
            onMode = {
                screen = when (it) {
                    DeckMode.MATCH -> Screen.VocabMatch(s.deck)
                    DeckMode.TYPING -> Screen.VocabTyping(s.deck)
                    DeckMode.FLIP -> Screen.VocabFlash(s.deck)
                }
            },
            onEdit = { screen = Screen.MyLessonEdit(it) },
            onPractice = { id -> scope.launch { if (lesson.openMine(id)) screen = Screen.Chunks(FullPractice.questionId(id)) } },
            onDeleted = lesson::myLessonChanged,
            onBack = { screen = backTarget(s) },
        )
        is Screen.VocabFlash -> VocabFlashcardScreen(s.deck, onBack = { screen = backTarget(s) })
        is Screen.VocabMatch -> VocabMatchScreen(s.deck, onBack = { screen = backTarget(s) })
        is Screen.VocabTyping -> VocabTypingScreen(s.deck, onBack = { screen = backTarget(s) })
        is Screen.Questions -> QuestionPickerScreen(
            initialTopicId = s.topicId,
            onBack = { screen = Screen.Home },
            onContinue = { lesson.openQuestion(it.id); screen = Screen.Chunks(it.id) },
        )
        is Screen.Chunks -> ChunkPickerScreen(
            question = lessonQuestion!!,
            chunks = lesson.chunks(lessonQuestion),
            onBack = { screen = ownDeck(s.questionId) ?: Screen.Questions(lessonQuestion.topicId) },
            onContinue = { val ids = it.map { c -> c.id }; lesson.startGames(s.questionId, ids); screen = Screen.Match(s.questionId, ids) },
        )
        is Screen.Match -> MatchGameScreen(
            chunks = picked(s.chunkIds),
            // lượt học thẻ giữ nguyên tiến độ để Trang chủ còn "Tiếp tục"
            onBack = {
                if (s.questionId == CardStudy.QUESTION_ID) screen = backTarget(s)
                else { lesson.goTo(LessonStep.CHUNKS); screen = Screen.Chunks(s.questionId) }
            },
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
            SpeakingScreen(
                chunks = chunks,
                onBack = { lesson.goTo(LessonStep.BUILD); screen = Screen.Build(s.questionId, s.chunkIds) },
                onSkip = { screen = Screen.Result(s.questionId, lesson.finish(emptyList(), null, chunks)) },
                onDone = { screen = Screen.Result(s.questionId, lesson.finish(it, LessonScore.speaking(chunks.map { c -> c.example }, it), chunks)) },
                progress = progressFor(LessonStep.SPEAK),
                onProgress = { lesson.saveProgress(LessonStep.SPEAK, it) },
            )
        }
        is Screen.Result -> {
            val deck = ownDeck(s.questionId)
            val cards = s.questionId == CardStudy.QUESTION_ID
            LessonResultScreen(
                lesson = if (cards) CardStudy.TITLE else lesson.question(s.questionId)?.text ?: if (deck != null) "Bài học của bạn" else "",
                scores = s.scores,
                onHome = { screen = Screen.Home },
                onNextQuestion = { screen = if (cards) Screen.Notebook else deck ?: Screen.Questions(lesson.question(s.questionId)?.topicId) },
                nextLabel = if (cards) "Về Sổ tay" else if (deck != null) "Về bài học" else "Học bài khác",
            )
        }
    }
    }
    } }
    if (showBar) FunNavBar(tabs.map { t -> NavItem(t.label, t.icon, t.color, t.screen == screen) { screen = t.screen } })
    }
}

private class Tab(val screen: Screen, val label: String, val icon: Int, val color: Color)
