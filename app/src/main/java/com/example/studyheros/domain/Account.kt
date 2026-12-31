package com.example.studyheros.domain

import java.time.LocalDate

/** Người đang dùng app: đã đăng nhập Google hoặc email ([uid] khác null), hoặc khách. Khách không được lưu lịch sử học tập. */
data class Account(val uid: String?, val displayName: String, val email: String?, val photoUrl: String? = null) {
    val isGuest get() = uid == null
    val initial get() = displayName.trim().firstOrNull()?.uppercase() ?: "?"

    companion object {
        val GUEST = Account(null, "Khách", null)

        fun signedIn(uid: String, displayName: String?, email: String?, photoUrl: String? = null) =
            Account(uid, displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore('@') ?: "Bạn", email, photoUrl)
    }
}

/**
 * Phân dữ liệu theo tài khoản: database dùng [owner], dữ liệu của khách bị xoá mỗi lần mở app.
 * [storageName] là tên tệp của bản cũ, hiện chỉ còn unit test gọi.
 */
object AccountScope {
    const val GUEST_SUFFIX = "guest"

    fun storageName(base: String, account: Account) = "${base}_${owner(account)}"

    /** Chủ sở hữu dữ liệu trong database: "u_<uid>" hoặc "guest". */
    fun owner(account: Account) = account.uid?.let { "u_$it" } ?: GUEST_SUFFIX
}

/** Chuỗi streak và XP của một tài khoản. */
data class Progress(
    val streak: Int = 0,
    val lastStudy: LocalDate? = null,
    val totalXp: Int = 0,
    val weeklyXp: Int = 0,
    val weekId: String? = null,
    val bestStreak: Int = 0,
    /** XP từng ngày đã học (có mặt = ngày đó có học, kể cả 0 XP). */
    val dayXp: Map<LocalDate, Int> = emptyMap(),
) {
    /** Ghi một lần học/ôn được [xp] vào ngày [today]: cập nhật streak, XP tổng và XP tuần (sang tuần mới thì tính lại). */
    fun record(xp: Int, today: LocalDate): Progress {
        val week = XpStreak.weekId(today)
        val gain = xp.coerceAtLeast(0)
        val newStreak = XpStreak.onStudied(streak, lastStudy, today)
        return Progress(
            streak = newStreak,
            bestStreak = maxOf(bestStreak, newStreak),
            lastStudy = today,
            totalXp = totalXp + gain,
            weeklyXp = (if (weekId == week) weeklyXp else 0) + gain,
            weekId = week,
            dayXp = dayXp + (today to (dayXp[today] ?: 0) + gain),
        )
    }

    fun streakOn(today: LocalDate) = XpStreak.displayStreak(streak, lastStudy, today)

    /** Kỷ lục streak; tính cả streak đang chạy để dữ liệu cũ (chưa lưu kỷ lục) vẫn đúng. */
    fun bestStreakOn(today: LocalDate) = maxOf(bestStreak, streakOn(today))

    fun weeklyXpOn(today: LocalDate) = if (weekId == XpStreak.weekId(today)) weeklyXp else 0

    companion object {
        /** Lưu [dayXp] thành chuỗi "2026-12-24:10,2026-12-25:30". */
        fun encodeDays(days: Map<LocalDate, Int>) = days.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }

        fun decodeDays(s: String?): Map<LocalDate, Int> = s.orEmpty().split(',').mapNotNull { e ->
            val parts = e.split(':')
            if (parts.size != 2) null else runCatching { LocalDate.parse(parts[0]) to parts[1].toInt() }.getOrNull()
        }.toMap()
    }
}
