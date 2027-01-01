package com.example.studyheros.domain

import java.time.LocalDate

/**
 * Số lượt đã hỏi Gemini trong ngày [day] (giờ Việt Nam) của một tài khoản, hoặc của máy này khi là khách.
 * Cả app dùng chung một hạn mức nên mỗi tài khoản và khách trên mỗi máy chỉ được [DAILY] lượt.
 */
data class AiUsage(val day: LocalDate, val used: Int) {
    /** Dùng một lượt vào ngày [today]; null nếu đã hết lượt. Chỉ đếm lại từ đầu khi [today] sau [day] (AC-17 tới AC-19 việc 93). */
    fun take(today: LocalDate): AiUsage? {
        // đồng hồ bị lùi thì không đếm lại, kẻo chỉnh giờ là có thêm lượt
        val current = if (today.isAfter(day)) AiUsage(today, 0) else this
        return if (current.used >= DAILY) null else current.copy(used = current.used + 1)
    }

    companion object {
        const val DAILY = 30
    }
}
