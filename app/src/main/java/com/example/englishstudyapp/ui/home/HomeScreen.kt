package com.example.englishstudyapp.ui.home

import androidx.compose.foundation.background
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
import com.example.englishstudyapp.ui.components.GradientHeader
import com.example.englishstudyapp.ui.theme.Amber500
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
    val stats = remember { UserStatsRepository.stats(today) }
    val due = remember { Notebook.due(CardStore(context).all(), today).size }
    val topics = remember { ContentRepository.topics() }
    val streak = XpStreak.displayStreak(stats.streak, stats.lastStudy, today)
    val current = stats.currentQuestionId?.let(ContentRepository::question)

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Xin chào, ${stats.displayName} 👋", "Mỗi ngày một ít, nói tiếng Anh tự nhiên hơn")
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("🔥", "$streak ngày", if (XpStreak.atRisk(stats.lastStudy, today)) "Sắp mất chuỗi!" else "Chuỗi học", Rose500, Modifier.weight(1f))
                StatCard("⭐", "${stats.weeklyXp} XP", "Tuần này", Amber500, Modifier.weight(1f))
                StatCard("🔁", "$due cụm", "Cần ôn", Teal500, Modifier.weight(1f))
            }
            if (current != null) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Đang học dở", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(current.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 8.dp))
                        Button(onClick = { onContinue(current.id) }, shape = RoundedCornerShape(14.dp)) { Text("Tiếp tục bài") }
                    }
                }
            }
            Text("Chủ đề", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            topics.forEach { t ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(2.dp),
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable { onOpenTopic(t.id) },
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Text(t.emoji, style = MaterialTheme.typography.headlineSmall)
                        }
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("${ContentRepository.questions(t.id).size} câu hỏi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpenVocab),
            ) {
                Text("📚  Từ vựng (flashcard, nối từ, gõ chữ)", Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpenReview),
            ) {
                Text("🔁  Ôn hôm nay ($due thẻ)", Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpenNotebook),
            ) {
                Text("📒  Sổ tay", Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).clickable(onClick = onOpenProfile),
            ) {
                Text("⚙️  Hồ sơ & cài đặt", Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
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
