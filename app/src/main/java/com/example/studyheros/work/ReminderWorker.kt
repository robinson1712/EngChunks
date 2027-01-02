package com.example.studyheros.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.studyheros.R
import com.example.studyheros.domain.DailyReminder
import com.example.studyheros.domain.ReminderNote
import com.example.studyheros.domain.ReminderSchedule
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.ProgressStore
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.data.repository.ReviewRepository

/**
 * Nhắc học mỗi ngày vào giờ đã chọn: có thẻ đến hạn thì nhắc ôn (bấm mở trang Ôn tập); hôm nay chưa học thì nhắc
 * giữ chuỗi ngày học (bấm chỉ mở app). Nội dung chọn bởi [DailyReminder]; xong thì tự hẹn lại ngày sau.
 */
// AI GỌI: WorkManager, đến giờ nhắc. Lịch do schedule hẹn, gọi từ AppStartup (mở app),
//         ProfileViewModel (bật tắt nhắc, đổi giờ) và chính worker này (hẹn ngày sau)
// ĐỌC/GHI: đọc SettingsStore, ReviewRepository (số thẻ đến hạn), ProgressStore (đã học chưa); không ghi dữ liệu học
// LUẬT DÙNG (domain): DailyReminder (nội dung), ReminderSchedule (còn bao lâu tới giờ nhắc)
// NÚT TRONG THÔNG BÁO: chạm thông báo -> OpenApp.review (có thẻ đến hạn) hoặc OpenApp.home
class ReminderWorker(private val context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = SettingsStore(context).current()
        if (!settings.reminderEnabled) return Result.success()
        val today = LocalDate.now(XpStreak.VN)
        val note = DailyReminder.note(
            due = ReviewRepository(context).dueCount(today), progress = ProgressStore(context).progress(), today = today,
            remindNotStudied = settings.streakReminderEnabled, canTrack = AccountStorage.canSaveHistory(context),
        )
        if (note != null && NotificationPermission.granted(context)) notify(context, note)
        schedule(context, fromWorker = true)
        return Result.success()
    }

    companion object {
        private const val CHANNEL = "review"
        private const val NAME = "daily_review"

        fun notify(context: Context, note: ReminderNote) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Nhắc học", NotificationManager.IMPORTANCE_DEFAULT))
            // [Chạm thông báo nhắc học] -> mở MainActivity; openReview = true thì vào trang Ôn tập
            val open = if (note.openReview) OpenApp.review(context) else OpenApp.home(context)
            val notice = NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.mipmap.ic_launcher).setContentTitle(note.title)
                .setContentText(note.text).setStyle(NotificationCompat.BigTextStyle().bigText(note.text)).setAutoCancel(true)
            SoloNotification.show(context, 1, CHANNEL, notice, open)
        }

        /**
         * Hẹn (hoặc hủy nếu đã tắt) lần nhắc kế tiếp theo cài đặt hiện tại.
         * Gọi từ trong worker ([fromWorker]) thì nối lần sau vào sau lần đang chạy, vì REPLACE sẽ huỷ luôn lần đang chạy.
         */
        suspend fun schedule(context: Context, fromWorker: Boolean = false) {
            val wm = WorkManager.getInstance(context)
            val settings = SettingsStore(context).current()
            if (!settings.reminderEnabled) { wm.cancelUniqueWork(NAME); return }
            val delay = ReminderSchedule.delayUntil(settings.reminderMinutes, LocalDateTime.now(XpStreak.VN))
            val policy = if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE
            wm.enqueueUniqueWork(NAME, policy, OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS).build())
        }
    }
}
