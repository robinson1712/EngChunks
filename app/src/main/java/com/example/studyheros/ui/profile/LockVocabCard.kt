package com.example.studyheros.ui.profile

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.studyheros.work.LockPageService
import com.example.studyheros.work.NotificationPermission
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.studyheros.domain.LockScreenVocab
import com.example.studyheros.domain.ReviewMode

/** Các dòng cài đặt từ vựng trên màn hình khoá: trang toàn màn hình, thông báo, widget, nguồn từ và bao lâu đổi từ một lần. */
@Composable
fun LockVocabRows(enabled: Boolean, pageEnabled: Boolean, lockVocabMinutes: Int, source: ReviewMode, vm: ProfileViewModel) {
    val context = LocalContext.current
    val minutes = LockScreenVocab.normalize(lockVocabMinutes)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.applyLockScreen()
    }

    // quyền này cấp trong Cài đặt của máy: quay lại app thì kiểm tra lại
    var pageAllowed by remember { mutableStateOf(vm.lockPageAllowed()) }
    LifecycleResumeEffect(Unit) {
        val now = vm.lockPageAllowed()
        if (now != pageAllowed) { pageAllowed = now; vm.applyLockScreen() }
        onPauseOrDispose {}
    }
    val pageBlocked by LockPageService.blocked.collectAsState()
    fun openSettings(action: String) {
        runCatching { context.startActivity(Intent(action, "package:${context.packageName}".toUri())) }
    }

    SettingRow("📱", Fun.Purple, "Trang từ vựng khi bật màn hình", "Bấm nút nguồn là thấy từ vựng, vuốt sang phải để về màn hình khoá") {
        Switch(checked = pageEnabled, onCheckedChange = {
            vm.setLockPageEnabled(it)
            if (it && !pageAllowed) openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        })
    }
    if (pageEnabled && !pageAllowed) SettingRow("⚠️", Fun.Orange, "Cần cấp quyền", "Cho phép EngChunks \"Hiển thị trên ứng dụng khác\" thì trang mới hiện được") {
        TextButton({ openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) }) { Text("Cấp quyền") }
    }
    if (pageEnabled && pageAllowed) SettingRow(
        if (pageBlocked) "⚠️" else "🛠", Fun.Orange,
        if (pageBlocked) "Máy đang chặn trang từ vựng" else "Bật màn hình mà không thấy từ?", BlockedHelp,
    ) {
        TextButton({
            if (IsColorOs) runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            else openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }) { Text("Mở") }
    }
    SettingRow("🔒", Fun.Purple, "Từ vựng trên màn hình khoá", "Thông báo hỏi từ, chấm Đã nhớ/Chưa nhớ không cần mở khoá") {
        Switch(checked = enabled, onCheckedChange = {
            vm.setLockVocabEnabled(it)
            if (it && NotificationPermission.shouldRequest(context)) permission.launch(NotificationPermission.NAME)
        })
    }
    if (vm.canPinWidget) SettingRow("🧩", Fun.Purple, "Widget học từ vựng", "Thêm ra màn hình chính; máy hỗ trợ thì thêm được cả ở màn hình khoá") {
        TextButton({ vm.pinWidget() }) { Text("Thêm") }
    }
    ChipRow("Lấy từ ở đâu") {
        FilterChip(source == ReviewMode.SMART, { vm.setLockVocabSource(ReviewMode.SMART) }, { Text("🧠 App gợi ý") })
        FilterChip(source == ReviewMode.PICKED, { vm.setLockVocabSource(ReviewMode.PICKED) }, { Text("✍️ Từ mình chọn") })
    }
    ChipRow("Đổi từ sau mỗi") {
        LockScreenVocab.INTERVALS.forEach { m ->
            FilterChip(
                selected = m == minutes,
                onClick = { vm.setLockVocabMinutes(m) },
                label = { Text(LockScreenVocab.label(m)) },
            )
        }
    }
}

private val IsColorOs = Build.MANUFACTURER.lowercase() in setOf("oppo", "realme", "oneplus")

/**
 * Quyền riêng của hãng máy, không có trong Android gốc: app không tự xin hay mở thẳng trang đó được, chỉ chỉ đường.
 * ColorOS không để quyền này trong Thông tin ứng dụng mà trong Cài đặt chung.
 */
private val BlockedHelp =
    if (IsColorOs) "Bấm Mở → Ứng dụng → Quyền truy cập ứng dụng đặc biệt → Hiển thị ứng dụng bật lên trong khi ở dưới nền → bật EngChunks"
    else "Máy Xiaomi, vivo…: cho phép app hiển thị trên màn hình khoá, mở cửa sổ khi chạy nền và tự khởi chạy"

/** Nhãn nhỏ và một hàng ô chọn, thẳng lề với chữ của [SettingRow]. */
@Composable
private fun ChipRow(label: String, chips: @Composable () -> Unit) {
    Column(Modifier.padding(start = 70.dp, end = 16.dp, bottom = 10.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}
