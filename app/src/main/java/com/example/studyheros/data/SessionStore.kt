package com.example.studyheros.data

import android.content.Context

/**
 * Bài đang học dở của tài khoản hiện tại: màn học gần nhất ([saved], dạng "Kind|questionId|id,id")
 * và app có đang ở trong bài khi bị tắt hay không ([inLesson]). Rời bài về Trang chủ thì vẫn giữ [saved]
 * để hiện thẻ "Tiếp tục bài đang học"; học xong (màn kết quả) thì xoá.
 */
class SessionStore(context: Context) {
    private val prefs = AccountStorage.prefs(context, "session")

    var saved: String?
        get() = prefs.getString("screen", null)
        set(v) = prefs.edit().apply { if (v == null) remove("screen") else putString("screen", v) }.apply()

    var inLesson: Boolean
        get() = prefs.getBoolean("in_lesson", false)
        set(v) = prefs.edit().putBoolean("in_lesson", v).apply()

    companion object {
        /** Mã câu hỏi của bài đã lưu, null nếu không có bài nào. */
        fun questionId(saved: String?): String? = saved?.split('|')?.takeIf { it.size == 3 }?.get(1)?.takeIf { it.isNotEmpty() }
    }
}
