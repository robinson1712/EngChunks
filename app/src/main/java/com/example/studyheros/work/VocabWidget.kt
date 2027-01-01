package com.example.studyheros.work

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.example.studyheros.R
import com.example.studyheros.core.AppScope
import com.example.studyheros.domain.LockSpot
import kotlinx.coroutines.launch

/**
 * Widget học từ vựng cho màn hình chính và màn hình khoá (máy có hỗ trợ widget màn hình khoá). Nội dung và thao tác
 * do [LockScreenNotifier] quản lý, cách chấm giống thông báo nhưng widget giữ từ riêng ([LockSpot.WIDGET]).
 */
// AI GỌI: hệ thống (onUpdate, onEnabled, onDisabled); LockScreenNotifier gọi update, placed;
//         ProfileViewModel gọi canPin, requestPin
// ĐỌC/GHI: không tự đọc ghi dữ liệu; mọi việc qua LockScreenNotifier
//
// CHỖ BẤM TRÊN WIDGET       | CHẠY GÌ (qua LockScreenReceiver)
// "Từ khác ›"               | showNext
// "Hiện nghĩa"              | reveal
// "Chưa nhớ" / "Đã nhớ"     | answer
// Chỗ còn lại của widget    | openApp: mở app
class VocabWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = async(context) { LockScreenNotifier.refresh(it, LockSpot.WIDGET) }

    /** Đặt widget đầu tiên: bắt đầu đổi từ định kỳ. */
    override fun onEnabled(context: Context) = async(context) { LockScreenNotifier.sync(it) }

    /** Gỡ widget cuối cùng: dừng đổi từ nếu cũng không dùng thông báo. */
    override fun onDisabled(context: Context) = async(context) { LockScreenNotifier.sync(it) }

    private fun async(context: Context, block: suspend (Context) -> Unit) {
        val pending = goAsync()
        AppScope.launch { try { block(context.applicationContext) } finally { pending.finish() } }
    }

    companion object {
        private fun component(context: Context) = ComponentName(context, VocabWidget::class.java)

        /** Người dùng đã đặt ít nhất một widget. */
        fun placed(context: Context): Boolean = AppWidgetManager.getInstance(context).getAppWidgetIds(component(context)).isNotEmpty()

        fun canPin(context: Context): Boolean = AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

        /** Mở hộp thoại của hệ thống để thêm widget ra màn hình chính. */
        fun requestPin(context: Context) { AppWidgetManager.getInstance(context).requestPinAppWidget(component(context), null, null) }

        fun update(context: Context, word: LockWord) {
            if (!placed(context)) return
            val id = word.entry.id
            fun click(action: String) = LockScreenNotifier.action(context, LockSpot.WIDGET, action, id)
            val v = RemoteViews(context.packageName, R.layout.widget_vocab).apply {
                setTextViewText(R.id.widget_note, word.note)
                setTextViewText(R.id.widget_word, word.entry.word)
                setTextViewText(R.id.widget_meaning, if (word.revealed) word.entry.meaning else context.getString(R.string.widget_question))
                setViewVisibility(R.id.widget_reveal, if (word.revealed) View.GONE else View.VISIBLE)
                setViewVisibility(R.id.widget_answers, if (word.revealed) View.VISIBLE else View.GONE)
                // [Nút "Từ khác ›"] -> showNext
                setOnClickPendingIntent(R.id.widget_next, click(LockScreenNotifier.ACTION_NEXT))
                // [Nút "Hiện nghĩa"] -> reveal
                setOnClickPendingIntent(R.id.widget_reveal, click(LockScreenNotifier.ACTION_REVEAL))
                // [Nút "Chưa nhớ"] -> answer(false)
                setOnClickPendingIntent(R.id.widget_forgot, click(LockScreenNotifier.ACTION_FORGOT))
                // [Nút "Đã nhớ"] -> answer(true)
                setOnClickPendingIntent(R.id.widget_known, click(LockScreenNotifier.ACTION_KNOWN))
                // [Chạm chỗ còn lại] -> mở app
                setOnClickPendingIntent(R.id.widget_root, LockScreenNotifier.openApp(context))
            }
            AppWidgetManager.getInstance(context).updateAppWidget(component(context), v)
        }
    }
}
