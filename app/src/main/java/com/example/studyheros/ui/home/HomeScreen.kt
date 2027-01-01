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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.AccountAvatar
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.IconBadge
import com.example.studyheros.ui.components.SectionTitle
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.FunPalette
import com.example.studyheros.ui.theme.Teal500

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
                    Text("Xin chào 👋", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stats.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                // [Ảnh đại diện] -> onOpenProfile
                AccountAvatar(vm.account, 44.dp, Modifier.clip(CircleShape).clickable(onClickLabel = "Hồ sơ & cài đặt", onClick = onOpenProfile))
            }

            if (stats.isGuest) AppCard {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Bạn đang dùng chế độ khách, tiến độ sẽ không được lưu.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // [Nút "Đăng nhập"] -> onOpenProfile; chỉ hiện với khách
                    TextButton(onOpenProfile) { Text("Đăng nhập") }
                }
            }

            // "Ôn ngay" trong thẻ này -> onOpenReview
            ProgressHero(stats.streak, XpStreak.atRisk(stats.lastStudy, today), stats.weeklyXp, due, onOpenReview)

            // [Thẻ "Tiếp tục bài đang học"] -> onContinue; chỉ hiện khi có lượt học dở
            if (current != null) AppCard(Modifier.clickable(onClick = onContinue)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge("▶", MaterialTheme.colorScheme.primary, 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("Tiếp tục bài đang học", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(current.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionTitle("Luyện tập")
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // [Thẻ "Flash card"] -> onOpenVocab
                QuickAction("Aa", "Flash card", "Học theo chủ đề", Blue600, onOpenVocab, Modifier.weight(1f).fillMaxHeight())
                // [Thẻ "Ôn tập"] -> onOpenReview
                QuickAction("🔁", "Ôn tập", if (due > 0) "$due thẻ đến hạn" else "Đã ôn xong", Teal500, onOpenReview, Modifier.weight(1f).fillMaxHeight())
            }

            // [Thẻ "Xếp hạng tuần"] -> onOpenLeaderboard
            AppCard(Modifier.clickable(onClick = onOpenLeaderboard)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge("🏆", Amber500, 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("Xếp hạng tuần", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            if (stats.isGuest) "Đăng nhập để thi đua XP cùng bạn học" else "Bạn có ${stats.weeklyXp} XP tuần này, xem mình đứng thứ mấy",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionTitle("Luyện nói theo chủ đề")
            topics.forEachIndexed { i, t ->
                // [Thẻ chủ đề] -> onOpenTopic(id)
                AppCard(Modifier.clickable { onOpenTopic(t.id) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(t.emoji, FunPalette[i % FunPalette.size], 56.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${ui.questionCount[t.id] ?: 0} bài học · Luyện nói",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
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
            .background(Brush.linearGradient(listOf(lerp(base, Color.White, 0.08f), lerp(base, Color.Black, 0.3f))))
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Chuỗi ngày học", style = MaterialTheme.typography.labelLarge, color = onHero.copy(alpha = 0.85f))
                Text("🔥 $streak ngày", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = onHero)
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
                colors = ButtonDefaults.buttonColors(containerColor = onHero, contentColor = base),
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
private fun QuickAction(icon: String, title: String, subtitle: String, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            IconBadge(icon, accent, 44.dp)
            Text(title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}

