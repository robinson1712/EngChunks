package com.example.englishstudyapp.data

import android.content.Context
import com.example.englishstudyapp.domain.ReminderTime
import com.example.englishstudyapp.domain.SpeakingLevel

// shortcut: SharedPreferences thay cho DataStore (đủ cho vài giá trị); đổi khi cần Flow hoặc nhiều cài đặt.
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var reminderEnabled: Boolean
        get() = prefs.getBoolean("reminder_enabled", true)
        set(v) = prefs.edit().putBoolean("reminder_enabled", v).apply()

    var reminderMinutes: Int
        get() = prefs.getInt("reminder_minutes", ReminderTime.DEFAULT)
        set(v) = prefs.edit().putInt("reminder_minutes", v).apply()

    /** null khi chưa qua màn chào. */
    var level: SpeakingLevel?
        get() = SpeakingLevel.entries.find { it.name == prefs.getString("level", null) }
        set(v) = prefs.edit().putString("level", v?.name).apply()

    /** Người học đã đồng ý gửi chữ cho AI. */
    var aiConsent: Boolean
        get() = prefs.getBoolean("ai_consent", false)
        set(v) = prefs.edit().putBoolean("ai_consent", v).apply()

    /** Số ngày muốn học mỗi tuần. */
    var weeklyGoal: Int
        get() = prefs.getInt("weekly_goal", 3)
        set(v) = prefs.edit().putInt("weekly_goal", v).apply()
}
