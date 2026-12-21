package com.example.englishstudyapp.ui.questions

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import java.time.LocalDate
import com.example.englishstudyapp.R
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.UserStatsRepository
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.XpStreak
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.Question
import com.example.englishstudyapp.ui.components.GradientHeader
import com.example.englishstudyapp.ui.theme.EnglishStudyAppTheme

@Composable
fun QuestionPickerScreen(
    onContinue: (questionId: String) -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now(XpStreak.VN) }
    val context = LocalContext.current
    val stats = remember { UserStatsRepository.stats(today) }
    val due = remember { Notebook.due(CardStore(context).all(), today).size }
    val streak = XpStreak.displayStreak(stats.streak, stats.lastStudy, today)
    val atRisk = if (XpStreak.atRisk(stats.lastStudy, today)) " (sắp mất!)" else ""
    val current = stats.currentQuestionId?.let(ContentRepository::question)
    val topics = remember { ContentRepository.topics() }
    var topicId by rememberSaveable { mutableStateOf(topics.first().id) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val questions = remember(topicId) { ContentRepository.questions(topicId) }
    val selected = questions.find { it.id == selectedId }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box {
            GradientHeader("IELTS Speaking", "Chuỗi $streak ngày$atRisk · ${stats.weeklyXp} XP tuần này · $due cụm cần ôn", Modifier.padding(end = 56.dp))
            FilledIconButton(onOpenProfile, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)) {
                Icon(painterResource(R.drawable.ic_person), contentDescription = "Hồ sơ & cài đặt")
            }
        }
        if (current != null) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Đang học dở", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(current.text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { onContinue(current.id) }) { Text("Tiếp tục") }
                }
            }
        }
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(topics, key = { it.id }) { t ->
                FilterChip(
                    selected = t.id == topicId,
                    onClick = { topicId = t.id; selectedId = null },
                    label = { Text("${t.emoji} ${t.name}") },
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
                QuestionCard(i + 1, q, q.id == selectedId) { selectedId = q.id }
            }
        }
        Button(
            onClick = { selected?.let { onContinue(it.id) } },
            enabled = selected != null,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
        ) { Text("Tiếp tục chọn cụm", Modifier.padding(vertical = 6.dp), fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
private fun QuestionCard(number: Int, q: Question, selected: Boolean, onClick: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(if (selected) 4.dp else 1.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).selectable(selected, onClick = onClick),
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
private fun QuestionPickerPreview() = EnglishStudyAppTheme { QuestionPickerScreen(onContinue = {}, onOpenProfile = {}) }
