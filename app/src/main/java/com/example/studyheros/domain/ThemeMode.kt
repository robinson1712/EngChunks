package com.example.studyheros.domain

/** Chế độ hiển thị người dùng chọn: theo hệ thống, luôn sáng hoặc luôn tối. */
enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Theo máy"),
    LIGHT("light", "Sáng"),
    DARK("dark", "Tối");

    /** Có dùng giao diện tối không, biết máy đang tối hay sáng. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        /** Đọc id đã lưu; id lạ hoặc chưa có thì theo hệ thống. */
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
