package com.example.englishstudyapp.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.UserStatsRepository
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.theme.Amber500
import androidx.compose.material3.TextButton
import com.example.englishstudyapp.ui.theme.Rose500
import com.example.englishstudyapp.ui.theme.Teal500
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

    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("EngChunks", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                Text("Xin chào, ${stats.displayName} 👋", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary)
                    .clickable(onClickLabel = "Hồ sơ & cài đặt", onClick = onOpenProfile),
                contentAlignment = Alignment.Center,
            ) { Text(stats.displayName.take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
        }
        if (stats.isGuest) Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Chế độ khách: lịch sử học tập và streak sẽ không được lưu.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                TextButton(onOpenProfile) { Text("Đăng nhập") }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("🔥", "$streak ngày", if (XpStreak.atRisk(stats.lastStudy, today)) "Sắp mất chuỗi!" else "Chuỗi học", Rose500, Modifier.weight(1f))
            StatCard("⭐", "${stats.weeklyXp} XP", "Tuần này", Amber500, Modifier.weight(1f))
            StatCard("🔁", "$due cụm", "Cần ôn", Teal500, Modifier.weight(1f))
        }
        Text("Hôm nay bạn muốn học gì?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            FeatureTile("Học từ vựng", "Aa", listOf(Color(0xFF2B7BF5), Color(0xFF1F5FD6)), onOpenVocab, Modifier.weight(1f).fillMaxHeight().heightIn(min = 230.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FeatureTile("Ôn hôm nay", "🔁", listOf(Color(0xFF3DBE7A), Color(0xFF219A5C)), onOpenReview, Modifier.fillMaxWidth().heightIn(min = 108.dp))
                FeatureTile("Sổ tay", "📒", listOf(Color(0xFFF7A81B), Color(0xFFE08600)), onOpenNotebook, Modifier.fillMaxWidth().heightIn(min = 108.dp))
            }
        }
        if (current != null) {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Badge("Đang học dở")
                    Text(current.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
                    Button(onClick = { onContinue(current.id) }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Text("Tiếp tục bài", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Text("Luyện nói theo chủ đề", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
        topics.forEach { t ->
            Card(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable { onOpenTopic(t.id) },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(80.dp).clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Text(t.emoji, style = MaterialTheme.typography.headlineLarge)
                    }
                    Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Badge("Nói")
                        Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${ContentRepository.questions(t.id).size} câu hỏi", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureTile(title: String, art: String, colors: List<Color>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(Brush.verticalGradient(colors)).clickable(onClick = onClick).padding(18.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text(art, style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.ExtraBold, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.align(Alignment.BottomEnd).padding(top = 32.dp))
    }
}

@Composable
private fun Badge(text: String) {
    val c = MaterialTheme.colorScheme.primary
    Text(
        text, Modifier.border(1.dp, c, RoundedCornerShape(8.dp)).background(c.copy(alpha = 0.08f), RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 3.dp),
        color = c, style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun StatCard(emoji: String, value: String, label: String, accent: Color, modifier: Modifier = Modifier) {
    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = modifier) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, style = MaterialTheme.typography.headlineSmall)
            Text(value, fontWeight = FontWeight.Bold, color = accent, textAlign = TextAlign.Center)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
