package com.example.studyheros.domain

import java.time.LocalDate

/** Nội dung một thông báo nhắc học; [openReview] = bấm vào mở thẳng "Ôn hôm nay", không thì mở Trang chủ. */
data class ReminderNote(val title: String, val text: String, val openReview: Boolean)

/**
 * Chọn nội dung nhắc lúc đến giờ nhắc mỗi ngày.
 * - Có thẻ đến hạn: nhắc ôn (mở màn Ôn tập); nếu hôm nay chưa học thì nói thêm là ôn xong sẽ giữ được chuỗi.
 * - Không có thẻ đến hạn nhưng hôm nay chưa học (và bật [remindNotStudied]): nhắc học 1 bài; đang có chuỗi thì báo chuỗi sắp mất.
 * - Đã học hôm nay và không còn thẻ cần ôn: không nhắc.
 * [canTrack] = false (khách, không lưu tiến độ) thì không biết đã học hay chưa, chỉ nhắc ôn thẻ.
 */
object DailyReminder {
    fun note(due: Int, progress: Progress, today: LocalDate, remindNotStudied: Boolean, canTrack: Boolean = true): ReminderNote? {
        val studiedToday = progress.lastStudy == today
        val notStudied = canTrack && remindNotStudied && !studiedToday
        val streak = XpStreak.displayStreak(progress.streak, progress.lastStudy, today)
        return when {
            due > 0 && notStudied && streak > 0 ->
                ReminderNote("Giữ chuỗi $streak ngày nhé!", "Bạn có $due thẻ cần ôn. Ôn xong là giữ được chuỗi hôm nay.", openReview = true)
            due > 0 -> ReminderNote("Đến giờ ôn rồi!", "Bạn có $due thẻ cần ôn hôm nay", openReview = true)
            notStudied && streak > 0 ->
                ReminderNote("🔥 Chuỗi $streak ngày sắp mất!", "Hôm nay bạn chưa học. Học 1 bài khoảng 5 phút để giữ chuỗi nhé.", openReview = false)
            notStudied -> ReminderNote("Hôm nay bạn chưa học", "Dành 5 phút luyện nói một câu hỏi để bắt đầu chuỗi ngày học nhé.", openReview = false)
            else -> null
        }
    }
}
