package com.example.studyheros.ui.chunks

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.model.Chunk
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.ChunkSelection
import com.example.studyheros.ui.common.rememberSpeaker
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.SelectableCard
import com.example.studyheros.ui.components.SpeakButton
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.Teal500
import com.example.studyheros.R

/*
 * MÀN: Chọn cụm muốn học (chọn 3 đến 6 cụm của bài để luyện)
 *
 * AI MỞ MÀN NÀY
 *  - Bài của chủ đề: nút "Tiếp tục chọn cụm" ở màn Chọn bài học.
 *  - Bài tự tạo: nút "Ôn luyện toàn diện" ở màn danh sách từ (FlashCardWordListScreen).
 *  - Mũi tên quay lại ở màn Nối cụm, hoặc mở lại lượt đang dở ở bước chọn cụm: AppRoot.
 * Cụm do AppRoot truyền vào (LessonViewModel.chunks). Màn chỉ báo cụm đã chọn ra ngoài; AppRoot giao cho
 * LessonViewModel.startGames -> SessionStore -> bảng lesson_session. Đang chọn dở thì chưa lưu vào database.
 *
 * THAO TÁC TRÊN MÀN      | CHẠY GÌ                  | KẾT QUẢ
 * Thẻ cụm                | ChunkSelection.toggle    | chọn hoặc bỏ chọn, tối đa 6
 * Nút loa trên thẻ       | speak(c.example)         | đọc câu ví dụ của cụm
 * "Bắt đầu luyện"        | onContinue               | sang màn Nối cụm
 * Mũi tên quay lại       | onBack                   | về Chọn bài học; bài tự tạo thì về danh sách từ của bài
 */

@Composable
fun LessonChunkPickerScreen(
    question: Question,
    chunks: List<Chunk>,
    onBack: () -> Unit,
    onContinue: (List<Chunk>) -> Unit,
    modifier: Modifier = Modifier,
    vm: LessonChunkPickerViewModel = viewModel(),
) {
    var selected by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val speak = rememberSpeaker()
    val learned by remember(chunks) { vm.learned(chunks) }.collectAsState(emptySet())

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader("Chọn cụm muốn học", question.text, onBack = onBack)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(chunks, key = { it.id }) { c ->
                // [Thẻ cụm] -> ChunkSelection.toggle; [Nút loa] -> đọc câu ví dụ (không đọc riêng cụm)
                ChunkCard(c, c.id in selected, c.id in learned, onToggle = {
                    selected = ChunkSelection.toggle(selected.toSet(), c.id).toList()
                }, onSpeak = { speak(c.example) })
            }
        }
        BottomActions {
            Text(
                if (selected.size < ChunkSelection.MIN) "Đã chọn ${selected.size}/${ChunkSelection.MAX} cụm · chọn ít nhất ${ChunkSelection.MIN} cụm"
                else "Đã chọn ${selected.size}/${ChunkSelection.MAX} cụm",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            // [Nút "Bắt đầu luyện"] -> onContinue(cụm đã chọn, theo thứ tự trong bài); chỉ bấm được khi chọn đủ 3 cụm
            PrimaryButton("Bắt đầu luyện", { onContinue(chunks.filter { it.id in selected }) }, enabled = ChunkSelection.canStart(selected))
        }
    }
}

@Composable
private fun ChunkCard(c: Chunk, selected: Boolean, learned: Boolean, onToggle: () -> Unit, onSpeak: () -> Unit) {
    SelectableCard(selected, onToggle, trailing = { SpeakButton(onSpeak) }) {
        Text(c.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(c.meaning, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("“${c.example}”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 6.dp))
        // xanh gốc chìm trên nền thẻ đang chọn nên tô đậm hơn (sáng hơn ở chế độ tối)
        if (learned) Pill("Đã học", lerp(Teal500, if (Appearance.isDark()) Color.White else Color.Black, 0.35f), Modifier.padding(top = 8.dp), icon = R.drawable.sym_check)
    }
}
