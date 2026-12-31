package com.example.studyheros.ui.notebook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.CardStudy
import com.example.studyheros.domain.FullPractice
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.components.SelectableCard
import com.example.studyheros.ui.components.isShortScreen
import com.example.studyheros.ui.vocab.FullPracticeDialog
import com.example.studyheros.ui.vocab.FullPracticeViewModel
import com.example.studyheros.ui.vocab.PracticePrep
import kotlinx.coroutines.launch

/**
 * Học thẻ trong Sổ tay: chọn thẻ (xem [com.example.studyheros.domain.CardStudy]) rồi chọn cách học. Tìm và lọc như màn Sổ tay;
 * thẻ đã chọn vẫn được giữ khi đang không hiện. Ôn luyện toàn diện cần câu ví dụ nên từ nào thiếu thì hỏi trước khi vào.
 *
 * @param initialFilter bộ lọc của Sổ tay lúc bấm "Học thẻ".
 * @param initialPicked thẻ được chọn sẵn: vừa học xong quay lại thì chọn kiểu học khác được ngay.
 * @param onPractice nhận các thẻ đều đã có câu dùng được.
 */
@Composable
fun CardPickScreen(
    initialFilter: NotebookFilter,
    initialPicked: List<String>,
    onTyping: (ids: List<String>) -> Unit,
    onMatch: (ids: List<String>) -> Unit,
    onPractice: (ids: List<String>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    vm: NotebookViewModel = viewModel(),
    practice: FullPracticeViewModel = viewModel(),
) {
    remember(vm) { vm.start(initialFilter) }
    val ui = vm.state.collectAsState().value
    val snapshot = vm.content.collectAsState().value
    var picked by rememberSaveable { mutableStateOf(initialPicked) }
    var preparing by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var chunks by remember { mutableStateOf<List<Chunk>?>(null) }
    val prep by practice.prep.collectAsState()
    val scope = rememberCoroutineScope()

    val cards = ui?.cards.orEmpty()
    // chưa đọc xong sổ tay thì giữ nguyên lựa chọn, không coi là các thẻ đã mất
    val selected = if (ui == null) picked else CardStudy.present(picked, cards)
    val clashes = CardStudy.clashes(selected, cards)
    val ready = ui != null && CardStudy.canStart(selected)

    fun closePreparing() {
        preparing = false
        practice.reset()
    }
    // thẻ bị xoá làm còn quá ít thì bỏ luôn việc chuẩn bị, để chọn thêm thẻ khác không tự bật lại hộp thoại
    LaunchedEffect(preparing, ready) { if (preparing && ui != null && !ready) closePreparing() }
    // thẻ vừa được viết câu, sửa hoặc xoá thì xét lại
    LaunchedEffect(preparing, selected, cards) { if (preparing) chunks = vm.studyChunks(selected) }
    // viết xong một lượt mà đủ câu thì vào luôn
    LaunchedEffect(prep) {
        if (!preparing || prep != PracticePrep.Written) return@LaunchedEffect
        val fresh = vm.studyChunks(selected)
        chunks = fresh
        if (CardStudy.playable(selected, fresh)) {
            closePreparing()
            onPractice(selected)
        }
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Học thẻ", "Chọn ${CardStudy.MIN}–${CardStudy.MAX} từ muốn học", onBack = onBack)
        // ô tìm và chip cuộn cùng danh sách: màn hình ngang còn rất ít chỗ giữa tiêu đề và các nút
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (ui != null) {
                item(key = "filters") { NotebookFilters(ui, snapshot, vm) }
                val shown = ui.shown.filter { it.meaning.isNotBlank() }
                if (shown.isEmpty()) item {
                    if (cards.isEmpty()) EmptyState("📒", "Sổ tay còn trống")
                    else EmptyState("🔍", "Không có thẻ nào khớp", "Thử đổi từ khoá hoặc bộ lọc.")
                }
                items(shown, key = { it.id }) { c ->
                    val clash = c.id in clashes
                    SelectableCard(
                        c.id in selected,
                        onToggle = { picked = CardStudy.toggle(selected, c.id, cards) },
                        modifier = Modifier.padding(horizontal = ScreenPadding).alpha(if (clash) 0.5f else 1f),
                    ) {
                        Text(c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(c.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (c.example.isNotBlank()) Text("“${c.example}”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 6.dp))
                        Text(
                            topicLabel(c.topicId, snapshot) + " · " + reviewLabel(c, ui.today),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                        )
                        if (clash) Text("Trùng cụm với thẻ đã chọn", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        if (ui != null) StudyActions(
            text = when {
                cards.size < CardStudy.MIN -> "Sổ tay mới có ${cards.size} thẻ, cần ít nhất ${CardStudy.MIN} thẻ để học"
                selected.size < CardStudy.MIN -> "Đã chọn ${selected.size}/${CardStudy.MAX} từ · chọn ít nhất ${CardStudy.MIN} từ"
                else -> "Đã chọn ${selected.size}/${CardStudy.MAX} từ"
            },
            enabled = ready,
            onClear = if (selected.isEmpty()) null else ({ picked = emptyList() }),
            onPractice = {
                scope.launch {
                    val found = vm.studyChunks(selected)
                    if (CardStudy.playable(selected, found)) onPractice(selected)
                    else {
                        chunks = found
                        preparing = true
                    }
                }
            },
            onMatch = { onMatch(selected) },
            onTyping = { onTyping(selected) },
        )
    }

    val editing = cards.firstOrNull { it.id == editingId }
    if (editing != null) CardForm(
        // form sửa thẻ có sẵn không gợi ý cụm từ nên không cần nối phần gợi ý
        editing, cards, snapshot, hint = null, onTextTyped = {}, onRetryHint = {}, onPicked = {},
        onDismiss = { editingId = null }, onSave = { vm.save(it); editingId = null },
    )

    val found = chunks
    // còn dưới số thẻ tối thiểu (thẻ bị xoá do đồng bộ) thì hộp thoại không còn ý nghĩa
    if (preparing && ready && editing == null && found != null) {
        val byId = found.associateBy { it.id }
        val missing = CardStudy.entries(selected, cards).filter { w -> byId[w.cardId]?.let { FullPractice.fits(it) } != true }
        val (blank, wrong) = missing.partition { it.example.isBlank() }
        val first = missing.firstOrNull()
        FullPracticeDialog(
            total = selected.size,
            missing = missing.size,
            prep = prep,
            onWrite = if (blank.isEmpty()) null else ({ practice.writeCards(blank) }),
            onStart = {
                closePreparing()
                val lacking = missing.mapTo(HashSet()) { it.cardId }
                onPractice(selected.filterNot { it in lacking })
            },
            onEdit = first?.let { w -> { practice.reset(); editingId = w.cardId } },
            onDismiss = ::closePreparing,
            min = CardStudy.MIN,
            editLabel = "Tự viết câu cho “${first?.word.orEmpty()}”",
            note = listOfNotNull(
                blank.takeIf { it.isNotEmpty() }?.let { l -> "Chưa có câu: " + l.joinToString { it.word } },
                wrong.takeIf { it.isNotEmpty() }?.let { l -> "Câu chưa chứa đúng từ: " + l.joinToString { it.word } },
            ).joinToString("\n"),
            unwritten = blank.size,
        )
    }
}

/** Số từ đã chọn và ba cách học. Điện thoại xoay ngang thì gom vào một hàng, không thì danh sách thẻ bên trên không còn chỗ. */
@Composable
private fun StudyActions(text: String, enabled: Boolean, onClear: (() -> Unit)?, onPractice: () -> Unit, onMatch: () -> Unit, onTyping: () -> Unit) {
    @Composable
    fun Count(modifier: Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onClear != null) TextButton(onClear) { Text("Bỏ chọn") }
    }
    BottomActions {
        if (isShortScreen()) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Count(Modifier.weight(1.2f))
            PrimaryButton("🎯  Ôn toàn diện", onPractice, Modifier.weight(1f), enabled)
            SecondaryButton("🔗  Nối từ", onMatch, Modifier.weight(0.8f), enabled)
            SecondaryButton("⌨️  Gõ chữ", onTyping, Modifier.weight(0.8f), enabled)
        } else {
            Count(Modifier.fillMaxWidth())
            PrimaryButton("🎯  Ôn luyện toàn diện", onPractice, enabled = enabled)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("🔗  Nối từ", onMatch, Modifier.weight(1f), enabled)
                SecondaryButton("⌨️  Gõ chữ", onTyping, Modifier.weight(1f), enabled)
            }
        }
    }
}
