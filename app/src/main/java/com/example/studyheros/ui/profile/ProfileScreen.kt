package com.example.studyheros.ui.profile

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.example.studyheros.work.NotificationPermission
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.studyheros.R
import com.example.studyheros.domain.Account
import com.example.studyheros.domain.ReminderTime
import com.example.studyheros.domain.XpStreak
import com.example.studyheros.ui.auth.GoogleSignInButton
import com.example.studyheros.ui.components.AccountAvatar
import com.example.studyheros.ui.components.AppCard
import com.example.studyheros.ui.components.StudyCalendarView
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.skyColors
import androidx.compose.material3.TextButton
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.YearMonth

@Composable
fun ProfileScreen(onBack: () -> Unit, modifier: Modifier = Modifier, onOpenAdmin: () -> Unit = {}) {
    val context = LocalContext.current

    val vm: ProfileViewModel = viewModel()
    val today = vm.today
    val stats = vm.stats.collectAsState().value ?: return
    val settings = vm.settings.collectAsState().value ?: return
    val enabled = settings.reminderEnabled
    val minutes = settings.reminderMinutes
    var calendarMonth by rememberSaveable { mutableStateOf(YearMonth.from(today)) }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    val dark = Appearance.isDark()
    val scroll = rememberScrollState()
    Box(modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
        ProfileHero(vm.account, stats.displayName, stats.isGuest, onBack)
        // 3 ô số liệu nằm đè lên mép dưới phần đầu màu
        Row(
            Modifier.fillMaxWidth().offset(y = (-36).dp).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatTile("🔥", "${stats.streak}", "Ngày liên tiếp", Fun.Orange, Modifier.weight(1f))
            StatTile("⭐", "${stats.totalXp}", "Tổng XP", Fun.Yellow, Modifier.weight(1f))
            StatTile("🏆", "${stats.bestStreak}", "Kỷ lục ngày", Fun.Purple, Modifier.weight(1f))
        }
        Column(
            Modifier.offset(y = (-16).dp).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (!stats.isGuest) AppCard {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconTile("🗓", Fun.Green)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text("Lịch học", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Mỗi ô là một ngày, càng xanh càng học nhiều", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    StudyCalendarView(calendarMonth, stats.studyDays, today, { calendarMonth = it }, Modifier.padding(top = 16.dp))
                }
            }

            SettingsGroup("Học tập") {
                SettingRow("🔔", Fun.Orange, "Nhắc học hằng ngày", "Thông báo khi có thẻ đến hạn ôn") {
                    Switch(checked = enabled, onCheckedChange = {
                        vm.setReminderEnabled(it)
                        if (it && NotificationPermission.shouldRequest(context)) notifPermission.launch(NotificationPermission.NAME)
                    })
                }
                RowDivider()
                SettingRow("⏰", Fun.Blue, "Giờ nhắc", if (enabled) "Mỗi ngày lúc ${ReminderTime.format(minutes)}" else "Đang tắt") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalIconButton(enabled = enabled, onClick = { vm.stepReminder(-1) }, modifier = Modifier.size(36.dp)) { Text("−") }
                        Text(ReminderTime.format(minutes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FilledTonalIconButton(enabled = enabled, onClick = { vm.stepReminder(+1) }, modifier = Modifier.size(36.dp)) { Text("+") }
                    }
                }
                RowDivider()
                SettingRow("🔥", Fun.Red, "Nhắc giữ chuỗi", if (enabled) "Cũng nhắc nếu đến giờ mà hôm nay chưa học" else "Cần bật nhắc học hằng ngày") {
                    Switch(checked = settings.streakReminderEnabled, enabled = enabled, onCheckedChange = vm::setStreakReminderEnabled)
                }
                RowDivider()
                LockVocabRows(settings.lockVocabEnabled, settings.lockPageEnabled, settings.lockVocabMinutes, settings.lockVocabSource, vm)
                if (vm.aiAvailable) {
                    RowDivider()
                    SettingRow(
                        "✨", Fun.Purple, "Nhận xét bằng AI",
                        if (settings.aiConsent) "Gửi chữ câu trả lời tới Google Gemini để nhận xét (không gửi âm thanh)"
                        else "Đang tắt: chỉ chấm cụm trên máy",
                    ) {
                        Switch(checked = settings.aiConsent, onCheckedChange = vm::setAiConsent)
                    }
                }
            }

            SettingsGroup("Giao diện") { AppearanceRows() }

            SettingsGroup("Bài học") {
                val synced = vm.contentSyncedAt
                SettingRow(
                    "☁️", Fun.Blue, "Cập nhật bài học",
                    when {
                        vm.contentSyncing -> "Đang tải bài học mới…"
                        vm.contentSyncError != null -> vm.contentSyncError!!
                        synced != null -> "Đã cập nhật lúc " + SyncTimeFormat.format(Instant.ofEpochMilli(synced).atZone(XpStreak.VN))
                        else -> "Chưa tải từ máy chủ, đang dùng bài có sẵn trong app"
                    },
                ) {
                    TextButton(enabled = !vm.contentSyncing, onClick = { vm.refreshContent() }) { Text("Cập nhật") }
                }
            }

            SettingsGroup("Tài khoản") {
                if (stats.isGuest) {
                    SettingRow("👤", Fun.Blue, "Bạn đang dùng chế độ khách", "Đăng nhập để lưu lịch sử học tập, XP và chuỗi streak")
                    GoogleSignInButton("Đăng nhập bằng Google", Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
                } else {
                    val syncedAt = vm.userSyncedAt
                    SettingRow(
                        "🔄", Fun.Green, "Đồng bộ dữ liệu",
                        when {
                            vm.userSyncing -> "Đang đồng bộ sổ tay, lịch sử, XP…"
                            vm.userSyncError != null -> vm.userSyncError!!
                            syncedAt != null -> "Đã đồng bộ lúc " + SyncTimeFormat.format(Instant.ofEpochMilli(syncedAt).atZone(XpStreak.VN))
                            else -> "Lưu trên máy này, sẽ đồng bộ khi kết nối được máy chủ"
                        },
                    ) {
                        TextButton(enabled = !vm.userSyncing, onClick = { vm.syncNow() }) { Text("Đồng bộ") }
                    }
                    RowDivider()
                    SettingRow(
                        if (vm.isAdmin) "🛡" else "🎓", if (vm.isAdmin) Fun.Purple else Fun.Blue,
                        "Vai trò: ${vm.role.label}",
                        vm.profileStatus,
                    )
                    RowDivider()
                    if (vm.isAdmin) {
                        SettingRow(
                            "🛠", Fun.Purple, "Quản lý bài học", "Thêm, sửa, xuất bản hoặc ẩn câu hỏi và cụm từ",
                            modifier = Modifier.clickable(onClick = onOpenAdmin),
                        ) { Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        RowDivider()
                    }
                    SettingRow(
                        "🚪", Fun.Red, "Đăng xuất", modifier = Modifier.clickable(onClick = vm::signOut),
                        titleColor = Fun.Red,
                    ) { Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
    // dải che thanh trạng thái khi đã cuộn, để nội dung không chạy dưới giờ/pin
    if (scroll.value > 0) Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(skyColors(Appearance.palette, dark).first()))
    }
}

/** Phần đầu màu đậm: nút quay lại, ảnh đại diện có viền trắng, tên và email. */
@Composable
private fun ProfileHero(account: Account, name: String, guest: Boolean, onBack: () -> Unit) {
    val base = Appearance.palette.primary
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(Brush.linearGradient(listOf(lerp(base, Fun.Purple, 0.15f), lerp(base, Color.Black, 0.25f))))
    ) {
        // vòng tròn trang trí mờ ở góc
        Box(Modifier.offset(x = 250.dp, y = (-40).dp).size(200.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)))
        Box(Modifier.offset(x = (-60).dp, y = 120.dp).size(140.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.06f)))
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FilledIconButton(
                    onBack, Modifier.size(44.dp).semantics { contentDescription = "Quay lại" },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                ) { Image(painterResource(R.drawable.ic_back_arrow), null, Modifier.size(26.dp).rotate(-90f)) }
                Text(
                    "Hồ sơ của tôi", Modifier.weight(1f).padding(end = 44.dp),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            Box(Modifier.padding(top = 12.dp).border(4.dp, Color.White, CircleShape).padding(4.dp)) {
                AccountAvatar(account, 92.dp)
            }
            Text(
                name, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (guest) "Chế độ khách" else account.email.orEmpty(),
                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

/** Ô số liệu trắng nổi, biểu tượng trong vòng màu, số lớn. */
@Composable
private fun StatTile(icon: String, value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    AppCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Text(icon, style = MaterialTheme.typography.titleMedium)
            }
            Text(value, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = lerp(color, Color.Black, 0.15f))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
private val SyncTimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm dd/MM")
