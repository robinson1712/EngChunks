package com.example.studyheros.domain

/** Các từ đã hiện trên màn hình khoá ở hai phía của từ đang hiện, để vuốt lui về từ cũ rồi vuốt tới lại đúng thứ tự. */
class WordTrail {
    private val back = ArrayDeque<Int>()
    private val ahead = ArrayDeque<Int>()

    /** Rời từ [current] sang từ kế bên ([forward] = tới, ngược lại là lui). Trả null khi phía đó chưa có từ nào: cần chọn từ mới. */
    fun turn(current: Int?, forward: Boolean): Int? {
        val (from, to) = if (forward) ahead to back else back to ahead
        if (current != null) to.addLast(current)
        return from.removeLastOrNull()
    }

    /** Bỏ các từ phía trước, để lần tới tiếp theo là từ mới. */
    fun forgetAhead() = ahead.clear()
}
