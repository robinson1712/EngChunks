package com.example.studyheros.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields

/** Một người trên bảng xếp hạng tuần. */
data class LeaderEntry(val uid: String, val name: String, val photoUrl: String?, val xp: Int)

data class RankedEntry(val rank: Int, val entry: LeaderEntry, val isMe: Boolean)

/** Xếp hạng tuần theo XP: cùng XP thì cùng hạng (1, 2, 2, 4), người 0 XP không lên bảng. */
object Leaderboard {
    const val TOP = 20

    /**
     * Xếp [entries] (đã lấy từ máy chủ) sau khi thay điểm của mình bằng [myXp] nếu ở máy cao hơn
     * (vừa học xong mà chưa kịp gửi lên), lấy [TOP] người đầu.
     */
    fun rank(entries: List<LeaderEntry>, me: LeaderEntry?): List<RankedEntry> {
        val merged = entries.filter { it.uid != me?.uid }.toMutableList()
        val mine = entries.firstOrNull { it.uid == me?.uid }
        if (me != null) {
            val xp = maxOf(me.xp, mine?.xp ?: 0)
            if (xp > 0) merged += me.copy(xp = xp, name = mine?.name ?: me.name, photoUrl = me.photoUrl ?: mine?.photoUrl)
        }
        val sorted = merged.filter { it.xp > 0 }.sortedWith(compareByDescending<LeaderEntry> { it.xp }.thenBy { it.name.lowercase() })
        var rank = 0
        return sorted.mapIndexed { i, e ->
            if (i == 0 || sorted[i - 1].xp != e.xp) rank = i + 1
            RankedEntry(rank, e, e.uid == me?.uid)
        }.take(TOP)
    }

    /** Hạng của mình: trong top thì lấy luôn, ngoài top thì = số người hơn điểm + 1 (null khi chưa biết). */
    fun myRank(ranked: List<RankedEntry>, myXp: Int, higherCount: Long?): Int? {
        ranked.firstOrNull { it.isMe }?.let { return it.rank }
        if (myXp <= 0) return null
        return higherCount?.let { it.toInt() + 1 }
    }

    /** Người ngay trên mình (khi mình trong top) và số XP cần thêm để vượt; null khi đã hạng 1 hoặc mình ngoài top. */
    fun nextTarget(ranked: List<RankedEntry>, myXp: Int): Pair<LeaderEntry, Int>? {
        if (ranked.none { it.isMe }) return null
        val above = ranked.lastOrNull { !it.isMe && it.entry.xp > myXp } ?: return null
        return above.entry to (above.entry.xp - myXp + 1)
    }

    /** Số XP cần thêm để vào top khi bảng đã đủ [TOP] người mà chưa có mình. */
    fun toEnterTop(ranked: List<RankedEntry>, myXp: Int): Int? {
        if (ranked.any { it.isMe } || ranked.size < TOP) return null
        return (ranked.last().entry.xp - myXp + 1).coerceAtLeast(1)
    }

    /** XP của mình trong tuần [weekId] theo dữ liệu trên máy. */
    fun myXp(progress: Progress, weekId: String): Int =
        if (progress.weekId == weekId) progress.weeklyXp
        else progress.dayXp.filterKeys { XpStreak.weekId(it) == weekId }.values.sum()

    /** Thứ Hai đầu tuần của [weekId] ("2026-W52"). */
    fun monday(weekId: String): LocalDate {
        val (year, week) = weekId.split("-W").map { it.toInt() }
        return LocalDate.of(year, 6, 1)
            .with(IsoFields.WEEK_BASED_YEAR, year.toLong())
            .with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, week.toLong())
            .with(DayOfWeek.MONDAY)
    }

    private val DAY = DateTimeFormatter.ofPattern("dd/MM")

    /** "21/12 – 27/12" */
    fun range(weekId: String): String = monday(weekId).let { "${DAY.format(it)} – ${DAY.format(it.plusDays(6))}" }

    /** Số ngày còn lại tới hết tuần (tính cả hôm nay). */
    fun daysLeft(today: LocalDate): Int = 8 - today.dayOfWeek.value
}
