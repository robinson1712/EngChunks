package com.example.englishstudyapp.data

import android.content.Context

// shortcut: SharedPreferences thay Room, chỉ lưu bước đang học (câu hỏi + cụm đã chọn), không lưu tiến độ từng câu; đổi sang Room khi cần lịch sử phiên.
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    var saved: String?
        get() = prefs.getString("screen", null)
        set(v) = put("screen", v)

    /** Câu hỏi đã bắt đầu nhưng chưa nói xong, kể cả khi người học đã thoát ra. */
    var unfinished: String?
        get() = prefs.getString("unfinished", null)
        set(v) = put("unfinished", v)

    private fun put(key: String, v: String?) = prefs.edit().apply { if (v == null) remove(key) else putString(key, v) }.apply()
}
