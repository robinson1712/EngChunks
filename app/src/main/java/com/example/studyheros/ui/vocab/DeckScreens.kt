package com.example.studyheros.ui.vocab

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.FlashDeck
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.WordPick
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

/*
 * MÀN: Ôn theo chủ đề (danh sách chủ đề)
 *
 * AI MỞ MÀN NÀY
 *  - Thẻ "Ôn theo chủ đề" ở màn Flash card: AppRoot (Screen.FlashTopics).
 * Lấy chủ đề và tiến độ qua VocabViewModel; không ghi gì.
 *
 * THAO TÁC TRÊN MÀN    | CHẠY GÌ     | KẾT QUẢ
 * Thẻ một chủ đề       | onOpen(id)  | sang danh sách bài của chủ đề
 * Mũi tên quay lại     | onBack      | về màn Flash card
 */
/** Ôn theo chủ đề: danh sách chủ đề kèm số bài và số từ đã học. */
@Composable
fun FlashTopicsScreen(onOpen: (topicId: String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    val topics = remember { vm.topics() }
    LaunchedEffect(Unit) { progress = vm.progress() }
    // đếm theo id vì nhiều chủ đề có thể dùng chung một cụm
    val words = remember(topics) { topics.flatMap { it.words }.distinctBy { it.id }.size }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack (về Flash card)
        GradientHeader("Ôn theo chủ đề", "${topics.size} chủ đề · ${topics.sumOf { it.lessons }} bài · $words từ", onBack = onBack)
        // [Thẻ chủ đề] -> onOpen(id chủ đề); chỗ bấm thật nằm trong DeckList
        val rows = topics.map { t -> DeckRow(t.id, t.icon, t.title, t.words, note = "${t.lessons} bài") { onOpen(t.id) } }
        DeckList(rows, progress, Modifier.weight(1f))
    }
}

/*
 * MÀN: Các bài của một chủ đề (tiêu đề là tên chủ đề)
 *
 * AI MỞ MÀN NÀY
 *  - Bấm một chủ đề ở "Ôn theo chủ đề": AppRoot (Screen.FlashLessons).
 * Lấy bài và tiến độ qua VocabViewModel; không ghi gì. Chủ đề không còn bài nào thì tự gọi onBack.
 *
 * THAO TÁC TRÊN MÀN    | CHẠY GÌ       | KẾT QUẢ
 * Thẻ một bài          | onOpen(deck)  | sang màn bộ từ của bài
 * Mũi tên quay lại     | onBack        | về danh sách chủ đề
 */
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
        // [Mũi tên quay lại] -> onBack (về danh sách chủ đề)
        GradientHeader(topic?.title ?: "Flash card", "${decks.size} bài · ${topic?.words?.size ?: 0} từ", onBack = onBack)
        // giữ số bài trên huy hiệu cả khi đã thuộc hết, để còn biết là bài nào
        // [Thẻ một bài] -> onOpen(deck); chỗ bấm thật nằm trong DeckList
        val rows = decks.map { d -> DeckRow(d.deck.encode(), d.icon, d.title, d.words, keepIcon = true) { onOpen(d.deck) } }
        DeckList(rows, progress, Modifier.weight(1f))
    }
}

/*
 * MÀN: Bài học của bạn (danh sách bài tự tạo)
 *
 * AI MỞ MÀN NÀY
 *  - Thẻ "Bài học của bạn" ở màn Flash card: AppRoot (Screen.MyLessons).
 * Đọc bài qua VocabViewModel.myDecks (MyLessonStore); không ghi gì.
 *
 * THAO TÁC TRÊN MÀN    | CHẠY GÌ       | KẾT QUẢ
 * Thẻ một bài          | onOpen(deck)  | sang màn bộ từ (có Sửa bài, Xoá bài)
 * "＋  Thêm bài học"   | onAdd         | sang màn thêm bài
 * Mũi tên quay lại     | onBack        | về màn Flash card
 */
/** Bài học của bạn: các bài tự tạo và nút thêm bài mới. */
@Composable
fun MyLessonsScreen(onOpen: (FlashDeck) -> Unit, onAdd: () -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier, vm: VocabViewModel = viewModel()) {
    var decks by remember { mutableStateOf<List<DeckUi>?>(null) }
    var progress by remember { mutableStateOf<Map<Int, SpacedRepetition.Schedule>>(emptyMap()) }
    LaunchedEffect(Unit) { progress = vm.progress(); decks = vm.myDecks() }
    val d = decks

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack (về Flash card)
        GradientHeader("Bài học của bạn", if (d == null) "Đang tải…" else "${d.size} bài · ${d.sumOf { it.words.size }} từ", onBack = onBack)
        when {
            d == null -> Loading(Modifier.weight(1f))
            d.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth()) {
                EmptyState("📝", "Chưa có bài học nào", "Bấm “Thêm bài học”, nhập các từ bạn muốn nhớ rồi luyện bằng nối từ hoặc gõ chữ.")
            }
            // [Thẻ một bài] -> onOpen(deck); chỗ bấm thật nằm trong DeckList
            else -> DeckList(d.map { DeckRow(it.deck.encode(), it.icon, it.title, it.words) { onOpen(it.deck) } }, progress, Modifier.weight(1f))
        }
        BottomActions {
            if (vm.isGuest) Text(
                "Bạn chưa đăng nhập: bài học sẽ bị xoá khi mở lại app.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center,
            )
            // [Nút "＋  Thêm bài học"] -> onAdd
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
            // [Thẻ chủ đề hoặc bài] -> onClick của dòng (ba màn danh sách ở trên dùng chung)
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

/*
 * MÀN: Bộ từ (tiêu đề "Bài n" hoặc tên bài tự tạo): bảng từ và các cách luyện
 *
 * AI MỞ MÀN NÀY
 *  - Bấm một bài trong chủ đề hoặc trong "Bài học của bạn": AppRoot (Screen.Deck).
 *  - Lưu xong ở màn thêm/sửa bài, hoặc bấm "Về bài học" sau khi ôn luyện toàn diện: AppRoot.
 * Đọc bộ từ qua VocabViewModel.deck. Từ bỏ tick do AppRoot giữ (skipped), không ghi database.
 *
 * THAO TÁC TRÊN MÀN             | CHẠY GÌ                        | KẾT QUẢ
 * Một dòng từ (ô tick)          | WordPick.toggle, onSkip        | bỏ hoặc tick lại từ (bài trên 3 từ)
 * "Chọn tất cả"                 | onSkip(rỗng)                   | tick lại mọi từ
 * "Nối từ" / "🔗  Nối từ"       | onMode(MATCH)                  | sang VocabMatchScreen
 * "Gõ chữ" / "⌨️  Gõ chữ"       | onMode(TYPING)                 | sang VocabTypingScreen
 * "Lật thẻ" / "🃏  Lật thẻ"     | onMode(FLIP)                   | sang VocabFlashcardScreen
 * "🎯  Ôn luyện toàn diện"      | onPractice hoặc mở hộp thoại   | vào chuỗi trò chơi, hoặc hỏi viết câu còn thiếu
 * "Sửa bài" (bài tự tạo)        | onEdit                         | sang màn sửa bài
 * "Xoá bài" (bài tự tạo)        | confirmDelete = true           | hỏi "Xoá bài học?"
 * "Xoá" trong hộp thoại         | vm.deleteLesson, onDeleted     | xoá bài, về danh sách
 * "Hủy" hoặc chạm ra ngoài      | confirmDelete = false          | đóng hộp thoại
 * Mũi tên quay lại              | onBack                         | về danh sách bài
 * Hộp thoại "Ôn luyện toàn diện": xem bảng trong FullPracticeDialog.kt.
 */
/** Một bài của chủ đề hoặc một bài học tự tạo: xem danh sách từ rồi chọn cách luyện; bài tự tạo có thêm Ôn luyện toàn diện và nút Sửa/Xoá. */
@Composable
fun FlashDeckScreen(
    deck: FlashDeck,
    /** Id các từ của bài đang bị bỏ tick (xem [WordPick]). */
    skipped: Set<Int>,
    onSkip: (Set<Int>) -> Unit,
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
    val context = LocalContext.current
    val picked = remember(d, skipped) { d?.let { WordPick.picked(it.words, skipped) }.orEmpty().mapTo(HashSet()) { it.id } }
    // bài bị sửa làm lựa chọn cũ hết hiệu lực thì quên hẳn, kẻo thêm từ lại là các ô tự bỏ tick
    LaunchedEffect(d) { if (d != null && skipped.isNotEmpty() && picked.size == d.words.size) onSkip(emptySet()) }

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
        val count = d?.let { if (picked.size < it.words.size) "Học ${picked.size}/${it.words.size} từ" else "${it.words.size} từ" }
        GradientHeader(
            if (number != null) "Bài $number" else d?.title ?: "Flash card",
            when {
                d == null -> "Đang tải…"
                number != null -> "$count · ${d.title}"
                else -> "$count · xem qua rồi chọn cách luyện"
            },
            // [Mũi tên quay lại] -> onBack (về danh sách bài)
            onBack = onBack,
        )
        if (d == null) Loading(Modifier.weight(1f))
        else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp)) {
            if (deck is FlashDeck.Mine) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    // [Nút "Sửa bài"] -> onEdit; chỉ bài tự tạo
                    TextButton({ onEdit(deck.lessonId) }) { Text("Sửa bài") }
                    // [Nút "Xoá bài"] -> mở hộp thoại "Xoá bài học?"; chỉ bài tự tạo
                    TextButton({ confirmDelete = true }) { Text("Xoá bài", color = MaterialTheme.colorScheme.error) }
                }
            }
            val canSkip = WordPick.canSkip(d.words)
            // [Nút "Chọn tất cả"] -> onSkip(rỗng); bài trên 3 từ mới có dòng nhắc này
            if (canSkip) item { PickHint(anySkipped = picked.size < d.words.size, onSelectAll = { onSkip(emptySet()) }) }
            item {
                // [Dòng từ / ô tick] -> WordPick.toggle; null = bỏ thêm thì còn dưới mức tối thiểu nên chỉ báo Toast
                WordTable(d.words, picked, canSkip) { id ->
                    val next = WordPick.toggle(d.words, skipped, id)
                    if (next != null) onSkip(next)
                    else Toast.makeText(context, "Cần giữ ít nhất ${WordPick.MIN} từ để học", Toast.LENGTH_SHORT).show()
                }
            }
        }
        if (d != null) BottomActions {
            if (deck is FlashDeck.Mine) {
                // [Nút "🎯  Ôn luyện toàn diện"] -> đủ từ và từ nào cũng có câu thì onPractice ngay, không thì mở FullPracticeDialog
                PrimaryButton("🎯  Ôn luyện toàn diện", {
                    if (d.words.size >= FullPractice.MIN_WORDS && FullPractice.missing(d.words).isEmpty()) onPractice(deck.lessonId)
                    else preparing = true
                })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // [Nút "Nối từ"] -> onMode(MATCH); hàng ba nút này dành cho bài tự tạo
                    SecondaryButton("Nối từ", { onMode(DeckMode.MATCH) }, Modifier.weight(1f))
                    // [Nút "Gõ chữ"] -> onMode(TYPING)
                    SecondaryButton("Gõ chữ", { onMode(DeckMode.TYPING) }, Modifier.weight(1f))
                    // [Nút "Lật thẻ"] -> onMode(FLIP)
                    SecondaryButton("Lật thẻ", { onMode(DeckMode.FLIP) }, Modifier.weight(1f))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // [Nút "🔗  Nối từ"] -> onMode(MATCH); bài của chủ đề
                    PrimaryButton("🔗  Nối từ", { onMode(DeckMode.MATCH) }, Modifier.weight(1f))
                    // [Nút "⌨️  Gõ chữ"] -> onMode(TYPING)
                    PrimaryButton("⌨️  Gõ chữ", { onMode(DeckMode.TYPING) }, Modifier.weight(1f))
                }
                // [Nút "🃏  Lật thẻ"] -> onMode(FLIP)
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
            onWrite = if (missing.isEmpty() || !practice.canAsk) null else ({ practice.write(deck.lessonId, missing) }),
            onStart = { closePreparing(); onPractice(deck.lessonId) },
            onEdit = { closePreparing(); onEdit(deck.lessonId) },
            onDismiss = ::closePreparing,
            onDecline = practice::reset,
        )
    }

    if (confirmDelete && d != null && deck is FlashDeck.Mine) AlertDialog(
        // [Chạm ra ngoài hoặc Back] -> đóng hộp thoại, không xoá
        onDismissRequest = { confirmDelete = false },
        title = { Text("Xoá bài học?") },
        text = { Text("“${d.title}” và ${d.words.size} từ trong bài sẽ bị xoá.") },
        confirmButton = {
            // [Nút "Xoá"] -> vm.deleteLesson, onDeleted (bỏ lượt ôn dở của bài), rồi onBack
            TextButton({ confirmDelete = false; scope.launch { vm.deleteLesson(deck.lessonId); onDeleted(deck.lessonId); onBack() } }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
        },
        // [Nút "Hủy"] -> đóng hộp thoại
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Hủy") } },
    )
}

/** Lời nhắc trên bảng từ và nút "Chọn tất cả". */
@Composable
private fun PickHint(anySkipped: Boolean, onSelectAll: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Bỏ tick từ bạn không muốn học, giữ ít nhất ${WordPick.MIN} từ.", Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // nút ẩn vẫn giữ chỗ để bảng không nhảy khi nó hiện ra
        // [Nút "Chọn tất cả"] -> onSelectAll; chỉ bấm được khi đang có từ bị bỏ
        TextButton(onSelectAll, if (anySkipped) Modifier else Modifier.alpha(0f).clearAndSetSemantics {}, enabled = anySkipped) { Text("Chọn tất cả") }
    }
}

/** Bề rộng cột ô tick, dùng chung cho tiêu đề và các dòng để hai cột chữ thẳng nhau. */
private val CheckColumn = 34.dp

@Composable
private fun WordTable(words: List<VocabEntry>, picked: Set<Int>, canSkip: Boolean, onToggle: (id: Int) -> Unit) {
    AppCard {
        Column {
            Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary).padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (canSkip) Spacer(Modifier.width(CheckColumn))
                Text("Tiếng Anh", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("Nghĩa", Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
            val stripe = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
            words.forEachIndexed { i, w ->
                val on = w.id in picked
                // [Cả dòng từ] bấm -> onToggle(id); ô Checkbox chỉ để hiển thị
                val tick = if (canSkip) Modifier.toggleable(on, role = Role.Checkbox) { onToggle(w.id) }.heightIn(min = 48.dp) else Modifier
                val faded = if (on) Modifier else Modifier.alpha(0.4f)
                Row(
                    Modifier.fillMaxWidth().background(if (i % 2 == 1) stripe else Color.Transparent).then(tick).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (canSkip) Box(Modifier.width(CheckColumn)) { Checkbox(on, onCheckedChange = null) }
                    Text(w.word, Modifier.weight(1f).then(faded), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(w.meaning, Modifier.weight(1f).padding(start = 10.dp).then(faded), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Loading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}
