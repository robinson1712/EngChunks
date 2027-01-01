package com.example.studyheros.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.AccountAvatar
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.SectionTitle
import com.example.studyheros.ui.components.heroBrush
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.Teal500
import androidx.annotation.DrawableRes
import androidx.compose.ui.platform.LocalConfiguration
import com.example.studyheros.R
import com.example.studyheros.ui.components.AppIcon
import com.example.studyheros.ui.components.Chevron
import com.example.studyheros.ui.theme.readableOn

/*
 * MÀN: Trang chủ (chuỗi ngày học, XP, thẻ cần ôn, bài đang học dở và danh sách chủ đề)
 *
 * AI MỞ MÀN NÀY
 *  - Mở app sau khi đăng nhập hoặc chọn khách, bấm tab "Trang chủ", hoặc quay về: AppRoot (Screen.Home).
 * Dữ liệu lấy từ HomeViewModel. Màn không tự ghi gì, chỉ báo ra ngoài để AppRoot đổi màn.
 *
 * THAO TÁC TRÊN MÀN                     | CHẠY GÌ           | KẾT QUẢ
 * Ảnh đại diện                          | onOpenProfile     | Mở Hồ sơ
 * "Đăng nhập" (thẻ chế độ khách)        | onOpenProfile     | Mở Hồ sơ
 * "Ôn ngay"                             | onOpenReview      | Mở Ôn tập
 * Thẻ "Tiếp tục bài đang học"           | onContinue        | Mở lại đúng bước đang dở
 * "Flash card"                          | onOpenVocab       | Mở Flash card
 * "Ôn tập"                              | onOpenReview      | Mở Ôn tập
 * "Xếp hạng tuần"                       | onOpenLeaderboard | Mở Xếp hạng tuần
 * Thẻ một chủ đề                        | onOpenTopic       | Mở danh sách bài của chủ đề
 */
@Composable
fun HomeScreen(
    onOpenTopic: (topicId: String) -> Unit,
    onContinue: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenVocab: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vm: HomeViewModel = viewModel()
    val today = vm.today
    // vẽ lại khi database đổi (học xong, ôn thẻ, admin xuất bản/ẩn bài)
    val ui = vm.state.collectAsState().value ?: return
    val stats = ui.stats
    val due = ui.due
    val topics = ui.topics
    val current = ui.current

    // statusBarsPadding nằm ngoài vùng cuộn để nội dung không trôi dưới giờ/pin.
    Column(modifier.fillMaxSize().statusBarsPadding()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Xin chào", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stats.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                // [Ảnh đại diện] -> onOpenProfile
                AccountAvatar(vm.account, 44.dp, Modifier.clip(CircleShape).clickable(onClickLabel = "Hồ sơ & cài đặt", onClick = onOpenProfile))
            }

            if (stats.isGuest) AppCard {
                Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(R.drawable.sym_person, MaterialTheme.colorScheme.primary, 36.dp)
                    Text("Bạn đang dùng chế độ khách, tiến độ sẽ không được lưu.", Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // [Nút "Đăng nhập"] -> onOpenProfile; chỉ hiện với khách
                    TextButton(onOpenProfile) { Text("Đăng nhập") }
                }
            }

            // "Ôn ngay" trong thẻ này -> onOpenReview
            ProgressHero(stats.streak, XpStreak.atRisk(stats.lastStudy, today), stats.weeklyXp, due, onOpenReview)

            // [Thẻ "Tiếp tục bài đang học"] -> onContinue; chỉ hiện khi có lượt học dở
            if (current != null) AppCard(Modifier.clickable(onClick = onContinue)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(R.drawable.sym_play_arrow, MaterialTheme.colorScheme.primary, 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("Tiếp tục bài đang học", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(current.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Chevron()
                }
            }

            SectionTitle("Luyện tập")
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // [Thẻ "Flash card"] -> onOpenVocab
                QuickAction(R.drawable.sym_style, "Flash card", "Học theo chủ đề", MaterialTheme.colorScheme.primary, onOpenVocab, Modifier.weight(1f).fillMaxHeight())
                // [Thẻ "Ôn tập"] -> onOpenReview
                QuickAction(R.drawable.sym_replay, "Ôn tập", if (due > 0) "$due thẻ đến hạn" else "Đã ôn xong", Teal500, onOpenReview, Modifier.weight(1f).fillMaxHeight())
            }

            // [Thẻ "Xếp hạng tuần"] -> onOpenLeaderboard
            AppCard(Modifier.clickable(onClick = onOpenLeaderboard)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(R.drawable.sym_emoji_events, Amber500, 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("Xếp hạng tuần", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (stats.isGuest) "Đăng nhập để thi đua XP cùng bạn học" else "Bạn có ${stats.weeklyXp} XP tuần này, xem mình đứng thứ mấy",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Chevron()
                }
            }

            SectionTitle("Luyện nói theo chủ đề")
            // [Thẻ chủ đề] -> onOpenTopic(id)
            TopicGrid(topics, ui.questionCount, topicColumns(LocalConfiguration.current.screenWidthDp), onOpenTopic)
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** Thẻ lớn màu chủ đạo: chuỗi ngày học nổi bật, XP tuần và số cụm cần ôn bên dưới. */
@Composable
private fun ProgressHero(streak: Int, atRisk: Boolean, weeklyXp: Int, due: Int, onOpenReview: () -> Unit) {
    val base = Appearance.palette.primary
    val onHero = Color.White
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(heroBrush())
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Chuỗi ngày học", style = MaterialTheme.typography.labelLarge, color = onHero.copy(alpha = 0.85f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppIcon(R.drawable.sym_local_fire_department, size = 32.dp, tint = Color(0xFFFFC24B))
                    Text("$streak ngày", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = onHero)
                }
                Text(
                    when {
                        atRisk -> "Học hôm nay để không mất chuỗi!"
                        streak == 0 -> "Bắt đầu chuỗi mới ngay hôm nay"
                        else -> "Giữ vững phong độ nhé"
                    },
                    style = MaterialTheme.typography.bodySmall, color = onHero.copy(alpha = 0.85f),
                )
            }
            // [Nút "Ôn ngay"] -> onOpenReview; chỉ hiện khi có thẻ đến hạn
            if (due > 0) Button(
                onOpenReview,
                colors = ButtonDefaults.buttonColors(containerColor = onHero, contentColor = base.readableOn(onHero)),
            ) { Text("Ôn ngay", fontWeight = FontWeight.SemiBold) }
        }
        Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(1.dp).background(onHero.copy(alpha = 0.2f)))
        Row(Modifier.height(IntrinsicSize.Min)) {
            HeroStat("$weeklyXp XP", "Tuần này", Modifier.weight(1f))
            Box(Modifier.width(1.dp).fillMaxHeight().background(onHero.copy(alpha = 0.2f)))
            HeroStat("$due thẻ", "Cần ôn hôm nay", Modifier.weight(1f).padding(start = 16.dp))
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
    }
}

@Composable
private fun QuickAction(@DrawableRes icon: Int, title: String, subtitle: String, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            IconBadge(icon, accent, 44.dp)
            Text(title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}

