package com.example.englishstudyapp.domain

import java.time.LocalDate

/** Người đang dùng app: đăng nhập Google ([uid] khác null) hoặc khách. Khách không được lưu lịch sử học tập. */
data class Account(val uid: String?, val displayName: String, val email: String?) {
    val isGuest get() = uid == null
    val initial get() = displayName.trim().firstOrNull()?.uppercase() ?: "?"

    companion object {
        val GUEST = Account(null, "Khách", null)

        fun signedIn(uid: String, displayName: String?, email: String?) =
            Account(uid, displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@') ?: "Bạn", email)
    }
}

/** Tên tệp lưu trữ riêng cho từng tài khoản; khách có tệp riêng và bị xoá mỗi lần mở app. */
object AccountScope {
    const val GUEST_SUFFIX = "guest"

    fun storageName(base: String, account: Account) = "${base}_${account.uid?.let { "u_$it" } ?: GUEST_SUFFIX}"
}

/** Chuỗi streak và XP của một tài khoản. */
data class Progress(
    val streak: Int = 0,
    val lastStudy: LocalDate? = null,
    val totalXp: Int = 0,
    val weeklyXp: Int = 0,
    val weekId: String? = null,
) {
    /** Ghi một lần học/ôn được [xp] vào ngày [today]: cập nhật streak, XP tổng và XP tuần (sang tuần mới thì tính lại). */
    fun record(xp: Int, today: LocalDate): Progress {
        val week = XpStreak.weekId(today)
        val gain = xp.coerceAtLeast(0)
        return Progress(
            streak = XpStreak.onStudied(streak, lastStudy, today),
            lastStudy = today,
            totalXp = totalXp + gain,
            weeklyXp = (if (weekId == week) weeklyXp else 0) + gain,
            weekId = week,
        )
    }

    fun streakOn(today: LocalDate) = XpStreak.displayStreak(streak, lastStudy, today)

    fun weeklyXpOn(today: LocalDate) = if (weekId == XpStreak.weekId(today)) weeklyXp else 0
}
