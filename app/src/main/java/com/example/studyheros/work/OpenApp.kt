package com.example.studyheros.work

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.studyheros.MainActivity

/** Mở [com.example.studyheros.MainActivity] từ thông báo và widget, ghi kèm có muốn tới thẳng trang Ôn tập không. */
// AI GỌI: ReminderWorker, LockScreenNotifier, LockPageService, VocabWidget (tạo PendingIntent); MainActivity (đọc lại bằng wantsReview)
// ĐỌC/GHI: không
object OpenApp {
    private const val ACTION_REVIEW = "com.example.studyheros.OPEN_REVIEW"
    private const val REQUEST = 10

    /** Mở app ở màn đang để. */
    fun home(context: Context): PendingIntent = open(context, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))

    /** Mở app ở trang Ôn tập; app đang chạy thì dùng lại đúng bản đang chạy. Khác [home] theo nghĩa của `PendingIntent.equals`. */
    fun review(context: Context): PendingIntent = open(context, reviewIntent(context))

    // action riêng vì extra không phân biệt được hai PendingIntent: FLAG_UPDATE_CURRENT của chỗ này sẽ đè đích của chỗ kia.
    // CLEAR_TOP: đang có màn khác nằm trên MainActivity thì dẹp đi, để tới đúng bản đang chạy chứ không dựng bản mới.
    internal fun reviewIntent(context: Context): Intent = Intent(context, MainActivity::class.java).setAction(ACTION_REVIEW)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    /** [intent] là một lần bấm thông báo do [review] tạo; false khi hệ thống phát lại intent cũ lúc mở từ danh sách gần đây. */
    fun wantsReview(intent: Intent?): Boolean =
        intent?.action == ACTION_REVIEW && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0

    private fun open(context: Context, intent: Intent): PendingIntent =
        PendingIntent.getActivity(context, REQUEST, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
