package com.example.studyheros.ui.questions

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.model.ContentSnapshot
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.theme.StudyHerosTheme
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.topicIcon

/*
 * MÀN: Chọn bài học (chọn chủ đề, rồi chọn một bài để luyện)
 *
 * AI MỞ MÀN NÀY
 *  - Chạm một chủ đề ở Trang chủ: AppRoot (Screen.Questions).
 *  - Mũi tên quay lại ở màn Chọn cụm, hoặc nút "Học bài khác" ở màn Kết quả: AppRoot.
 * Lấy chủ đề và câu hỏi từ LessonPickerViewModel (ContentRepository). Màn này không lưu gì, chỉ báo bài đã chọn ra ngoài;
 * AppRoot giao cho LessonViewModel.openQuestion -> SessionStore -> bảng lesson_session.
 *
 * THAO TÁC TRÊN MÀN          | CHẠY GÌ                | KẾT QUẢ
 * Chip chủ đề                | topicId = t.id         | đổi danh sách bài, bỏ bài đang chọn
 * Thẻ bài học                | selectedId = q.id      | thẻ được tô, nút dưới sáng lên
 * "Tiếp tục chọn cụm"        | onContinue             | sang màn Chọn cụm
 * Mũi tên quay lại           | onBack                 | về Trang chủ
 */

@Composable
fun LessonPickerScreen(
    onContinue: (Question) -> Unit,
    modifier: Modifier = Modifier,
    initialTopicId: String? = null,
    onBack: (() -> Unit)? = null,
    vm: LessonPickerViewModel = viewModel(),
) {
    val content by vm.content.collectAsState()
    LessonPickerContent(content, onContinue, modifier, initialTopicId, onBack)
}

@Composable
private fun LessonPickerContent(
    content: ContentSnapshot,
    onContinue: (Question) -> Unit,
    modifier: Modifier = Modifier,
    initialTopicId: String? = null,
    onBack: (() -> Unit)? = null,
) {
    val topics = content.topics
    var topicId by rememberSaveable { mutableStateOf(initialTopicId?.takeIf { id -> topics.any { it.id == id } } ?: topics.firstOrNull()?.id.orEmpty()) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val questions = content.questions(topicId)
    val selected = questions.find { it.id == selectedId }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // [Mũi tên quay lại] -> onBack
        GradientHeader("Chọn bài học", "Chọn một bài bạn muốn luyện hôm nay", onBack = onBack)
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(topics, key = { it.id }) { t ->
                // [Chip chủ đề] -> đổi topicId và bỏ chọn bài, vì bài cũ không thuộc chủ đề mới
                FilterChip(
                    selected = t.id == topicId,
                    onClick = { topicId = t.id; selectedId = null },
                    label = { Text(if (topicIcon(t.emoji) == null) "${t.emoji} ${t.name}" else t.name) },
                    leadingIcon = topicIcon(t.emoji)?.let { icon -> { AppIcon(icon, size = 18.dp) } },
                )
            }
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(questions.size, key = { questions[it].id }) { i ->
                val q = questions[i]
                // [Thẻ bài học] -> chỉ đánh dấu bài đang chọn, chưa mở gì
                QuestionCard(i + 1, q, q.id == selectedId) { selectedId = q.id }
            }
        }
        // [Nút "Tiếp tục chọn cụm"] -> onContinue(bài); chỉ bấm được khi đã chọn bài
        BottomActions { PrimaryButton("Tiếp tục chọn cụm", { selected?.let(onContinue) }, enabled = selected != null) }
    }
}

@Composable
private fun QuestionCard(number: Int, q: Question, selected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    AppCard(
        Modifier.selectable(selected, onClick = onClick),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        container = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(if (selected) primary else MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$number", fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else primary,
                )
            }
            Column(Modifier.padding(start = 14.dp)) {
                Text(q.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${q.chunkIds.size} cụm gợi ý", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LessonPickerPreview() = StudyHerosTheme {
    LessonPickerContent(
        ContentSnapshot(
            listOf(Topic("work", "Công việc", "💼", 0)),
            listOf(Question("w-1", "work", "What do you usually do at work?", emptyList())),
            emptyList(),
        ),
        onContinue = {},
    )
}
