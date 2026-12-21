package com.example.englishstudyapp.domain

import java.time.LocalDate

/** Số liệu học tính từ nhật ký (ngày, XP) của các lượt nói và lượt ôn. */
data class StudyStats(val streak: Int, val lastStudy: LocalDate?, val weeklyXp: Int, val totalXp: Int) {
    companion object {
        fun of(log: List<Pair<LocalDate, Int>>, today: LocalDate): StudyStats {
            var streak = 0
            var last: LocalDate? = null
            log.map { it.first }.distinct().sorted().forEach {
                streak = XpStreak.onStudied(streak, last, it)
                last = it
            }
            val week = XpStreak.weekId(today)
            return StudyStats(streak, last, log.filter { XpStreak.weekId(it.first) == week }.sumOf { it.second }, log.sumOf { it.second })
        }
    }
}
