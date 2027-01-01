package com.example.studyheros.ui.profile

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.studyheros.work.NotificationPermission
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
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

/** Máy của OPPO: công tắc cho app nền mở màn hình không nằm trong trang thông tin ứng dụng, và app khác không mở thẳng tới được. */
private val COLOR_OS = Build.MANUFACTURER.lowercase() in setOf("oppo", "realme", "oneplus")

/*
 * THẺ CON CỦA HỒ SƠ: cài đặt từ vựng trên màn hình khoá (ProfileScreen gọi, trong nhóm "Học tập")
 *
 * THAO TÁC                                   | CHẠY GÌ                  | KẾT QUẢ
 * Công tắc "Trang từ vựng khi bật màn hình"  | vm.setLockPageEnabled    | Lưu, bật hoặc tắt LockPageService; thiếu quyền thì mở Cài đặt
 * "Cấp quyền"                                | openSettings             | Mở trang "Hiển thị trên ứng dụng khác" của máy
 * "Mở"                                       | startActivity            | Mở Cài đặt máy để gỡ chặn
 * Công tắc "Từ vựng trên màn hình khoá"      | vm.setLockVocabEnabled   | Lưu, hiện hoặc ẩn thông báo; thiếu quyền thì xin quyền
 * "Thêm" (widget)                            | vm.pinWidget             | Hộp thoại hệ thống thêm widget
 * "🧠 App gợi ý" / "✍️ Từ mình chọn"         | vm.setLockVocabSource    | Đổi nguồn từ
 * "15 phút" / "30 phút" / "1 giờ" / "3 giờ"  | vm.setLockVocabMinutes   | Đổi chu kỳ đổi từ
 * "✏️ Tự nhập" (hoặc "✏️ <số đang dùng>")    | IntervalDialog           | Mở hộp thoại nhập số phút
 * "Lưu" trong hộp thoại số phút              | vm.setLockVocabMinutes   | Đổi chu kỳ đổi từ
 */
/** Các dòng cài đặt từ vựng trên màn hình khoá: trang toàn màn hình, thông báo, widget, nguồn từ và bao lâu đổi từ một lần. */
@Composable
fun LockVocabRows(enabled: Boolean, pageEnabled: Boolean, lockVocabMinutes: Int, source: ReviewMode, vm: ProfileViewModel) {
    val context = LocalContext.current
    val minutes = LockScreenVocab.normalize(lockVocabMinutes)
    var typingInterval by rememberSaveable { mutableStateOf(false) }
    // kết quả hộp thoại xin quyền thông báo: được cấp thì hiện từ ngay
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
    fun openSettings(action: String) {
        runCatching { context.startActivity(Intent(action, "package:${context.packageName}".toUri())) }
    }

    SettingRow("📱", Fun.Purple, "Trang từ vựng khi bật màn hình", "Bấm nút nguồn là thấy từ vựng, vuốt ngang để đổi từ, vuốt lên để mở khoá") {
        // [Công tắc "Trang từ vựng khi bật màn hình"] -> vm.setLockPageEnabled
        Switch(checked = pageEnabled, onCheckedChange = {
            vm.setLockPageEnabled(it)
            if (it && !pageAllowed) openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
        })
    }
    if (pageEnabled && !pageAllowed) SettingRow("⚠️", Fun.Orange, "Cần cấp quyền", "Cho phép EngChunks \"Hiển thị trên ứng dụng khác\" thì trang mới hiện được") {
        // [Nút "Cấp quyền"] -> openSettings; hiện khi đã bật trang mà chưa có quyền
        TextButton({ openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION) }) { Text("Cấp quyền") }
    }
    val blocked by vm.lockPageBlocked.collectAsState()
    if (pageEnabled && pageAllowed) SettingRow(
        if (blocked) "⚠️" else "🛠", Fun.Orange, if (blocked) "Điện thoại đang chặn trang từ vựng" else "Bật màn hình mà không thấy từ?",
        if (COLOR_OS) "Vào Cài đặt → Ứng dụng → Quyền truy cập ứng dụng đặc biệt → Hiển thị ứng dụng bật lên trong khi ở dưới nền → bật EngChunks"
        else "Máy Xiaomi, vivo…: cho phép app hiển thị trên màn hình khoá, mở cửa sổ khi chạy nền và tự khởi chạy",
    ) {
        // [Nút "Mở"] -> Cài đặt máy (OPPO) hoặc trang thông tin app (máy khác); hiện khi đã bật trang và có quyền
        TextButton({
            if (COLOR_OS) runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) } else openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }) { Text("Mở") }
    }
    SettingRow("🔒", Fun.Purple, "Từ vựng trên màn hình khoá", "Thông báo hỏi từ, chấm Đã nhớ/Chưa nhớ không cần mở khoá") {
        // [Công tắc "Từ vựng trên màn hình khoá"] -> vm.setLockVocabEnabled
        Switch(checked = enabled, onCheckedChange = {
            vm.setLockVocabEnabled(it)
            if (it && NotificationPermission.shouldRequest(context)) permission.launch(NotificationPermission.NAME)
        })
    }
    if (vm.canPinWidget) SettingRow("🧩", Fun.Purple, "Widget học từ vựng", "Thêm ra màn hình chính; máy hỗ trợ thì thêm được cả ở màn hình khoá") {
        // [Nút "Thêm"] -> vm.pinWidget; chỉ hiện khi máy cho thêm widget từ trong app
        TextButton({ vm.pinWidget() }) { Text("Thêm") }
    }
    ChipRow("Lấy từ ở đâu") {
        // [Ô "App gợi ý" / "Từ mình chọn"] -> vm.setLockVocabSource
        FilterChip(source == ReviewMode.SMART, { vm.setLockVocabSource(ReviewMode.SMART) }, { Text("🧠 App gợi ý") })
        FilterChip(source == ReviewMode.PICKED, { vm.setLockVocabSource(ReviewMode.PICKED) }, { Text("✍️ Từ mình chọn") })
    }
    ChipRow("Đổi từ sau mỗi") {
        // [Các ô chu kỳ "15 phút" đến "3 giờ"] -> vm.setLockVocabMinutes
        LockScreenVocab.INTERVALS.forEach { m ->
            FilterChip(
                selected = m == minutes,
                onClick = { vm.setLockVocabMinutes(m) },
                label = { Text(LockScreenVocab.label(m)) },
            )
        }
        // [Ô "✏️ Tự nhập"] -> mở IntervalDialog; số đang dùng không trùng ô nào thì ô này được chọn và ghi số đó
        val custom = minutes !in LockScreenVocab.INTERVALS
        FilterChip(
            selected = custom,
            onClick = { typingInterval = true },
            label = { Text(if (custom) "✏️ ${LockScreenVocab.label(minutes)}" else "✏️ Tự nhập") },
        )
    }
    // ["Lưu" trong hộp thoại số phút] -> vm.setLockVocabMinutes; "Huỷ", Back, chạm ra ngoài chỉ đóng
    if (typingInterval) IntervalDialog(
        minutes,
        onSave = { vm.setLockVocabMinutes(it); typingInterval = false },
        onDismiss = { typingInterval = false },
    )
}

/** Nhãn nhỏ và các ô chọn (thiếu chỗ thì xuống dòng), thẳng lề với chữ của [SettingRow]. */
@Composable
private fun ChipRow(label: String, chips: @Composable () -> Unit) {
    Column(Modifier.padding(start = 70.dp, end = 16.dp, bottom = 10.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { chips() }
    }
}
