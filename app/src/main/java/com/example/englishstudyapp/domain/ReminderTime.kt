package com.example.englishstudyapp.domain

/** Giờ nhắc ôn tính bằng số phút trong ngày (0..1439); chỉnh theo bước 30 phút và quay vòng qua nửa đêm. */
object ReminderTime {
    const val DEFAULT = 20 * 60
    const val STEP = 30
    private const val DAY = 24 * 60

    fun step(minutes: Int, direction: Int) = Math.floorMod(minutes + direction * STEP, DAY)
    fun format(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)
}
