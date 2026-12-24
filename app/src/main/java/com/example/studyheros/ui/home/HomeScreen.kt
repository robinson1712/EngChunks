package com.example.studyheros.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.AuthRepository
import com.example.studyheros.data.CardStore
import com.example.studyheros.data.ContentRepository
import com.example.studyheros.data.UserStatsRepository
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.components.AccountAvatar
import com.example.studyheros.ui.theme.Amber500
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.Teal500
import java.time.LocalDate

private val CardShape = RoundedCornerShape(20.dp)

@Composable
fun HomeScreen(
    onOpenTopic: (topicId: String) -> Unit,
    onContinue: (questionId: String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenReview: () -> Unit,
    onOpenVocab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now(XpStreak.VN) }
    val context = LocalContext.current
    val stats = remember { UserStatsRepository.stats(context, today) }
    val due = remember { Notebook.due(CardStore(context).all(), today).size }
    val topics = remember { ContentRepository.topics() }
    val current = stats.currentQuestionId?.let(ContentRepository::question)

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
                AccountAvatar(AuthRepository.account, 44.dp, Modifier.clip(CircleShape).clickable(onClickLabel = "Hồ sơ & cài đặt", onClick = onOpenProfile))
            }

            if (stats.isGuest) SurfaceCard {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Bạn đang dùng chế độ khách, tiến độ sẽ không được lưu.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onOpenProfile) { Text("Đăng nhập") }
                }
            }

            ProgressHero(stats.streak, XpStreak.atRisk(stats.lastStudy, today), stats.weeklyXp, due, onOpenReview)

            if (current != null) SurfaceCard(Modifier.clickable { onContinue(current.id) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBox("▶", MaterialTheme.colorScheme.primary, 44.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("Tiếp tục bài đang học", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(current.text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionTitle("Luyện tập")
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickAction("Aa", "Từ vựng", "Học & chơi từ", Blue600, onOpenVocab, Modifier.weight(1f).fillMaxHeight())
                QuickAction("🔁", "Ôn tập", if (due > 0) "$due thẻ đến hạn" else "Đã ôn xong", Teal500, onOpenReview, Modifier.weight(1f).fillMaxHeight())
                QuickAction("📒", "Sổ tay", "Cụm đã lưu", Amber500, onOpenNotebook, Modifier.weight(1f).fillMaxHeight())
            }

            SectionTitle("Luyện nói theo chủ đề")
            topics.forEach { t ->
                SurfaceCard(Modifier.clickable { onOpenTopic(t.id) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBox(t.emoji, MaterialTheme.colorScheme.primary, 56.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${ContentRepository.questions(t.id).size} câu hỏi · Luyện nói",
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
            if (due > 0) Button(
                onOpenReview,
                colors = ButtonDefaults.buttonColors(containerColor = onHero, contentColor = base),
            ) { Text("Ôn ngay", fontWeight = FontWeight.SemiBold) }
        }
        Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(1.dp).background(onHero.copy(alpha = 0.2f)))
        Row(Modifier.height(IntrinsicSize.Min)) {
            HeroStat("$weeklyXp XP", "Tuần này", Modifier.weight(1f))
            Box(Modifier.width(1.dp).fillMaxHeight().background(onHero.copy(alpha = 0.2f)))
            HeroStat("$due cụm", "Cần ôn hôm nay", Modifier.weight(1f).padding(start = 16.dp))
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
    SurfaceCard(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            IconBox(icon, accent, 44.dp)
            Text(title, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
        }
    }
}

/** Ô vuông bo góc nền nhạt theo [tint], chứa biểu tượng (emoji hoặc chữ). */
@Composable
private fun IconBox(icon: String, tint: Color, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 3.5f)).background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(icon, style = if (size > 48.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = tint)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
}

/** Thẻ trắng phẳng, viền mảnh, bo 20dp: nền chung cho mọi khối trên Trang chủ. */
@Composable
private fun SurfaceCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth().clip(CardShape).then(modifier),
        shape = CardShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        elevation = CardDefaults.cardElevation(0.dp),
        content = content,
    )
}
