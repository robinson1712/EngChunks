package com.example.studyheros.ui.profile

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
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
import com.example.studyheros.data.ReminderWorker
import com.example.studyheros.data.SettingsStore
import com.example.studyheros.data.UserStatsRepository
import com.example.studyheros.domain.ReminderTime
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.data.AuthRepository
import com.example.studyheros.ui.auth.GoogleSignInButton
import androidx.compose.material3.OutlinedButton
import com.example.studyheros.ui.components.AccountAvatar
import com.example.studyheros.ui.components.GradientHeader
import java.time.LocalDate

@Composable
fun ProfileScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val today = remember { LocalDate.now(XpStreak.VN) }
    val stats = remember { UserStatsRepository.stats(context, today) }
    var enabled by remember { mutableStateOf(store.reminderEnabled) }
    var minutes by remember { mutableIntStateOf(store.reminderMinutes) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        GradientHeader("Hồ sơ & cài đặt", "Quản lý tài khoản và nhắc ôn", onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    AccountAvatar(AuthRepository.account, 64.dp)
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(stats.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (stats.isGuest) "Chế độ khách" else "🔥 ${stats.streak} ngày  ·  ⭐ ${stats.totalXp} XP",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        AuthRepository.account.email?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            if (!stats.isGuest) Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                com.example.studyheros.ui.components.StreakChain(stats.streak, stats.bestStreak, Modifier.fillMaxWidth().padding(20.dp))
            }
            Card(shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (stats.isGuest) {
                        Text("Đăng nhập để lưu lịch sử học tập và chuỗi streak", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Ở chế độ khách bạn vẫn học được mọi bài, nhưng lịch sử, XP và streak sẽ không được lưu.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        GoogleSignInButton("Đăng nhập bằng Google")
                    } else {
                        Text("Lịch sử học tập và streak đang được lưu cho tài khoản này.", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton({ AuthRepository.signOut(context) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) { Text("Đăng xuất") }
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
            LockVocabCard()
            AppearanceCard()
        }
    }
}
