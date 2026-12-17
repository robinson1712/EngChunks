package com.example.englishstudyapp.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.englishstudyapp.MainActivity
import com.example.englishstudyapp.R
import com.example.englishstudyapp.domain.Notebook
import com.example.englishstudyapp.domain.ReminderSchedule
import com.example.englishstudyapp.domain.XpStreak
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Nhắc ôn mỗi ngày: chỉ báo khi có thẻ đến hạn, bấm mở thẳng "Ôn hôm nay", rồi tự hẹn lại ngày sau. */
class ReminderWorker(private val context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val settings = SettingsStore(context)
        if (!settings.reminderEnabled) return Result.success()
        val due = Notebook.due(CardStore(context).all(), LocalDate.now(XpStreak.VN)).size
        val granted = context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (due > 0 && granted) notify(due)
        schedule(context)
        return Result.success()
    }

    private fun notify(due: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Nhắc ôn", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java).putExtra(EXTRA_REVIEW, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        nm.notify(1, NotificationCompat.Builder(context, CHANNEL).setSmallIcon(R.mipmap.ic_launcher).setContentTitle("Đến giờ ôn rồi!")
            .setContentText("Bạn có $due thẻ cần ôn hôm nay").setContentIntent(open).setAutoCancel(true).build())
    }

    companion object {
        const val EXTRA_REVIEW = "open_review"
        private const val CHANNEL = "review"
        private const val NAME = "daily_review"

        /** Hẹn (hoặc hủy nếu đã tắt) lần nhắc kế tiếp theo cài đặt hiện tại. */
        fun schedule(context: Context) {
            val wm = WorkManager.getInstance(context)
            val settings = SettingsStore(context)
            if (!settings.reminderEnabled) { wm.cancelUniqueWork(NAME); return }
            val delay = ReminderSchedule.delayUntil(settings.reminderMinutes, LocalDateTime.now(XpStreak.VN))
            wm.enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS).build())
        }
    }
}
