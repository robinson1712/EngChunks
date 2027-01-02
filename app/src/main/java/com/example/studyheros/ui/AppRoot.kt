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
import com.example.studyheros.ui.components.FunNavBar
import com.example.studyheros.ui.components.NavItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import com.example.studyheros.ui.common.ReviewRequest
import com.example.studyheros.ui.common.ScreenScope
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.data.repository.ContentRepository
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.FullPractice
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.studyheros.domain.GameProgress
import com.example.studyheros.domain.LessonSession
import com.example.studyheros.domain.LessonStep
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.ReviewStyle
import com.example.studyheros.ui.review.ReviewGameScreen
import com.example.studyheros.ui.lesson.LessonViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import com.example.studyheros.domain.LessonScore
import androidx.compose.runtime.mutableStateOf
import com.example.studyheros.ui.admin.AdminLessonListScreen
import com.example.studyheros.ui.leaderboard.LeaderboardScreen
import com.example.studyheros.ui.admin.AdminLessonEditScreen
import com.example.studyheros.ui.chunks.LessonChunkPickerScreen
import com.example.studyheros.ui.home.HomeScreen
import com.example.studyheros.ui.games.LessonFillBlankScreen
import com.example.studyheros.ui.games.LessonMatchScreen
import com.example.studyheros.ui.games.LessonSentenceBuildScreen
import com.example.studyheros.ui.profile.ProfileScreen
import com.example.studyheros.ui.review.ReviewDueListScreen
import com.example.studyheros.ui.review.ReviewHomeScreen
import com.example.studyheros.ui.review.ReviewSessionScreen
import com.example.studyheros.ui.review.ReviewWordPickerScreen
import com.example.studyheros.ui.vocab.DeckMode
import com.example.studyheros.ui.vocab.FlashCardWordListScreen
import com.example.studyheros.ui.vocab.FlashCardLessonsScreen
import com.example.studyheros.ui.vocab.FlashCardTopicsScreen
import com.example.studyheros.ui.vocab.MyLessonEditScreen
import com.example.studyheros.ui.vocab.MyLessonsScreen
import com.example.studyheros.ui.vocab.FlashCardFlipScreen
import com.example.studyheros.ui.vocab.FlashCardHomeScreen
import com.example.studyheros.ui.vocab.VocabMode
import com.example.studyheros.ui.vocab.FlashCardMatchScreen
import com.example.studyheros.ui.vocab.FlashCardTypingScreen
import com.example.studyheros.ui.speaking.LessonSpeakingScreen
import com.example.studyheros.ui.questions.LessonPickerScreen
import com.example.studyheros.ui.result.LessonResultScreen

/*
 * ĐIỀU HƯỚNG: mọi màn hình của app được mở từ file này. Muốn biết bấm nút nào thì sang màn nào, đọc AppContent ở cuối file.
 *
 * CÁCH HOẠT ĐỘNG
 *  - Biến screen giữ màn đang mở; đổi màn = gán screen = Screen.Xxx. App không dùng thư viện Navigation.
 *  - Khối when (screen) chọn hàm vẽ màn. Màn con không tự chuyển màn: nó gọi lambda (onBack, onFinish...) và lambda ở đây gán screen.
 *  - Nút Back của máy: backTarget cho biết lùi về màn nào.
 *  - Bấm thông báo mở Ôn tập: MainActivity bật openReview, ReviewRequest đổi screen (hỏi trước nếu màn đang mở có việc dở chưa lưu).
 *
 * AI GỌI: MainActivity gọi AppRoot sau khi đã đăng nhập hoặc vào với tư cách khách.
 *
 * MÀN ĐƯỢC GIỮ LẠI THẾ NÀO
 *  - Xoay màn hình: screen đổi thành chuỗi bằng route(), đọc lại bằng screenFromRoute().
 *  - Tắt hẳn app giữa bài học: LessonViewModel đọc lượt dở từ bảng lesson_session, toScreen() đổi thành màn cần mở.
 */
/** Mọi màn hình của app, kèm dữ liệu cần để mở màn đó. */
sealed interface Screen {
    data object Home : Screen
    data object Profile : Screen
    /** Ôn tập: chọn nhánh app gợi ý hoặc từ tự chọn. */
    data object Review : Screen
    /** Một lượt ôn của nhánh [mode] theo cách ôn [style]. */
    data class ReviewSession(val mode: ReviewMode, val style: ReviewStyle = ReviewStyle.FLIP) : Screen
    /** Chọn từ vựng muốn ôn. */
    data object VocabPick : Screen
    /** Mọi từ đến hạn của App gợi ý, bỏ tick từ chưa muốn ôn. */
    data object ReviewDue : Screen
    /** Flash card: chọn ôn theo chủ đề hoặc bài học của bạn. */
    data object Vocab : Screen
    data object FlashTopics : Screen
    /** Các bài của một chủ đề trong phần Flash card. */
    data class FlashLessons(val topicId: String) : Screen
    data object MyLessons : Screen
    /** Thêm ([lessonId] = null) hoặc sửa bài học tự tạo. */
    data class MyLessonEdit(val lessonId: String? = null) : Screen
    /** Danh sách từ của một bài trong chủ đề hoặc bài học tự tạo, và các cách luyện. */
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
    data object Leaderboard : Screen
    /** Quản lý bài học (chỉ admin). */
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
    Screen.Review -> "Review"
    is Screen.ReviewSession -> "ReviewSession|${mode.name}|${style.name}"
    Screen.VocabPick -> "VocabPick"
    Screen.ReviewDue -> "ReviewDue"
    Screen.Vocab -> "Vocab"
    Screen.FlashTopics -> "FlashTopics"
    is Screen.FlashLessons -> "FlashLessons|$topicId"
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
        "Review" -> Screen.Review
        "ReviewSession" -> Screen.ReviewSession(ReviewMode.of(arg), ReviewStyle.of(p.getOrNull(2).orEmpty()))
        "VocabPick" -> Screen.VocabPick
        "ReviewDue" -> Screen.ReviewDue
        "Vocab" -> Screen.Vocab
        "FlashTopics" -> Screen.FlashTopics
        "FlashLessons" -> if (arg.isEmpty()) Screen.FlashTopics else Screen.FlashLessons(arg)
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

/** Màn sẽ về khi bấm Back của máy (và mũi tên quay lại của một số màn) từ màn [s]. */
private fun backTarget(s: Screen): Screen = when (s) {
    is Screen.VocabFlash -> Screen.Deck(s.deck)
    is Screen.VocabMatch -> Screen.Deck(s.deck)
    is Screen.VocabTyping -> Screen.Deck(s.deck)
    is Screen.Deck -> when (val deck = s.deck) {
        is FlashDeck.Mine -> Screen.MyLessons
        // bài vừa bị ẩn vẫn cần biết chủ đề để lùi về, nên lấy bất kể trạng thái
        is FlashDeck.OfLesson -> ContentRepository.snapshot.value.anyQuestion(deck.questionId)
            ?.let { Screen.FlashLessons(it.topicId) } ?: Screen.FlashTopics
    }
    is Screen.FlashLessons -> Screen.FlashTopics
    is Screen.MyLessonEdit -> s.lessonId?.let { Screen.Deck(FlashDeck.Mine(it)) } ?: Screen.MyLessons
    Screen.FlashTopics, Screen.MyLessons -> Screen.Vocab
    is Screen.ReviewSession, Screen.VocabPick, Screen.ReviewDue -> Screen.Review
    Screen.Leaderboard -> Screen.Home
    // Ôn luyện toàn diện mở từ bài tự tạo nên lùi về đúng bài đó
    is Screen.Chunks -> ownDeck(s.questionId) ?: Screen.Home
    is Screen.Result -> ownDeck(s.questionId) ?: Screen.Home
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
fun AppRoot(openReview: Boolean = false, onReviewHandled: () -> Unit = {}) {
    val app: AppViewModel = viewModel()
    // mỗi tài khoản một LessonViewModel (AppRoot được dựng lại khi đổi tài khoản)
    val lesson: LessonViewModel = viewModel(key = "lesson-" + AccountScope.owner(app.account))
    val loaded by lesson.loaded.collectAsState()
    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    AppContent(app, lesson, openReview, onReviewHandled)
}

@Composable
private fun AppContent(app: AppViewModel, lesson: LessonViewModel, openReview: Boolean, onReviewHandled: () -> Unit) {
    val session by lesson.session.collectAsState()
    val hasQuestion: (String) -> Boolean = { lesson.question(it) != null }
    val scope = rememberCoroutineScope()
    // tắt app giữa bài thì mở lại đúng bài; đã rời bài về Trang chủ thì mở Trang chủ (có thẻ tiếp tục)
    // rememberSaveable: xoay màn hình vẫn ở đúng màn đang mở
    var screen by androidx.compose.runtime.saveable.rememberSaveable(saver = screenSaver(hasQuestion)) {
        // vào thẳng Ôn tập: dựng màn bài học dở trước dù một nhịp thì markStudiedToday đã tính streak
        mutableStateOf(if (openReview) Screen.Review else session?.takeIf { it.inLesson }?.toScreen(hasQuestion) ?: Screen.Home)
    }
    // Từ bị bỏ tick ở từng bài Flash card, khoá là FlashDeck.encode(). Giữ ở đây vì màn bài bị huỷ khi mở màn luyện.
    var skipped by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(emptyMap<String, Set<Int>>()) }
    fun skippedIn(deck: FlashDeck) = skipped[deck.encode()].orEmpty()
    // Từ đến hạn bị bỏ tick ở App gợi ý. Giữ ở đây vì màn Ôn tập, màn Từ cần ôn và lượt ôn đều cần, mà mỗi màn bị huỷ khi rời đi.
    var dueSkipped by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(emptySet<Int>()) }
    // Vào học là tính streak: bỏ dở giữa chừng vẫn giữ chuỗi ngày.
    val inLesson = screen is Screen.Match || screen is Screen.FillBlank || screen is Screen.Build || screen is Screen.Speak
    // sắp sang Ôn tập theo thông báo (màn bài học vừa được dựng lại) thì không tính là học tiếp
    LaunchedEffect(inLesson) { if (inLesson && !openReview) lesson.markStudiedToday() }
    // đặt trước các return sớm bên dưới để nhận được yêu cầu ở mọi màn
    ReviewRequest(openReview, onReviewHandled) { screen = Screen.Review }
    LaunchedEffect(screen) { lesson.setInLesson(screen.encode() != null) }
    // [Nút Back của máy] -> backTarget; ở Trang chủ thì để hệ thống thoát app
    BackHandler(enabled = screen !is Screen.Home) { screen = backTarget(screen) }
    // 4 tab ở thanh dưới; thanh chỉ hiện khi đang ở đúng một trong 4 màn này
    val tabs = listOf(
        Tab(Screen.Home, "Trang chủ", R.drawable.sym_home),
        Tab(Screen.Vocab, "Flash card", R.drawable.sym_style),
        Tab(Screen.Review, "Ôn tập", R.drawable.sym_replay),
        Tab(Screen.Profile, "Hồ sơ", R.drawable.sym_person),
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
        // ---- Trang chủ, Xếp hạng, Hồ sơ
        Screen.Home -> HomeScreen(
            onOpenTopic = { screen = Screen.Questions(it) },
            onContinue = { session?.toScreen(hasQuestion)?.let { screen = it } },
            onOpenProfile = { screen = Screen.Profile },
            onOpenReview = { screen = Screen.Review },
            onOpenVocab = { screen = Screen.Vocab },
            onOpenLeaderboard = { screen = Screen.Leaderboard },
        )
        Screen.Leaderboard -> LeaderboardScreen(onBack = { screen = Screen.Home }, onLogin = { screen = Screen.Profile })
        Screen.Profile -> ProfileScreen(onOpenAdmin = { screen = Screen.Admin })
        // ---- Quản lý bài học (chỉ admin)
        Screen.Admin -> AdminLessonListScreen(onBack = { screen = Screen.Profile }, onEdit = { screen = Screen.AdminEdit(it) })
        is Screen.AdminEdit -> AdminLessonEditScreen(s.questionId, onDone = { screen = Screen.Admin })
        // ---- Ôn tập
        Screen.Review -> ReviewHomeScreen(
            onStart = { mode, style -> screen = Screen.ReviewSession(mode, style) },
            onPick = { screen = Screen.VocabPick },
            onLockScreen = { screen = Screen.Profile },
            dueSkipped = dueSkipped,
            onList = { screen = Screen.ReviewDue },
        )
        is Screen.ReviewSession ->
            if (s.style == ReviewStyle.FLIP) ReviewSessionScreen(s.mode, onBack = { screen = backTarget(s) }, skipped = dueSkipped)
            else ReviewGameScreen(s.mode, s.style, onBack = { screen = backTarget(s) }, skipped = dueSkipped)
        Screen.ReviewDue -> ReviewDueListScreen(
            skipped = dueSkipped,
            onSkip = { dueSkipped = it },
            onStart = { screen = Screen.ReviewSession(ReviewMode.SMART, it) },
            onBack = { screen = backTarget(s) },
        )
        Screen.VocabPick -> ReviewWordPickerScreen(onStart = { screen = Screen.ReviewSession(ReviewMode.PICKED, it) }, onBack = { screen = backTarget(s) })
        // ---- Flash card
        Screen.Vocab -> FlashCardHomeScreen(
            modes = listOf(
                VocabMode(R.drawable.sym_menu_book, "Ôn theo chủ đề", "Từ và cụm trong các chủ đề bài học") { screen = Screen.FlashTopics },
                VocabMode(R.drawable.sym_edit_note, "Bài học của bạn", "Tự thêm bài học với các từ bạn muốn nhớ") { screen = Screen.MyLessons },
            ),
        )
        Screen.FlashTopics -> FlashCardTopicsScreen(onOpen = { screen = Screen.FlashLessons(it) }, onBack = { screen = backTarget(s) })
        is Screen.FlashLessons -> FlashCardLessonsScreen(s.topicId, onOpen = { screen = Screen.Deck(it) }, onBack = { screen = backTarget(s) })
        Screen.MyLessons -> MyLessonsScreen(onOpen = { screen = Screen.Deck(it) }, onAdd = { screen = Screen.MyLessonEdit() }, onBack = { screen = backTarget(s) })
        is Screen.MyLessonEdit -> MyLessonEditScreen(s.lessonId, onSaved = { lesson.myLessonChanged(it); screen = Screen.Deck(FlashDeck.Mine(it)) }, onBack = { screen = backTarget(s) })
        is Screen.Deck -> FlashCardWordListScreen(
            deck = s.deck,
            skipped = skippedIn(s.deck),
            onSkip = { skipped = skipped + (s.deck.encode() to it) },
            onMode = {
                screen = when (it) {
                    DeckMode.MATCH -> Screen.VocabMatch(s.deck)
                    DeckMode.TYPING -> Screen.VocabTyping(s.deck)
                    DeckMode.FLIP -> Screen.VocabFlash(s.deck)
                }
            },
            onEdit = { screen = Screen.MyLessonEdit(it) },
            // Ôn luyện toàn diện: bài tự tạo đi qua đúng chuỗi màn Bài học bên dưới; openMine trả false (bài thiếu từ) thì ở lại màn này
            onPractice = { id -> scope.launch { if (lesson.openMine(id)) screen = Screen.Chunks(FullPractice.questionId(id)) } },
            onDeleted = lesson::myLessonChanged,
            onBack = { screen = backTarget(s) },
        )
        is Screen.VocabFlash -> FlashCardFlipScreen(s.deck, skippedIn(s.deck), onBack = { screen = backTarget(s) })
        is Screen.VocabMatch -> FlashCardMatchScreen(s.deck, skippedIn(s.deck), onBack = { screen = backTarget(s) })
        is Screen.VocabTyping -> FlashCardTypingScreen(s.deck, skippedIn(s.deck), onBack = { screen = backTarget(s) })
        // ---- Bài học: Questions -> Chunks -> Match -> FillBlank -> Build -> Speak -> Result
        // Mỗi bước vừa báo LessonViewModel lưu lại (finishGame, skip, goTo), vừa gán screen sang màn kế tiếp.
        is Screen.Questions -> LessonPickerScreen(
            initialTopicId = s.topicId,
            onBack = { screen = Screen.Home },
            onContinue = { lesson.openQuestion(it.id); screen = Screen.Chunks(it.id) },
        )
        is Screen.Chunks -> LessonChunkPickerScreen(
            question = lessonQuestion!!,
            chunks = lesson.chunks(lessonQuestion),
            onBack = { screen = ownDeck(s.questionId) ?: Screen.Questions(lessonQuestion.topicId) },
            onContinue = { val ids = it.map { c -> c.id }; lesson.startGames(s.questionId, ids); screen = Screen.Match(s.questionId, ids) },
        )
        is Screen.Match -> LessonMatchScreen(
            chunks = picked(s.chunkIds),
            onBack = { lesson.goTo(LessonStep.CHUNKS); screen = Screen.Chunks(s.questionId) },
            onFinish = { ok, score -> lesson.finishGame(0, ok, score, LessonStep.FILL_BLANK); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            onSkip = { lesson.skip(0, LessonStep.FILL_BLANK); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            failAfter = LessonScore.MAX_MISTAKES,
            progress = progressFor(LessonStep.MATCH),
            onProgress = { lesson.saveProgress(LessonStep.MATCH, it) },
            onAnswer = lesson::answered,
        )
        is Screen.FillBlank -> LessonFillBlankScreen(
            chunks = picked(s.chunkIds),
            onBack = { lesson.goTo(LessonStep.MATCH); screen = Screen.Match(s.questionId, s.chunkIds) },
            onFinish = { ok, score -> lesson.finishGame(1, ok, score, LessonStep.BUILD); screen = Screen.Build(s.questionId, s.chunkIds) },
            onSkip = { lesson.skip(1, LessonStep.BUILD); screen = Screen.Build(s.questionId, s.chunkIds) },
            progress = progressFor(LessonStep.FILL_BLANK),
            onProgress = { lesson.saveProgress(LessonStep.FILL_BLANK, it) },
            onAnswer = lesson::answered,
        )
        is Screen.Build -> LessonSentenceBuildScreen(
            chunks = picked(s.chunkIds),
            onBack = { lesson.goTo(LessonStep.FILL_BLANK); screen = Screen.FillBlank(s.questionId, s.chunkIds) },
            onFinish = { ok, score -> lesson.finishGame(2, ok, score, LessonStep.SPEAK); screen = Screen.Speak(s.questionId, s.chunkIds) },
            onSkip = { lesson.skip(2, LessonStep.SPEAK); screen = Screen.Speak(s.questionId, s.chunkIds) },
            progress = progressFor(LessonStep.BUILD),
            onProgress = { lesson.saveProgress(LessonStep.BUILD, it) },
            onAnswer = lesson::answered,
        )
        is Screen.Speak -> {
            val chunks = picked(s.chunkIds)
            LessonSpeakingScreen(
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
            LessonResultScreen(
                lesson = lesson.question(s.questionId)?.text ?: if (deck != null) "Bài học của bạn" else "",
                scores = s.scores,
                onHome = { screen = Screen.Home },
                onNextQuestion = { screen = deck ?: Screen.Questions(lesson.question(s.questionId)?.topicId) },
                nextLabel = if (deck != null) "Về bài học" else "Học bài khác",
            )
        }
    }
    }
    } }
    // [Thanh dưới] bấm một tab -> mở màn của tab đó
    if (showBar) FunNavBar(tabs.map { t -> NavItem(t.label, t.icon, t.screen == screen) { screen = t.screen } })
    }
}

private class Tab(val screen: Screen, val label: String, val icon: Int)
