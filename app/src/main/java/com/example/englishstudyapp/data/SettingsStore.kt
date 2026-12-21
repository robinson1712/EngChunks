package com.example.englishstudyapp.data

import android.content.Context
import com.example.englishstudyapp.domain.ReminderTime

// shortcut: SharedPreferences thay cho DataStore (đủ cho vài giá trị); đổi khi cần Flow hoặc nhiều cài đặt.
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var reminderEnabled: Boolean
        get() = prefs.getBoolean("reminder_enabled", true)
        set(v) = prefs.edit().putBoolean("reminder_enabled", v).apply()

    var reminderMinutes: Int
        get() = prefs.getInt("reminder_minutes", ReminderTime.DEFAULT)
        set(v) = prefs.edit().putInt("reminder_minutes", v).apply()

    /** Số ngày muốn học mỗi tuần. */
    var weeklyGoal: Int
        get() = prefs.getInt("weekly_goal", 3)
        set(v) = prefs.edit().putInt("weekly_goal", v).apply()
}
