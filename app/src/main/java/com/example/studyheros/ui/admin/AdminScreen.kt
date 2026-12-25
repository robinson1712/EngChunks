package com.example.studyheros.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.data.repository.AdminRepository
import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.BottomActions
import com.example.studyheros.ui.components.EmptyState
import com.example.studyheros.ui.components.GradientHeader
import com.example.studyheros.ui.components.Pill
import com.example.studyheros.ui.components.PrimaryButton
import com.example.studyheros.ui.components.ScreenPadding
import com.example.studyheros.ui.components.SecondaryButton
import com.example.studyheros.ui.components.TileShape
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Teal500

fun statusColor(s: LessonStatus): Color = when (s) {
    LessonStatus.DRAFT -> Amber500
    LessonStatus.PUBLISHED -> Teal500
    LessonStatus.HIDDEN -> Color(0xFF94A3B8)
}

/** Quản lý bài học (chỉ admin): danh sách mọi câu hỏi, tìm theo tên, lọc Nháp/Đã xuất bản/Ẩn và chủ đề, đổi trạng thái nhanh. */
@Composable
fun AdminScreen(onBack: () -> Unit, onEdit: (questionId: String?) -> Unit, modifier: Modifier = Modifier) {
    val vm: AdminViewModel = viewModel()
    val ui by vm.state.collectAsState()
    var deleting by remember { mutableStateOf<Question?>(null) }
    var confirmUpload by remember { mutableStateOf(false) }
    val topicsById = ui.topics.associateBy { it.id }
    val f = ui.filter

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader(
            "Quản lý bài học",
            "${ui.all.size} câu hỏi · ${ui.counts[LessonStatus.PUBLISHED]} đã xuất bản · ${ui.counts[LessonStatus.DRAFT]} nháp · ${ui.counts[LessonStatus.HIDDEN]} ẩn",
            onBack = onBack,
        )
        Column(Modifier.padding(top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                f.query, vm::setQuery, placeholder = { Text("Tìm theo câu hỏi hoặc chủ đề") }, leadingIcon = { Text("🔍") }, singleLine = true,
                shape = TileShape, modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface, focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(f.status == null, { vm.setStatus(null) }, { Text("Tất cả (${ui.all.size})") })
                LessonStatus.entries.forEach { s -> FilterChip(f.status == s, { vm.setStatus(if (f.status == s) null else s) }, { Text("${s.label} (${ui.counts[s]})") }) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(f.topicId == null, { vm.setTopic(null) }, { Text("Mọi chủ đề") })
                ui.topics.forEach { t -> FilterChip(f.topicId == t.id, { vm.setTopic(if (f.topicId == t.id) null else t.id) }, { Text(t.emoji + " " + t.name) }) }
            }
            AdminRepository.serverStatus?.let {
                Text(it, Modifier.padding(horizontal = ScreenPadding), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (ui.shown.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth()) {
            EmptyState("🔍", "Không có câu hỏi nào khớp", "Thử đổi từ khoá hoặc bộ lọc, hoặc bấm “Thêm câu hỏi”.")
        } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ui.shown, key = { it.id }) { q ->
                val t = topicsById[q.topicId]
                var menu by remember { mutableStateOf(false) }
                AppCard {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(q.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                (t?.let { it.emoji + " " + it.name } ?: "Chủ đề đã xoá") + " · ${q.chunkIds.size} cụm",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Pill(q.status.label, statusColor(q.status))
                        }
                        TextButton({ onEdit(q.id) }) { Text("Sửa") }
                        Box {
                            TextButton({ menu = true }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
                            DropdownMenu(menu, { menu = false }) {
                                LessonStatus.entries.filter { it != q.status }.forEach { s ->
                                    val label = when (s) { LessonStatus.PUBLISHED -> "Xuất bản"; LessonStatus.DRAFT -> "Chuyển về Nháp"; LessonStatus.HIDDEN -> "Ẩn khỏi người học" }
                                    DropdownMenuItem({ Text(label) }, { menu = false; vm.setQuestionStatus(q, s) })
                                }
                                DropdownMenuItem({ Text("Xoá", color = MaterialTheme.colorScheme.error) }, { menu = false; deleting = q })
                            }
                        }
                    }
                }
            }
        }
        BottomActions {
            PrimaryButton("＋  Thêm câu hỏi", { onEdit(null) })
            SecondaryButton(if (AdminRepository.uploading) "Đang gửi lên máy chủ…" else "⬆  Đẩy tất cả bài lên máy chủ", { confirmUpload = true }, enabled = !AdminRepository.uploading)
        }
    }

    deleting?.let { q ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xoá câu hỏi?") },
            text = { Text("“${q.text}” sẽ bị xoá trên máy và trên máy chủ. Nếu chỉ muốn tạm gỡ khỏi người học, hãy chọn Ẩn.") },
            confirmButton = { TextButton({ vm.delete(q); deleting = null }) { Text("Xoá", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ deleting = null }) { Text("Hủy") } },
        )
    }
    if (confirmUpload) AlertDialog(
        onDismissRequest = { confirmUpload = false },
        title = { Text("Đẩy tất cả bài lên máy chủ?") },
        text = { Text("Ghi toàn bộ ${ui.all.size} câu hỏi cùng chủ đề và cụm trên máy này lên Firestore (ghi đè bản trên máy chủ). Dùng lần đầu khi máy chủ còn trống.") },
        confirmButton = { TextButton({ confirmUpload = false; vm.uploadAll() }) { Text("Đẩy lên") } },
        dismissButton = { TextButton({ confirmUpload = false }) { Text("Hủy") } },
    )
}

