package com.example.englishstudyapp.data

import android.content.Context

// shortcut: SharedPreferences thay Room, chỉ lưu bước đang học (câu hỏi + cụm đã chọn), không lưu tiến độ từng câu; đổi sang Room khi cần lịch sử phiên.
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    var saved: String?
        get() = prefs.getString("screen", null)
        set(v) = prefs.edit().apply { if (v == null) remove("screen") else putString("screen", v) }.apply()
}
