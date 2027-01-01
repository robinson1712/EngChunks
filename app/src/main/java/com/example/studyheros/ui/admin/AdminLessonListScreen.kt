package com.example.studyheros.ui.admin

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Teal500
import androidx.compose.material3.IconButton
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.FieldShape
import com.example.studyheros.ui.components.appFieldColors
import com.example.studyheros.ui.components.topicIcon

fun statusColor(s: LessonStatus): Color = when (s) {
    LessonStatus.DRAFT -> Amber500
    LessonStatus.PUBLISHED -> Teal500
    LessonStatus.HIDDEN -> Color(0xFF94A3B8)
}

/*
 * MÀN: Quản lý bài học (chỉ admin: xem, lọc, đổi trạng thái, xoá và đẩy bài học chung)
 *
 * AI MỞ MÀN NÀY
 *  - Dòng "Quản lý bài học" ở Hồ sơ: AppRoot (Screen.Admin). Thao tác giao cho AdminLessonListViewModel -> AdminRepository
 *    -> bảng topics, questions, chunks rồi gửi Firestore.
 *  - Lưu, xoá hoặc rời form bài học cũng quay về đây.
 * Danh sách đọc từ Room qua AdminLessonListViewModel; màn này không tự ghi.
 *
 * THAO TÁC TRÊN MÀN                     | CHẠY GÌ               | KẾT QUẢ
 * Mũi tên quay lại                      | onBack                | về Hồ sơ
 * "Tìm theo tên bài hoặc chủ đề"        | vm.setQuery           | lọc danh sách
 * "Tất cả", "Nháp", "Đã xuất bản", "Ẩn" | vm.setStatus          | lọc theo trạng thái, bấm lại thì bỏ lọc
 * "Mọi chủ đề", ô từng chủ đề           | vm.setTopic           | lọc theo chủ đề, bấm lại thì bỏ lọc
 * "Sửa"                                 | onEdit                | mở form của bài
 * Nút ba chấm "Thêm thao tác"           | mở menu               | hiện các trạng thái khác và "Xoá"
 * "Xuất bản", "Chuyển về Nháp", "Ẩn khỏi người học" | vm.setQuestionStatus | đổi trạng thái, gửi máy chủ
 * "Xoá" (menu), rồi "Xoá" / "Hủy"       | vm.delete             | xoá bài trên máy và máy chủ, hoặc thôi
 * "Thêm bài học"                        | onEdit(null)          | mở form trống
 * "Đẩy tất cả bài lên máy chủ"          | mở hộp thoại          | hỏi lại
 * "Đẩy lên" / "Hủy"                     | vm.uploadAll          | ghi mọi bài lên Firestore, hoặc thôi
 */
/** Quản lý bài học (chỉ admin): danh sách mọi bài học, tìm theo tên, lọc Nháp/Đã xuất bản/Ẩn và chủ đề, đổi trạng thái nhanh. */
@Composable
fun AdminLessonListScreen(onBack: () -> Unit, onEdit: (questionId: String?) -> Unit, modifier: Modifier = Modifier) {
    val vm: AdminLessonListViewModel = viewModel()
    val ui by vm.state.collectAsState()
    var deleting by remember { mutableStateOf<Question?>(null) }
    var confirmUpload by remember { mutableStateOf(false) }
    val topicsById = ui.topics.associateBy { it.id }
    val f = ui.filter

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader(
            "Quản lý bài học",
            "${ui.all.size} bài học · ${ui.counts[LessonStatus.PUBLISHED]} đã xuất bản · ${ui.counts[LessonStatus.DRAFT]} nháp · ${ui.counts[LessonStatus.HIDDEN]} ẩn",
            onBack = onBack,
        )
        Column(Modifier.padding(top = 8.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // [Ô "Tìm theo tên bài hoặc chủ đề"] -> vm.setQuery
            OutlinedTextField(
                f.query, vm::setQuery, placeholder = { Text("Tìm theo tên bài hoặc chủ đề") }, singleLine = true,
                leadingIcon = { AppIcon(R.drawable.sym_search, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                shape = FieldShape, colors = appFieldColors(), modifier = Modifier.fillMaxWidth().padding(horizontal = ScreenPadding),
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // [Ô "Tất cả", "Nháp", "Đã xuất bản", "Ẩn"] -> vm.setStatus; bấm lại ô đang chọn thì bỏ lọc
                FilterChip(f.status == null, { vm.setStatus(null) }, { Text("Tất cả (${ui.all.size})") })
                LessonStatus.entries.forEach { s -> FilterChip(f.status == s, { vm.setStatus(if (f.status == s) null else s) }, { Text("${s.label} (${ui.counts[s]})") }) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = ScreenPadding), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // [Ô "Mọi chủ đề", ô từng chủ đề] -> vm.setTopic; bấm lại ô đang chọn thì bỏ lọc
                FilterChip(f.topicId == null, { vm.setTopic(null) }, { Text("Mọi chủ đề") })
                ui.topics.forEach { t ->
                    val icon = topicIcon(t.emoji)
                    FilterChip(
                        f.topicId == t.id, { vm.setTopic(if (f.topicId == t.id) null else t.id) }, { Text(if (icon == null) t.emoji + " " + t.name else t.name) },
                        leadingIcon = icon?.let { res -> { AppIcon(res, size = 18.dp) } },
                    )
                }
            }
            vm.serverStatus?.let {
                Text(it, Modifier.padding(horizontal = ScreenPadding), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (ui.shown.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth()) {
            EmptyState(R.drawable.sym_search, "Không có bài học nào khớp", "Thử đổi từ khoá hoặc bộ lọc, hoặc bấm “Thêm bài học”.")
        } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = ScreenPadding, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(ui.shown, key = { it.id }) { q ->
                val t = topicsById[q.topicId]
                var menu by remember { mutableStateOf(false) }
                AppCard {
                    Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(q.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            val icon = t?.let { topicIcon(it.emoji) }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                icon?.let { AppIcon(it, size = 14.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                                Text(
                                    (t?.let { if (icon == null) it.emoji + " " + it.name else it.name } ?: "Chủ đề đã xoá") + " · ${q.chunkIds.size} cụm",
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Pill(q.status.label, statusColor(q.status))
                        }
                        // [Nút "Sửa"] -> onEdit (mở AdminLessonEditScreen)
                        TextButton({ onEdit(q.id) }) { Text("Sửa") }
                        Box {
                            // [Nút ba chấm] -> mở menu của bài
                            IconButton({ menu = true }) { AppIcon(R.drawable.sym_more_vert, description = "Thêm thao tác") }
                            DropdownMenu(menu, { menu = false }) {
                                LessonStatus.entries.filter { it != q.status }.forEach { s ->
                                    val label = when (s) { LessonStatus.PUBLISHED -> "Xuất bản"; LessonStatus.DRAFT -> "Chuyển về Nháp"; LessonStatus.HIDDEN -> "Ẩn khỏi người học" }
                                    // [Mục "Xuất bản", "Chuyển về Nháp", "Ẩn khỏi người học"] -> vm.setQuestionStatus; không hiện trạng thái đang có
                                    DropdownMenuItem({ Text(label) }, { menu = false; vm.setQuestionStatus(q, s) })
                                }
                                // [Mục "Xoá"] -> mở hộp thoại xác nhận
                                DropdownMenuItem({ Text("Xoá", color = MaterialTheme.colorScheme.error) }, { menu = false; deleting = q })
                            }
                        }
                    }
                }
            }
        }
        BottomActions {
            // [Nút "Thêm bài học"] -> onEdit(null)
            PrimaryButton("Thêm bài học", { onEdit(null) }, icon = R.drawable.sym_add)
            // [Nút "Đẩy tất cả bài lên máy chủ"] -> mở hộp thoại; đang gửi thì mờ và đổi chữ
            SecondaryButton(
                if (vm.uploading) "Đang gửi lên máy chủ…" else "Đẩy tất cả bài lên máy chủ", { confirmUpload = true },
                enabled = !vm.uploading, icon = R.drawable.sym_cloud_upload,
            )
        }
    }

    deleting?.let { q ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xoá bài học?") },
            text = { Text("“${q.text}” sẽ bị xoá trên máy và trên máy chủ. Nếu chỉ muốn tạm gỡ khỏi người học, hãy chọn Ẩn.") },
            // [Nút "Xoá"] -> vm.delete; "Hủy" hoặc chạm ra ngoài -> đóng hộp thoại
            confirmButton = { TextButton({ vm.delete(q); deleting = null }) { Text("Xoá", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton({ deleting = null }) { Text("Hủy") } },
        )
    }
    if (confirmUpload) AlertDialog(
        onDismissRequest = { confirmUpload = false },
        title = { Text("Đẩy tất cả bài lên máy chủ?") },
        text = { Text("Ghi toàn bộ ${ui.all.size} bài học cùng chủ đề và cụm trên máy này lên Firestore (ghi đè bản trên máy chủ). Dùng lần đầu khi máy chủ còn trống.") },
        // [Nút "Đẩy lên"] -> vm.uploadAll; "Hủy" hoặc chạm ra ngoài -> đóng hộp thoại
        confirmButton = { TextButton({ confirmUpload = false; vm.uploadAll() }) { Text("Đẩy lên") } },
        dismissButton = { TextButton({ confirmUpload = false }) { Text("Hủy") } },
    )
}

