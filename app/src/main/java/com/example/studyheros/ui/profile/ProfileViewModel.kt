package com.example.studyheros.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyheros.data.remote.AiCoach
import com.example.studyheros.data.repository.AuthRepository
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
import com.example.studyheros.domain.ReminderTime
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.XpStreak
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Hồ sơ: streak, XP và lịch học lấy từ database; cài đặt nhắc ôn đọc/ghi qua DataStore. */
class ProfileViewModel(app: Application) : AndroidViewModel(app) {
    private val settingsStore = SettingsStore(app)
    val today: LocalDate = LocalDate.now(XpStreak.VN)

    val stats: StateFlow<UserStats?> = UserStatsRepository.observe(app, today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<Settings?> = settingsStore.data.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Bật/tắt nhắc ôn rồi hẹn lại (hoặc huỷ) lần nhắc kế tiếp. */
    fun setReminderEnabled(v: Boolean) = viewModelScope.launch {
        settingsStore.setReminderEnabled(v)
        ReminderWorker.schedule(getApplication())
    }

    /** Lùi/tiến giờ nhắc một nấc rồi hẹn lại. */
    fun setStreakReminderEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setStreakReminderEnabled(v) }
    fun setAiConsent(v: Boolean) = viewModelScope.launch { settingsStore.setAiConsent(v) }

    fun stepReminder(delta: Int) = viewModelScope.launch {
        settingsStore.setReminderMinutes(ReminderTime.step(settingsStore.current().reminderMinutes, delta))
        ReminderWorker.schedule(getApplication())
    }

    /** Bật/tắt từ vựng trên màn hình khoá rồi hiện/ẩn thông báo theo cài đặt mới. */
    fun setLockVocabEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setLockVocabEnabled(v); applyLockScreen() }
    fun setLockVocabMinutes(m: Int) = viewModelScope.launch { settingsStore.setLockVocabMinutes(m); applyLockScreen() }
    fun setLockVocabSource(s: ReviewMode) = viewModelScope.launch { settingsStore.setLockVocabSource(s); applyLockScreen() }
    fun setLockPageEnabled(v: Boolean) = viewModelScope.launch { settingsStore.setLockPageEnabled(v); applyLockScreen() }
    /** Đã có quyền hiển thị trên ứng dụng khác chưa (trang từ vựng cần quyền này). */
    fun lockPageAllowed(): Boolean = LockPageService.allowed(getApplication())
    val lockPageBlocked: StateFlow<Boolean> = LockPageService.blocked
    val canPinWidget: Boolean get() = VocabWidget.canPin(getApplication())
    fun pinWidget() = VocabWidget.requestPin(getApplication())
    /** Vừa được cấp quyền thông báo: hiện từ ngay. */
    fun applyLockScreen() = viewModelScope.launch { LockScreenNotifier.apply(getApplication()) }

    // Tài khoản và vai trò (Firebase Auth, users/{uid})
    val account: Account get() = AuthRepository.account
    val role: Role get() = UserRepository.role
    val isAdmin: Boolean get() = UserRepository.isAdmin
    /** Lỗi máy chủ hoặc trạng thái lưu hồ sơ, để hiện dưới dòng vai trò. */
    val profileStatus: String get() = UserRepository.cloudError ?: if (UserRepository.profileSynced) "Hồ sơ đã lưu trên máy chủ" else "Đang kết nối máy chủ…"
    fun signOut() = AuthRepository.signOut(getApplication())

    val aiAvailable: Boolean get() = AiCoach.available(getApplication())

    // Tải bài học mới từ Firestore
    val contentSyncing: Boolean get() = ContentSync.syncing
    val contentSyncError: String? get() = ContentSync.error
    val contentSyncedAt: Long? get() = ContentSync.lastSyncedAt
    fun refreshContent() = viewModelScope.launch { ContentSync.pull(getApplication(), force = true) }

    // Đồng bộ dữ liệu học tập của tài khoản
    val userSyncing: Boolean get() = UserSync.syncing
    val userSyncError: String? get() = UserSync.error
    val userSyncedAt: Long? get() = UserSync.lastSyncedAt
    fun syncNow() = viewModelScope.launch { UserSync.sync(getApplication()) }
}
