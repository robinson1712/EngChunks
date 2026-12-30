package com.example.studyheros.work

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.studyheros.R
import com.example.studyheros.core.AppScope
import com.example.studyheros.data.local.SettingsStore
import com.example.studyheros.ui.lock.LockPageActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Chờ lúc tắt màn hình để đặt sẵn trang từ vựng ([LockPageActivity]) lên trên màn hình khoá, nên bấm nút nguồn là thấy ngay.
 * Android chỉ báo tắt/bật màn hình cho app đang chạy, vì vậy phải là foreground service.
 */
class LockPageService : Service() {
    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // đang gọi điện thì cảm biến cũng tắt màn hình khi áp tai: không che màn hình cuộc gọi
            val inCall = getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL
            if (inCall || !allowed(context)) return
            LockPageActivity.show(context)
            // máy chặn thì startActivity vẫn im lặng, không báo lỗi: chờ một lát xem trang có mở thật không
            AppScope.launch {
                _blocked.value = withTimeoutOrNull(OPEN_TIMEOUT_MS) { while (!LockPageActivity.isOpen) delay(100); true } == null
                if (_blocked.value) Log.w(TAG, "Máy chặn mở trang từ vựng khi app chạy nền")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, ID, notification(), type)
        ContextCompat.registerReceiver(this, screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) = START_STICKY

    override fun onDestroy() {
        unregisterReceiver(screenOff)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Trang từ vựng khi bật màn hình", NotificationManager.IMPORTANCE_MIN).apply {
                description = "Thông báo bắt buộc của Android khi tính năng đang chạy, có thể ẩn"
                setShowBadge(false)
            },
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_book)
            .setContentTitle("Trang từ vựng đang bật")
            .setContentText("Bấm nút nguồn để xem từ, tắt trong Hồ sơ")
            .setVisibility(NotificationCompat.VISIBILITY_SECRET) // không hiện trên màn hình khoá
            .setGroup(CHANNEL)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(LockScreenNotifier.openApp(this))
            .build()
    }

    companion object {
        private const val CHANNEL = "lock_page"
        private const val ID = 3
        private const val TAG = "LockPageService"
        private const val OPEN_TIMEOUT_MS = 3_000L

        private val _blocked = MutableStateFlow(false)

        /** Lần tắt màn hình gần nhất máy không cho mở trang (ColorOS, MIUI… có thêm quyền riêng ngoài quyền của Android). */
        val blocked: StateFlow<Boolean> = _blocked.asStateFlow()

        /** Quyền "Hiển thị trên ứng dụng khác": Android bắt buộc để mở màn hình khi app đang ở nền. */
        fun allowed(context: Context): Boolean = Settings.canDrawOverlays(context)

        /** Bật/tắt service theo cài đặt. */
        suspend fun sync(context: Context) {
            val intent = Intent(context, LockPageService::class.java)
            if (!SettingsStore(context).current().lockPageEnabled || !allowed(context)) {
                context.stopService(intent)
                return
            }
            // Android có thể từ chối khi app đang ở nền; lần mở app sau sẽ bật lại
            runCatching { ContextCompat.startForegroundService(context, intent) }.onFailure { Log.w(TAG, "Chưa bật được", it) }
        }
    }
}

/** Khởi động lại máy hoặc cập nhật app xong thì bật lại trang từ vựng. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        AppScope.launch { try { LockPageService.sync(context.applicationContext) } finally { pending.finish() } }
    }
}
