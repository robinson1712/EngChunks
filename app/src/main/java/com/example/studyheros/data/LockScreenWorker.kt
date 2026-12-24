package com.example.studyheros.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.studyheros.MainActivity
import com.example.studyheros.R
import com.example.studyheros.domain.LockScreenVocab
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Đổi từ trên màn hình khoá theo chu kỳ người dùng chọn. */
class LockScreenWorker(private val context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        LockScreenNotifier.showNext(context)
        return Result.success()
    }
}

/** Nút "Từ khác" trên thông báo: hiện ngay từ tiếp theo. */
class LockScreenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync() // đọc bộ từ trong assets ở luồng nền
        Thread {
            try { LockScreenNotifier.showNext(context.applicationContext) } finally { pending.finish() }
        }.start()
    }
}

/**
 * Thông báo hiện một từ vựng (từ, phiên âm, nghĩa) và để công khai trên màn hình khoá.
 * Không kêu/rung, không tự mất khi bấm; người dùng tắt trong Hồ sơ.
 */
object LockScreenNotifier {
    private const val CHANNEL = "lock_vocab"
    private const val ID = 2
    private const val WORK = "lock_vocab"
    private const val ACTION_NEXT = "com.example.studyheros.LOCK_VOCAB_NEXT"

    /** Bật/tắt theo cài đặt: bật thì hiện từ ngay và hẹn đổi từ định kỳ, tắt thì gỡ thông báo. */
    fun apply(context: Context) {
        val settings = SettingsStore(context)
        val wm = WorkManager.getInstance(context)
        if (!settings.lockVocabEnabled) {
            wm.cancelUniqueWork(WORK)
            context.getSystemService(NotificationManager::class.java).cancel(ID)
            return
        }
        val minutes = LockScreenVocab.normalize(settings.lockVocabMinutes).toLong()
        wm.enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.UPDATE,
            PeriodicWorkRequestBuilder<LockScreenWorker>(minutes, TimeUnit.MINUTES).build(),
        )
        Thread { showNext(context.applicationContext) }.start()
    }

    /** Chọn và hiện từ tiếp theo. Gọi từ luồng nền (đọc assets). */
    fun showNext(context: Context) {
        val settings = SettingsStore(context)
        if (!settings.lockVocabEnabled) return
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val today = LocalDate.now(XpStreak.VN)
        val word = LockScreenVocab.next(
            VocabRepository.all(context), VocabProgressStore(context).all(), today,
            lastId = settings.lockVocabLastId.takeIf { it >= 0 },
        ) ?: return
        settings.lockVocabLastId = word.id

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Từ vựng trên màn hình khoá", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Hiện một từ vựng trên màn hình khoá, đổi từ định kỳ"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        val open = PendingIntent.getActivity(
            context, 10, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val next = PendingIntent.getBroadcast(
            context, 11, Intent(context, LockScreenReceiver::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val title = LockScreenVocab.title(word)
        nm.notify(
            ID,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(word.meaning)
                .setStyle(NotificationCompat.BigTextStyle().bigText(word.meaning).setBigContentTitle(title))
                .setSubText("Từ vựng")
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setContentIntent(open)
                .addAction(0, "Từ khác", next)
                .build(),
        )
    }
}
