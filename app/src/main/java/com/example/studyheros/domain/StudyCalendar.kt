package com.example.studyheros.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Lịch học theo tháng kiểu ô màu: mỗi cột là một tuần (Thứ 2 → Chủ nhật), ô đậm dần theo XP trong ngày. */
object StudyCalendar {
    const val MAX_LEVEL = 4

    /** Các tuần (cột) của [month], mỗi tuần 7 ô; ô ngoài tháng là null. */
    fun weeks(month: YearMonth): List<List<LocalDate?>> {
        val first = month.atDay(1)
        val start = first.minusDays((first.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        val last = month.atEndOfMonth()
        return generateSequence(start) { it.plusWeeks(1) }.takeWhile { !it.isAfter(last) }
            .map { monday -> (0L until 7L).map { d -> monday.plusDays(d).takeIf { YearMonth.from(it) == month } } }
            .toList()
    }

    /** Độ đậm của ô: 0 = chưa học, 1–4 theo XP (có học mà chưa có XP vẫn là 1). */
    fun level(xp: Int?): Int = when {
        xp == null -> 0
        xp < 20 -> 1
        xp < 50 -> 2
        xp < 100 -> 3
        else -> MAX_LEVEL
    }

    /** Ngày đã học kèm XP; dữ liệu cũ chưa lưu theo ngày thì lấy các ngày của streak hiện tại (XP 0). */
    fun studyDays(progress: Progress): Map<LocalDate, Int> {
        val last = progress.lastStudy ?: return progress.dayXp
        val backfill = (0 until progress.streak).associate { last.minusDays(it.toLong()) to 0 }
        return backfill + progress.dayXp
    }

    /** Số ngày đã học trong [month]. */
    fun daysIn(month: YearMonth, days: Map<LocalDate, Int>) = days.keys.count { YearMonth.from(it) == month }
}
