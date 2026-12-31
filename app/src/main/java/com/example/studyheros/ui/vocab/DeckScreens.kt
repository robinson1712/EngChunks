package com.example.studyheros.ui.vocab

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.example.studyheros.domain.FullPractice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.AppProgress
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.Teal500
import kotlinx.coroutines.launch

/** Ôn theo chủ đề: danh sách chủ đề kèm số bài và số từ đã học. */
@Composable
fun FlashTopicsScreen(onOpen: (topicId: String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    val topics = remember { vm.topics() }
    LaunchedEffect(Unit) { progress = vm.progress() }
    // đếm theo id vì nhiều chủ đề có thể dùng chung một cụm
    val words = remember(topics) { topics.flatMap { it.words }.distinctBy { it.id }.size }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Ôn theo chủ đề", "${topics.size} chủ đề · ${topics.sumOf { it.lessons }} bài · $words từ", onBack = onBack)
        val rows = topics.map { t -> DeckRow(t.id, t.icon, t.title, t.words, note = "${t.lessons} bài") { onOpen(t.id) } }
        DeckList(rows, progress, Modifier.weight(1f))
    }
}

/** Các bài của một chủ đề, mỗi bài là một bộ từ để luyện. */
@Composable
fun FlashLessonsScreen(topicId: String, onOpen: (FlashDeck) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    val topic = remember(topicId) { vm.topics().firstOrNull { it.id == topicId } }
    val decks = remember(topicId) { vm.lessonDecks(topicId) }
    LaunchedEffect(Unit) { progress = vm.progress() }
    // chủ đề vừa bị ẩn hoặc hết bài thì quay lại danh sách
    LaunchedEffect(topicId) { if (decks.isEmpty()) onBack() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader(topic?.title ?: "Flash card", "${decks.size} bài · ${topic?.words?.size ?: 0} từ", onBack = onBack)
        // giữ số bài trên huy hiệu cả khi đã thuộc hết, để còn biết là bài nào
        val rows = decks.map { d -> DeckRow(d.deck.encode(), d.icon, d.title, d.words, keepIcon = true) { onOpen(d.deck) } }
        DeckList(rows, progress, Modifier.weight(1f))
    }
}

/** Bài học của bạn: các bài tự tạo và nút thêm bài mới. */
@Composable
fun MyLessonsScreen(onOpen: (FlashDeck) -> Unit, onAdd: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var decks by remember { mutableStateOf<List<DeckUi>?>(null) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) { progress = vm.progress(); decks = vm.myDecks() }
    val d = decks

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Bài học của bạn", if (d == null) "Đang tải…" else "${d.size} bài · ${d.sumOf { it.words.size }} từ", onBack = onBack)
        when {
            d == null -> Loading(Modifier.weight(1f))
            d.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth()) {
                EmptyState("📝", "Chưa có bài học nào", "Bấm “Thêm bài học”, nhập các từ bạn muốn nhớ rồi luyện bằng nối từ hoặc gõ chữ.")
            }
            else -> DeckList(d.map { DeckRow(it.deck.encode(), it.icon, it.title, it.words) { onOpen(it.deck) } }, progress, Modifier.weight(1f))
        }
        BottomActions {
            if (vm.isGuest) Text(
                "Bạn chưa đăng nhập: bài học sẽ bị xoá khi mở lại app.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
            )
            PrimaryButton("＋  Thêm bài học", onAdd)
        }
    }
}

/** Một dòng trong [DeckList]: chủ đề, bài của chủ đề hoặc bài tự tạo. */
private class DeckRow(
    val key: String, val icon: String, val title: String, val words: List<VocabEntry>,
    val note: String? = null, val keepIcon: Boolean = false, val onClick: () -> Unit,
)

@Composable
private fun DeckList(rows: List<DeckRow>, progress: Map<Int, SpacedRepetition.Schedule>, modifier: Modifier = Modifier) {
    LazyColumn(modifier, contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(rows, key = { it.key }) { d ->
            val learned = d.words.count { it.id in progress }
            val mastered = d.words.count { progress[it.id]?.mastered == true }
            val done = d.words.isNotEmpty() && mastered == d.words.size
            AppCard(Modifier.clickable(onClick = d.onClick)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(if (done && !d.keepIcon) "✓" else d.icon, if (done) Teal500 else Blue600)
                    Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(d.title, Modifier.weight(1f).padding(end = 10.dp), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                            Text("$learned/${d.words.size} từ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AppProgress(learned / maxOf(1, d.words.size).toFloat(), color = if (done) Teal500 else MaterialTheme.colorScheme.primary)
                        val notes = listOfNotNull(d.note, "$mastered từ đã thuộc".takeIf { mastered > 0 })
                        if (notes.isNotEmpty()) Text(notes.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** Cách luyện một bộ từ. */
enum class DeckMode { MATCH, TYPING, FLIP }

/** Một bài của chủ đề hoặc một bài học tự tạo: xem danh sách từ rồi chọn cách luyện; bài tự tạo có thêm Ôn luyện toàn diện và nút Sửa/Xoá. */
@Composable
fun FlashDeckScreen(
    deck: FlashDeck,
    onMode: (DeckMode) -> Unit,
    onEdit: (lessonId: String) -> Unit,
    /** Vào chuỗi trò chơi của bài tự tạo (bài đã đủ từ luyện được). */
    onPractice: (lessonId: String) -> Unit,
    onDeleted: (lessonId: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    vm: VocabViewModel = viewModel(),
    practice: FullPracticeViewModel = viewModel(),
) {
    var ui by remember { mutableStateOf<DeckUi?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var preparing by rememberSaveable { mutableStateOf(false) }
    val prep by practice.prep.collectAsState()
    val scope = rememberCoroutineScope()
    // bài vừa bị ẩn hoặc đã xoá thì quay lại danh sách
    LaunchedEffect(deck) { val d = vm.deck(deck); if (d == null) onBack() else ui = d }
    val d = ui

    fun closePreparing() {
        preparing = false
        practice.reset()
        scope.launch { vm.deck(deck)?.let { ui = it } } // hiện các câu vừa viết
    }
    // viết xong một lượt thì đọc lại bài; đủ từ thì vào luôn
    LaunchedEffect(prep) {
        if (deck !is FlashDeck.Mine || prep !is PracticePrep.Written && prep !is PracticePrep.Stopped) return@LaunchedEffect
        val fresh = vm.deck(deck) ?: return@LaunchedEffect
        ui = fresh
        if (prep is PracticePrep.Written && FullPractice.ready(fresh.words).size >= FullPractice.MIN_WORDS) {
            preparing = false
            practice.reset()
            onPractice(deck.lessonId)
        }
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // tên bài của chủ đề là câu dài: tiêu đề chỉ một dòng nên để ở dòng phụ
        val number = d?.number
        GradientHeader(
            if (number != null) "Bài $number" else d?.title ?: "Flash card",
            when {
                d == null -> "Đang tải…"
                number != null -> "${d.words.size} từ · ${d.title}"
                else -> "${d.words.size} từ · xem qua rồi chọn cách luyện"
            },
            onBack = onBack,
        )
        if (d == null) Loading(Modifier.weight(1f))
        else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp)) {
            if (deck is FlashDeck.Mine) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton({ onEdit(deck.lessonId) }) { Text("Sửa bài") }
                    TextButton({ confirmDelete = true }) { Text("Xoá bài", color = MaterialTheme.colorScheme.error) }
                }
            }
            item { WordTable(d.words) }
        }
        if (d != null) BottomActions {
            if (deck is FlashDeck.Mine) {
                PrimaryButton("🎯  Ôn luyện toàn diện", {
                    if (d.words.size >= FullPractice.MIN_WORDS && FullPractice.missing(d.words).isEmpty()) onPractice(deck.lessonId)
                    else preparing = true
                })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("Nối từ", { onMode(DeckMode.MATCH) }, Modifier.weight(1f))
                    SecondaryButton("Gõ chữ", { onMode(DeckMode.TYPING) }, Modifier.weight(1f))
                    SecondaryButton("Lật thẻ", { onMode(DeckMode.FLIP) }, Modifier.weight(1f))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton("🔗  Nối từ", { onMode(DeckMode.MATCH) }, Modifier.weight(1f))
                    PrimaryButton("⌨️  Gõ chữ", { onMode(DeckMode.TYPING) }, Modifier.weight(1f))
                }
                SecondaryButton("🃏  Lật thẻ", { onMode(DeckMode.FLIP) })
            }
        }
    }

    if (preparing && d != null && deck is FlashDeck.Mine) {
        val missing = FullPractice.missing(d.words)
        FullPracticeDialog(
            total = d.words.size,
            missing = missing.size,
            prep = prep,
            onWrite = if (missing.isEmpty()) null else ({ practice.write(deck.lessonId, missing) }),
            onStart = { closePreparing(); onPractice(deck.lessonId) },
            onEdit = { closePreparing(); onEdit(deck.lessonId) },
            onDismiss = ::closePreparing,
        )
    }

    if (confirmDelete && d != null && deck is FlashDeck.Mine) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Xoá bài học?") },
        text = { Text("“${d.title}” và ${d.words.size} từ trong bài sẽ bị xoá.") },
        confirmButton = {
            TextButton({ confirmDelete = false; scope.launch { vm.deleteLesson(deck.lessonId); onDeleted(deck.lessonId); onBack() } }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Hủy") } },
    )
}

@Composable
private fun WordTable(words: List<VocabEntry>) {
    AppCard {
        Column {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary).padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text("Tiếng Anh", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("Nghĩa", Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
            val stripe = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            words.forEachIndexed { i, w ->
                Row(
                    Modifier.fillMaxWidth().background(if (i % 2 == 1) stripe else Color.Transparent).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(w.word, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(w.meaning, Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
