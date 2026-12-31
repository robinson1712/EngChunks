package com.example.studyheros.ui.leaderboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.Account
import com.example.studyheros.domain.Leaderboard
import com.example.studyheros.domain.RankedEntry
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.AccountAvatar
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.GradientHeader
import java.time.Instant
import java.time.format.DateTimeFormatter

private val LoadedFormat = DateTimeFormatter.ofPattern("HH:mm dd/MM")

/*
 * MÀN: Xếp hạng tuần (top người học theo XP tuần này hoặc tuần trước)
 *
 * AI MỞ MÀN NÀY
 *  - Bấm thẻ "Xếp hạng tuần" ở Trang chủ: AppRoot (Screen.Leaderboard).
 * Dữ liệu lấy từ LeaderboardViewModel -> LeaderboardRepository -> Firestore. Khách chỉ thấy lời mời đăng nhập.
 *
 * THAO TÁC TRÊN MÀN                 | CHẠY GÌ                   | KẾT QUẢ
 * Mũi tên quay lại                  | onBack                    | Về Trang chủ
 * "Tuần này" / "Tuần trước"         | vm.selectLastWeek         | Tải bảng của tuần đã chọn
 * "Làm mới"                         | vm.load                   | Đồng bộ rồi tải lại
 * "Thử lại" (khi không tải được)    | vm.load                   | Tải lại
 * "Đăng nhập" (khi là khách)        | onLogin                   | Mở Hồ sơ
 */
@Composable
fun LeaderboardScreen(onBack: () -> Unit, onLogin: () -> Unit, modifier: Modifier = Modifier) {
    val vm: LeaderboardViewModel = viewModel()
    val ui by vm.state.collectAsState()
    val data = ui.data

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader(
            "Xếp hạng tuần",
            Leaderboard.range(ui.weekId) + if (ui.lastWeek) " · đã kết thúc" else " · còn ${Leaderboard.daysLeft(vm.today)} ngày",
            // [Mũi tên quay lại] -> onBack
            onBack = onBack,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            listOf(false to "Tuần này", true to "Tuần trước").forEachIndexed { i, (last, label) ->
                // [Tab "Tuần này" / "Tuần trước"] -> vm.selectLastWeek
                SegmentedButton(ui.lastWeek == last, { vm.selectLastWeek(last) }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
            }
        }

        when {
            ui.error == "guest" -> Message("🏆", "Đăng nhập để vào bảng xếp hạng", "Bảng xếp hạng chỉ tính XP của tài khoản đã đăng nhập.") {
                // [Nút "Đăng nhập"] -> onLogin (mở Hồ sơ); chỉ hiện với khách
                Button(onLogin) { Text("Đăng nhập") }
            }
            data == null && ui.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            // [Nút "Thử lại"] -> vm.load; chỉ hiện khi chưa có dữ liệu nào
            data == null -> Message("📡", "Không tải được bảng xếp hạng", ui.error.orEmpty()) { Button(vm::load) { Text("Thử lại") } }
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    StatusLine(
                        when {
                            ui.loading -> "Đang cập nhật…"
                            data.fromCache && data.loadedAt != null -> "Đang ngoại tuyến · dữ liệu lúc " + LoadedFormat.format(Instant.ofEpochMilli(data.loadedAt).atZone(XpStreak.VN))
                            data.fromCache -> "Đang ngoại tuyến · chưa có dữ liệu đã lưu"
                            else -> "Top ${Leaderboard.TOP} người học nhiều XP nhất"
                        },
                        // [Nút "Làm mới"] -> vm.load
                        enabled = !ui.loading, onRefresh = vm::load,
                    )
                }
                item { MyRankCard(data.myRank, data.myXp, data.rows, ui.lastWeek, data.fromCache) }
                if (data.rows.isEmpty()) item {
                    Text(
                        if (ui.lastWeek) "Tuần trước chưa có ai ghi điểm." else "Chưa có ai ghi điểm tuần này. Học một bài để đứng đầu bảng!",
                        Modifier.fillMaxWidth().padding(top = 32.dp), textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(data.rows, key = { it.entry.uid }) { RankRow(it) }
            }
        }
    }
}

@Composable
private fun StatusLine(text: String, enabled: Boolean, onRefresh: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // [Nút "Làm mới"] -> onRefresh; đang tải thì khoá
        TextButton(onRefresh, enabled = enabled) { Text("Làm mới") }
    }
}

@Composable
private fun MyRankCard(rank: Int?, xp: Int, rows: List<RankedEntry>, lastWeek: Boolean, fromCache: Boolean) {
    val target = Leaderboard.nextTarget(rows, xp)
    AppCard(container = MaterialTheme.colorScheme.primaryContainer, border = BorderStroke(0.dp, MaterialTheme.colorScheme.primaryContainer)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Hạng của bạn", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(
                    when {
                        xp <= 0 -> "Chưa có XP"
                        rank != null -> "#$rank"
                        fromCache -> "Chưa rõ"
                        else -> "Ngoài top ${Leaderboard.TOP}"
                    },
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    when {
                        xp <= 0 && !lastWeek -> "Học hoặc ôn tập để có XP và lên bảng"
                        xp <= 0 -> "Tuần trước bạn chưa học"
                        rank == null && fromCache -> "Hạng sẽ cập nhật khi có mạng"
                        lastWeek -> "Tuần trước bạn được $xp XP"
                        rank == 1 -> "Bạn đang dẫn đầu, giữ vững nhé!"
                        target != null -> "Cần thêm ${target.second} XP để vượt ${target.first.name}"
                        Leaderboard.toEnterTop(rows, xp) != null -> "Cần thêm ${Leaderboard.toEnterTop(rows, xp)} XP để vào top ${Leaderboard.TOP}"
                        else -> "Cố lên để vào top ${Leaderboard.TOP}!"
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text("$xp XP", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun RankRow(r: RankedEntry) {
    val medal = when (r.rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> null }
    AppCard(
        border = if (r.isMe) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(40.dp), contentAlignment = Alignment.Center) {
                Text(
                    medal ?: "#${r.rank}",
                    style = if (medal != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AccountAvatar(Account(r.entry.uid, r.entry.name, null, r.entry.photoUrl), 40.dp, Modifier.padding(horizontal = 10.dp).clip(CircleShape))
            Text(
                r.entry.name + if (r.isMe) " (bạn)" else "", Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge, fontWeight = if (r.isMe) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text("${r.entry.xp} XP", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun Message(icon: String, title: String, body: String, action: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Text(icon, style = MaterialTheme.typography.displayMedium, modifier = Modifier.size(72.dp), textAlign = TextAlign.Center)
        Text(title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (body.isNotEmpty()) Text(body, Modifier.padding(top = 6.dp, bottom = 16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        action()
    }
}
