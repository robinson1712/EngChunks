package com.example.studyheros.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.repository.AuthRepository
import com.example.studyheros.data.repository.PhraseRepository
import com.example.studyheros.data.repository.UserRepository
import com.example.studyheros.data.sync.ContentSync
import com.example.studyheros.data.sync.UserSync
import com.example.studyheros.domain.Account
import com.example.studyheros.domain.Role
import com.example.studyheros.work.LockPageService
import com.example.studyheros.work.LockScreenNotifier
import com.example.studyheros.work.ReminderWorker
import com.example.studyheros.work.VocabWidget
import com.example.studyheros.data.local.Settings
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.data.repository.UserStats
import com.example.studyheros.data.repository.UserStatsRepository
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Hồ sơ: streak, XP và lịch học lấy từ database; cài đặt nhắc ôn đọc/ghi qua DataStore. */
// PHỤC VỤ MÀN: Hồ sơ và các thẻ con của nó
// GỌI: SettingsStore đọc, ghi cài đặt; UserStatsRepository lấy streak, XP, lịch học;
//      ReminderWorker hẹn nhắc; LockScreenNotifier, LockPageService, VocabWidget cho màn hình khoá;
//      AuthRepository đăng xuất; UserRepository lấy vai trò, trạng thái hồ sơ; ContentSync tải bài học; UserSync đồng bộ
// STATE: stats = số liệu học, settings = cài đặt; null = đang tải
class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val settingsStore = SettingsStore(app)
    val today: LocalDate = LocalDate.now(XpStreak.VN)
    /** Không có cấu hình Firebase thì ẩn mục Gợi ý AI. */
    val aiAvailable = PhraseRepository.available(app)

    val stats: StateFlow<UserStats?> = UserStatsRepository.observe(app, today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<Settings?> = settingsStore.data.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Bật/tắt nhắc ôn rồi hẹn lại (hoặc huỷ) lần nhắc kế tiếp. */
    // Gọi khi: công tắc "Nhắc học hằng ngày" | Đọc: không | Ghi: SettingsStore (DataStore)
    fun setReminderEnabled(v: Boolean) = viewModelScope.launch {
        settingsStore.setReminderEnabled(v)
        ReminderWorker.schedule(getApplication())
    }

    /** Bật/tắt việc nhắc thêm khi đến giờ mà hôm nay chưa học. */
    // Gọi khi: công tắc "Nhắc giữ chuỗi" | Đọc: không | Ghi: SettingsStore
    fun setStreakReminderEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setStreakReminderEnabled(v) }

    /** Lưu giờ nhắc mới ([minutes] = phút trong ngày) rồi hẹn lại. */
    // Gọi khi: nút "Lưu" trong ReminderTimeDialog | Đọc: không | Ghi: SettingsStore
    fun setReminderMinutes(minutes: Int): Unit {
        viewModelScope.launch {
            settingsStore.setReminderMinutes(minutes)
            ReminderWorker.schedule(getApplication())
        }
    }

    /** Bật/tắt từ vựng trên thanh thông báo rồi hiện/ẩn thông báo theo cài đặt mới. */
    // Gọi khi: công tắc "Từ vựng trên thanh thông báo" | Đọc: không | Ghi: SettingsStore
    fun setLockVocabEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setLockVocabEnabled(v); syncLockScreen() }
    // Gọi khi: nút "Lưu" trong IntervalDialog | Đọc: không | Ghi: SettingsStore
    fun setLockVocabMinutes(m: Int) = viewModelScope.launch { settingsStore.setLockVocabMinutes(m); LockScreenNotifier.apply(getApplication()) }
    // Gọi khi: chọn nguồn từ | Đọc: không | Ghi: SettingsStore
    fun setLockVocabSource(s: ReviewMode) = viewModelScope.launch { settingsStore.setLockVocabSource(s); LockScreenNotifier.apply(getApplication()) }
    // Gọi khi: công tắc "Từ vựng màn hình khoá" | Đọc: không | Ghi: SettingsStore
    fun setLockPageEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setLockPageEnabled(v); syncLockScreen() }
    /** Đã có quyền hiển thị trên ứng dụng khác chưa (trang từ vựng cần quyền này). */
    // Gọi khi: mở hoặc quay lại màn Hồ sơ | Đọc: quyền của máy | Ghi: không
    fun lockPageAllowed(): Boolean = LockPageService.allowed(getApplication())
    val lockPageBlocked: StateFlow<Boolean> = LockPageService.blocked
    val canPinWidget: Boolean get() = VocabWidget.canPin(getApplication())
    // Gọi khi: nút "Thêm" | Đọc: không | Ghi: không (chỉ mở hộp thoại hệ thống)
    fun pinWidget() = VocabWidget.requestPin(getApplication())
    /** Khớp các chỗ hiện từ với công tắc và quyền hiện tại, không đổi từ của chỗ đang có. */
    // Gọi khi: hai công tắc ở trên, hoặc vừa cấp quyền | Đọc: SettingsStore | Ghi: từ đang hiện (xem LockScreenNotifier.sync)
    fun syncLockScreen() = viewModelScope.launch { LockScreenNotifier.sync(getApplication()) }

    // Tài khoản và vai trò (Firebase Auth, users/{uid})
    val account: Account get() = AuthRepository.account
    val role: Role get() = UserRepository.role
    val isAdmin: Boolean get() = UserRepository.isAdmin
    /** Lỗi máy chủ hoặc trạng thái lưu hồ sơ, để hiện dưới dòng vai trò. */
    val profileStatus: String get() = UserRepository.cloudError ?: if (UserRepository.profileSynced) "Hồ sơ đã lưu trên máy chủ" else "Đang kết nối máy chủ…"
    // Gọi khi: dòng "Đăng xuất" | Đọc: không | Ghi: bỏ phiên đăng nhập, dữ liệu học vẫn giữ
    fun signOut() = AuthRepository.signOut(getApplication())

    // Tải bài học mới từ Firestore
    val contentSyncing: Boolean get() = ContentSync.syncing
    val contentSyncError: String? get() = ContentSync.error
    val contentSyncedAt: Long? get() = ContentSync.lastSyncedAt
    // Gọi khi: nút "Cập nhật" | Đọc: Firestore | Ghi: bài học trên máy
    fun refreshContent() = viewModelScope.launch { ContentSync.pull(getApplication(), force = true) }

    // Đồng bộ dữ liệu học tập của tài khoản
    val userSyncing: Boolean get() = UserSync.syncing
    val userSyncError: String? get() = UserSync.error
    val userSyncedAt: Long? get() = UserSync.lastSyncedAt
    // Gọi khi: nút "Đồng bộ" | Đọc và ghi: Room và Firestore (xem UserSync.sync)
    fun syncNow() = viewModelScope.launch { UserSync.sync(getApplication()) }
}
