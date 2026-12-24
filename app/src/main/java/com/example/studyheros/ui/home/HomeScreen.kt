package com.example.studyheros.ui.home

import com.example.studyheros.ui.components.BlockCard
import com.example.studyheros.ui.theme.BlockShape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import com.example.studyheros.ui.components.BlockChip
import com.example.studyheros.ui.components.BlockSection
import com.example.studyheros.ui.components.BlockTag
import com.example.studyheros.ui.components.blockHeaderColor
import com.example.studyheros.ui.theme.BlockOrange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.studyheros.data.ContentRepository
import com.example.studyheros.data.CardStore
import com.example.studyheros.data.UserStatsRepository
import com.example.studyheros.domain.Notebook
import com.example.studyheros.domain.XpStreak
import androidx.compose.material3.TextButton
import com.example.studyheros.ui.theme.Rose500
import java.time.LocalDate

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
    val context = androidx.compose.ui.platform.LocalContext.current
    val stats = remember { UserStatsRepository.stats(context, today) }
    val due = remember { Notebook.due(CardStore(context).all(), today).size }
    val topics = remember { ContentRepository.topics() }
    val streak = stats.streak
    val current = stats.currentQuestionId?.let(ContentRepository::question)

    Column(modifier.fillMaxSize().navigationBarsPadding()) {
        // Thanh trên giống web: nền trắng, tên app xanh đậm in hoa, nhãn vai trò, ảnh đại diện.
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
            Row(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("STUDYHEROS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    Text("Xin chào, ${stats.displayName} 👋", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BlockTag(if (stats.isGuest) "KHÁCH" else "HỌC VIÊN", modifier = Modifier.padding(end = 10.dp))
                com.example.studyheros.ui.components.AccountAvatar(
                    com.example.studyheros.data.AuthRepository.account, 40.dp,
                    Modifier.clickable(onClickLabel = "Hồ sơ & cài đặt", onClick = onOpenProfile),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (stats.isGuest) Row(
                Modifier.fillMaxWidth().border(1.dp, BlockOrange, BlockShape).background(BlockOrange.copy(alpha = 0.1f), BlockShape)
                    .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("⚠ Chế độ khách: lịch sử học tập và streak sẽ không được lưu.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Color(0xFF8A5A00))
                TextButton(onOpenProfile) { Text("ĐĂNG NHẬP") }
            }
            // Dải "Thống kê" như web: ô nhãn + ô số nền xanh.
            BlockCard(Modifier.fillMaxWidth()) {
                Row(Modifier.height(IntrinsicSize.Min).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.fillMaxHeight().clip(BlockShape).background(blockHeaderColor()).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                        Text("Thống\nkê", color = Color.White, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                    }
                    StatCell(if (XpStreak.atRisk(stats.lastStudy, today)) "Sắp mất chuỗi" else "🔥 Chuỗi", "$streak ngày", Rose500, Modifier.weight(1f))
                    StatCell("⭐ XP tuần", "${stats.weeklyXp}", BlockOrange, Modifier.weight(1f))
                    StatCell("🔁 Cần ôn", "$due cụm", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                }
            }
            SectionLabel("Hôm nay bạn muốn học gì?")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeatureTile("Từ vựng", "Aa", onOpenVocab, Modifier.weight(1f))
                FeatureTile("Ôn hôm nay", "🔁", onOpenReview, Modifier.weight(1f))
                FeatureTile("Sổ tay", "📒", onOpenNotebook, Modifier.weight(1f))
            }
            if (current != null) {
                BlockSection("Đang học dở", tag = "Tiếp tục") {
                    Text(current.text, style = MaterialTheme.typography.bodyLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(onClick = { onContinue(current.id) }, shape = BlockShape) { Text("TIẾP TỤC BÀI") }
                    }
                }
            }
            SectionLabel("Luyện nói theo chủ đề")
            topics.forEachIndexed { i, t ->
                BlockSection("Chủ đề ${i + 1}", tag = "Nói", onClick = { onOpenTopic(t.id) }, actions = { BlockChip("Học") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).clip(BlockShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Text(t.emoji, style = MaterialTheme.typography.headlineSmall)
                        }
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "NGUỒN: ${ContentRepository.questions(t.id).size} CÂU HỎI", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 4.dp, height = 18.dp).background(MaterialTheme.colorScheme.primary))
        Text(text.uppercase(), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
    }
}

/** Ô chức năng kiểu nút ở cột trái của web: ô xanh đậm, biểu tượng trên, chữ in hoa dưới. */
@Composable
private fun FeatureTile(title: String, art: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(BlockShape).background(blockHeaderColor()).clickable(onClick = onClick).padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(art, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text(title.uppercase(), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium, color = Color.White, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun StatCell(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label, Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, BlockShape).padding(vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1,
        )
        Text(
            value, Modifier.fillMaxWidth().clip(BlockShape).background(accent).padding(vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge, color = Color.White, textAlign = TextAlign.Center, maxLines = 1,
        )
    }
}
