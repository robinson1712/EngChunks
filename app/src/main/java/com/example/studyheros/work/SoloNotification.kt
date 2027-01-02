package com.example.studyheros.work

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import com.example.studyheros.R

/**
 * Đăng thông báo luôn đứng riêng. Từ Android 16, hệ thống gộp các thông báo cùng app mà không có thông báo tổng thành một khối: bấm khối
 * đó chỉ mở app như bấm biểu tượng, và các nút bên trong bị ẩn. Kèm cho mỗi thông báo một thông báo tổng của riêng nó thì không bị gộp;
 * nhóm chỉ có một thông báo nên thông báo tổng không hiện ra.
 */
// AI GỌI: ReminderWorker (nhắc học), LockScreenNotifier (từ vựng trên thanh thông báo)
// ĐỌC/GHI: không
internal object SoloNotification {
    private const val SUMMARY = 100

    /** Đăng [notice] với mã [id] trên kênh [channel]; bấm thì chạy [open]. */
    fun show(context: Context, id: Int, channel: String, notice: NotificationCompat.Builder, open: PendingIntent) {
        val nm = context.getSystemService(NotificationManager::class.java)
        // đăng thông báo tổng trước: thông báo lẻ lên trước một nhịp là hệ thống có thể gộp luôn
        nm.notify(
            id + SUMMARY,
            NotificationCompat.Builder(context, channel).setSmallIcon(R.mipmap.ic_launcher).setGroup(channel).setGroupSummary(true)
                .setSilent(true).setVisibility(NotificationCompat.VISIBILITY_PUBLIC).setContentIntent(open).setAutoCancel(true).build(),
        )
        nm.notify(id, notice.setGroup(channel).setContentIntent(open).build())
    }

    /** Gỡ thông báo [id] và thông báo tổng của nó. */
    fun cancel(context: Context, id: Int) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.cancel(id)
        nm.cancel(id + SUMMARY)
    }
}
