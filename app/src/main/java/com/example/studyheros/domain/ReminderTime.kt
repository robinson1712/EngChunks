package com.example.studyheros.domain

/** Giờ nhắc ôn tính bằng số phút trong ngày (0..1439). */
object ReminderTime {
    const val DEFAULT = 20 * 60

    /** Đổi [hour] giờ [minute] phút ra số phút trong ngày. */
    fun of(hour: Int, minute: Int): Int = hour * 60 + minute
    fun format(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)
}
