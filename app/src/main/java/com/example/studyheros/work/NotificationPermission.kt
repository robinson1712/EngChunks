package com.example.studyheros.work

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat

/**
 * Quyền hiện thông báo. Từ Android 13 phải xin quyền POST_NOTIFICATIONS lúc chạy;
 * máy cũ hơn không có quyền này, chỉ cần người dùng chưa tắt thông báo của app trong Cài đặt.
 */
object NotificationPermission {
    // chuỗi hằng được chép vào app, chỉ dùng khi [runtime] (Android 13+)
    @SuppressLint("InlinedApi")
    const val NAME = Manifest.permission.POST_NOTIFICATIONS

    /** Có cần hỏi quyền lúc chạy không (chỉ Android 13 trở lên). */
    val runtime get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun granted(context: Context): Boolean =
        if (runtime) context.checkSelfPermission(NAME) == PackageManager.PERMISSION_GRANTED
        else NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Bật nhắc/thông báo mà chưa có quyền thì hỏi; máy cũ không hỏi được. */
    fun shouldRequest(context: Context) = runtime && !granted(context)
}
