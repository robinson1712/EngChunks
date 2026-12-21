package com.example.englishstudyapp.ui.profile

import com.example.englishstudyapp.data.AiCoach
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.englishstudyapp.data.CardStore
import com.example.englishstudyapp.data.ContentRepository
import com.example.englishstudyapp.data.LearningData
import com.example.englishstudyapp.data.ReminderWorker
import com.example.englishstudyapp.data.SessionResultStore
import com.example.englishstudyapp.data.SettingsStore
import com.example.englishstudyapp.data.UserStatsRepository
import com.example.englishstudyapp.domain.ReminderTime
import com.example.englishstudyapp.domain.SpeakingLevel
import com.example.englishstudyapp.ui.components.ChoiceCard
import com.example.englishstudyapp.domain.XpStreak
import com.example.englishstudyapp.ui.components.GradientHeader
import java.time.LocalDate

@Composable
fun ProfileScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val today = remember { LocalDate.now(XpStreak.VN) }
    var version by remember { mutableIntStateOf(0) }
    val stats = remember(version) { UserStatsRepository.stats(context, today) }
    val lessons = remember(version) { SessionResultStore(context).all().map { it.questionId }.distinct().size }
    val cards = remember(version) { CardStore(context).all().size }
    var goal by remember { mutableIntStateOf(store.weeklyGoal) }
    var level by remember { mutableStateOf(store.level) }
    var confirmReset by remember { mutableStateOf(false) }
    var ai by remember { mutableStateOf(store.aiConsent) }
    val name = UserStatsRepository.DISPLAY_NAME
    var enabled by remember { mutableStateOf(store.reminderEnabled) }
    var minutes by remember { mutableIntStateOf(store.reminderMinutes) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Hồ sơ", "Tiến độ chỉ lưu trên máy này", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Text(name.first().uppercase(), color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("$cards thẻ ôn trong sổ tay", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    Stat("$lessons/${ContentRepository.allQuestions().size}", "bài đã nói")
                    Stat("${stats.days}", "ngày đã học")
                    Stat("${XpStreak.displayStreak(stats.streak, stats.lastStudy, today)}", "chuỗi ngày")
                    Stat("${stats.totalXp}", "XP")
                }
            }
            Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mục tiêu mỗi tuần", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Tuần này: ${stats.daysThisWeek}/$goal ngày" + if (stats.daysThisWeek >= goal) " 🎉" else "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LinearProgressIndicator({ (stats.daysThisWeek / goal.toFloat()).coerceAtMost(1f) }, Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 7).forEach { n ->
                            FilterChip(selected = goal == n, onClick = { goal = n; store.weeklyGoal = n }, label = { Text("$n ngày") })
                        }
                    }
                }
            }
            Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Nhắc ôn hằng ngày", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Thông báo khi có thẻ đến hạn", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = enabled, onCheckedChange = {
                            enabled = it; store.reminderEnabled = it; ReminderWorker.schedule(context)
                            if (it && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Giờ nhắc", color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FilledTonalIconButton(enabled = enabled, onClick = { minutes = ReminderTime.step(minutes, -1); store.reminderMinutes = minutes; ReminderWorker.schedule(context) }) { Text("−") }
                            Text(ReminderTime.format(minutes), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            FilledTonalIconButton(enabled = enabled, onClick = { minutes = ReminderTime.step(minutes, +1); store.reminderMinutes = minutes; ReminderWorker.schedule(context) }) { Text("+") }
                        }
                    }
                }
            }
            if (AiCoach.available(context)) Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Nhận xét bằng AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Cho phép gửi chữ của câu trả lời tới Google Gemini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = ai, onCheckedChange = { ai = it; store.aiConsent = it })
                }
            }
            Text("Trình độ nói", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            SpeakingLevel.entries.forEach { ChoiceCard(it.label, it.hint, it == level) { level = it; store.level = it } }
            TextButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Xoá dữ liệu, học lại từ đầu", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Xoá dữ liệu?") },
        text = { Text("Xoá toàn bộ tiến độ, sổ tay và thẻ ôn trên máy này. Không khôi phục được.") },
        confirmButton = {
            TextButton(onClick = { LearningData.clear(context); version++; confirmReset = false }) { Text("Xoá hết", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Giữ lại") } },
    )
}

@Composable
private fun RowScope.Stat(value: String, label: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
