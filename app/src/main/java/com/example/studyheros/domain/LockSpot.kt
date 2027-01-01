package com.example.studyheros.domain

/**
 * Chỗ hiện từ vựng ngoài app: thông báo, widget, trang màn hình khoá. Mỗi chỗ giữ một từ riêng.
 * [key] là phần đầu tên khoá trong cài đặt. Của [NOTICE] trùng với khoá bản cũ dùng chung cho cả ba chỗ, nên không đổi được.
 */
enum class LockSpot(val key: String) {
    NOTICE("lock_vocab"),
    WIDGET("widget_vocab"),
    PAGE("lock_page");

    companion object {
        /** Chỗ có tên [name] (như [Enum.name]); null khi trống hoặc lạ, ví dụ nút còn sót từ bản app cũ. */
        fun of(name: String?): LockSpot? = entries.firstOrNull { it.name == name }
    }
}

/** Từ đang hiện ở một chỗ và đã mở nghĩa chưa. */
data class ShownWord(val id: Int, val revealed: Boolean)
