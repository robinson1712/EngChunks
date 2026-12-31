package com.example.studyheros.ui.vocab

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import com.example.studyheros.domain.FullPractice
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.MyLessonForm
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import kotlinx.coroutines.launch

/** Thêm ([lessonId] = null) hoặc sửa bài học tự tạo: tên bài và nhiều từ, mỗi từ gồm tiếng Anh và nghĩa. */
@Composable
fun MyLessonEditScreen(lessonId: String?, onSaved: (lessonId: String) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val vm: MyLessonEditViewModel = viewModel()
    LaunchedEffect(lessonId) { vm.start(lessonId) }
    val submitted by vm.submitted.collectAsState()
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val hint by vm.hint.collectAsState()
    val asking by vm.asking.collectAsState()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val d = vm.draft.collectAsState().value ?: return
    val errors = MyLessonForm.validate(d.title, d.rows)

    fun leave() { if (vm.changed) confirmLeave = true else onBack() }
    BackHandler { leave() }

    // hộp thoại xin đồng ý nằm trong dòng đang chờ: xoay màn hình mà dòng đó ra ngoài vùng vẽ thì phải cuộn tới, không thì mất hộp thoại
    val waiting = hint?.takeIf { it.hint == PhraseHint.NoConsent }?.rowId ?: asking.entries.firstOrNull { it.value == PhraseHint.NoConsent }?.key
    LaunchedEffect(waiting) {
        val at = d.rows.indexOfFirst { it.id == waiting } + 1 // mục 0 là tên bài
        if (at > 0 && list.layoutInfo.visibleItemsInfo.none { it.index == at }) list.scrollToItem(at)
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        GradientHeader(if (d.isNew) "Thêm bài học" else "Sửa bài học", "${d.rows.count { !it.blank }}/${MyLessonForm.MAX_WORDS} từ", onBack = ::leave)
        LazyColumn(
            Modifier.weight(1f), list, contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "title") {
                Field(d.title, vm::setTitle, "Tên bài học *", errors.title?.takeIf { submitted })
                errors.words?.takeIf { submitted }?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            }
            itemsIndexed(d.rows, key = { _, r -> r.id }) { i, r ->
                val e = errors.rows[r.id]?.takeIf { submitted }
                AppCard {
                    Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Từ ${i + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            TextButton({ vm.removeRow(r.id) }) { Text("Xoá", color = MaterialTheme.colorScheme.error) }
                        }
                        val meaning = remember { FocusRequester() }
                        val word = remember { BringIntoViewRequester() }
                        var typing by remember { mutableStateOf(false) }
                        val rowHint = hint?.takeIf { it.rowId == r.id }?.hint
                        // gợi ý hiện bên dưới ô đang gõ nên có thể bị bàn phím che: cuộn cho thấy cả hai
                        LaunchedEffect(rowHint) { if (rowHint != null && typing) word.bringIntoView() }
                        Column(Modifier.bringIntoViewRequester(word), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Field(r.word, { vm.setWord(r, it) }, "Tiếng Anh", e?.word, Modifier.onFocusChanged { typing = it.isFocused })
                            if (rowHint != null) PhraseSuggestions(rowHint, onPick = { vm.pick(r.id, it); meaning.requestFocus() }, onRetry = vm::askHint, onDecline = vm::declineHint)
                        }
                        Field(r.meaning, { vm.setRow(r.copy(meaning = it)) }, "Nghĩa tiếng Việt", e?.meaning, Modifier.focusRequester(meaning))
                        if (!r.blank) {
                            Field(r.example, { vm.setRow(r.copy(example = it)) }, "Câu ví dụ", e?.example, lines = EXAMPLE_LINES)
                            ExampleHelp(r, asking[r.id], vm.canAsk, onAsk = { vm.suggestExample(r) }, onDecline = { vm.declineExample(r.id) })
                            Field(r.exampleVi, { vm.setRow(r.copy(exampleVi = it)) }, "Nghĩa của câu", e?.exampleVi, lines = EXAMPLE_LINES)
                        }
                    }
                }
            }
        }
        BottomActions {
            // một hàng để còn chỗ nhập khi bàn phím đang mở
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("＋  Thêm từ", {
                    vm.addRow()
                    scope.launch { list.animateScrollToItem(vm.draft.value?.rows?.size ?: 0) } // mục 0 là tên bài
                }, Modifier.weight(1f), enabled = d.rows.size < MyLessonForm.MAX_WORDS)
                PrimaryButton("Lưu bài học", {
                    scope.launch {
                        val id = vm.save()
                        if (id != null) onSaved(id)
                        else if (errors.title != null || errors.words != null) list.animateScrollToItem(0)
                        else d.rows.indexOfFirst { it.id in errors.rows }.takeIf { it >= 0 }?.let { list.animateScrollToItem(it + 1) }
                    }
                }, Modifier.weight(1f))
            }
        }
    }

    if (confirmLeave) AlertDialog(
        onDismissRequest = { confirmLeave = false },
        title = { Text("Bỏ thay đổi?") },
        text = { Text("Các thay đổi chưa lưu sẽ mất.") },
        confirmButton = { TextButton({ confirmLeave = false; onBack() }) { Text("Bỏ thay đổi", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmLeave = false }) { Text("Ở lại") } },
    )
}

/** Dưới ô câu: nút nhờ Gemini viết khi chưa có câu dùng được, vòng quay khi đang hỏi, hoặc lý do không lấy được. */
@Composable
private fun ExampleHelp(row: MyLessonForm.Row, state: PhraseHint?, canAsk: Boolean, onAsk: () -> Unit, onDecline: () -> Unit) {
    when {
        state == PhraseHint.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
            Text("Đang viết câu…", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        state != null -> PhraseHintMessage(state, onAsk, onDecline)
        canAsk && row.word.isNotBlank() && !FullPractice.fits(MyLessonForm.clean(row.word), MyLessonForm.clean(row.example)) ->
            TextButton(onAsk) { Text("✨ Gợi ý câu") }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String, error: String?, modifier: Modifier = Modifier, lines: Int = 1) {
    OutlinedTextField(
        value, onChange, modifier.fillMaxWidth(), label = { Text(label) }, singleLine = lines == 1, maxLines = lines, isError = error != null,
        supportingText = error?.let { { Text(it) } }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )
}

private const val EXAMPLE_LINES = 3
