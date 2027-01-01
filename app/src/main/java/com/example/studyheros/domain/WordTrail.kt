package com.example.studyheros.domain

/** Các từ đã hiện trên màn hình khoá ở hai phía của từ đang hiện, để vuốt lui về từ cũ rồi vuốt tới lại đúng thứ tự. */
class WordTrail {
    private val back = ArrayDeque<Int>()
    private val ahead = ArrayDeque<Int>()

    /**
     * Rời từ [current] sang từ kế bên ([forward] = tới, ngược lại là lui). Từ không [usable] (đang hiện ở chỗ khác, đã bị xoá) thì bỏ
     * hẳn khỏi danh sách và xét từ kế nữa cùng phía. Trả null khi phía đó không còn từ nào: cần chọn từ mới.
     */
    fun turn(current: Int?, forward: Boolean, usable: (Int) -> Boolean = { true }): Int? {
        val (from, to) = if (forward) ahead to back else back to ahead
        if (current != null) to.addLast(current)
        while (true) {
            val id = from.removeLastOrNull() ?: return null
            if (usable(id)) return id
        }
    }

    /** Bỏ các từ phía trước, để lần tới tiếp theo là từ mới. */
    fun forgetAhead() = ahead.clear()
}
