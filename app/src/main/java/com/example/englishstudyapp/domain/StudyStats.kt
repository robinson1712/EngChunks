package com.example.englishstudyapp.domain

import java.time.LocalDate

/** Số liệu học tính từ nhật ký (ngày, XP) của các lượt nói và lượt ôn. */
data class StudyStats(val streak: Int, val lastStudy: LocalDate?, val weeklyXp: Int, val totalXp: Int, val days: Int = 0, val daysThisWeek: Int = 0) {
    companion object {
        fun of(log: List<Pair<LocalDate, Int>>, today: LocalDate): StudyStats {
            val dates = log.map { it.first }.distinct().sorted()
            var streak = 0
            var last: LocalDate? = null
            dates.forEach {
                streak = XpStreak.onStudied(streak, last, it)
                last = it
            }
            val week = XpStreak.weekId(today)
            return StudyStats(streak, last, log.filter { XpStreak.weekId(it.first) == week }.sumOf { it.second }, log.sumOf { it.second }, dates.size, dates.count { XpStreak.weekId(it) == week })
        }
    }
}
