package com.example.studyheros.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.CoroutineWorker
import kotlinx.coroutines.launch
import androidx.work.WorkerParameters
import com.example.studyheros.MainActivity
import com.example.studyheros.R
import com.example.studyheros.domain.LockScreenVocab
import com.example.studyheros.domain.XpStreak
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.data.repository.VocabProgressStore
import com.example.studyheros.data.repository.VocabRepository

/** Đổi từ trên màn hình khoá theo chu kỳ người dùng chọn. */
class LockScreenWorker(private val context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        LockScreenNotifier.showNext(context)
        return Result.success()
    }
}

/** Nút "Từ khác" trên thông báo: hiện ngay từ tiếp theo. */
class LockScreenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync() // đọc bộ từ trong database ở luồng nền
        AppScope.launch {
            try { LockScreenNotifier.showNext(context.applicationContext) } finally { pending.finish() }
        }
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
    suspend fun apply(context: Context) {
        val settings = SettingsStore(context).current()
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
        showNext(context.applicationContext)
    }

    /** Chọn và hiện từ tiếp theo (đọc bộ từ và tiến độ trong database). */
    suspend fun showNext(context: Context) {
        val store = SettingsStore(context)
        val settings = store.current()
        if (!settings.lockVocabEnabled) return
        if (!NotificationPermission.granted(context)) return
        val today = LocalDate.now(XpStreak.VN)
        val word = LockScreenVocab.next(
            VocabRepository.all(context), VocabProgressStore(context).all(), today,
            lastId = settings.lockVocabLastId.takeIf { it >= 0 },
        ) ?: return
        store.setLockVocabLastId(word.id)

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
