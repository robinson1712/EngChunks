package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LeaderboardTest {
    private fun e(uid: String, xp: Int, name: String = uid) = LeaderEntry(uid, name, null, xp)

    @Test
    fun `cùng XP cùng hạng, bỏ người 0 XP`() {
        val r = Leaderboard.rank(listOf(e("a", 50), e("b", 80), e("c", 50), e("d", 0), e("e", 20)), null)
        assertEquals(listOf("b" to 1, "a" to 2, "c" to 2, "e" to 4), r.map { it.entry.uid to it.rank })
    }

    @Test
    fun `điểm trên máy cao hơn thì dùng điểm trên máy`() {
        val r = Leaderboard.rank(listOf(e("a", 50, "An"), e("me", 10, "Tôi")), e("me", 70, "Tên mới"))
        assertEquals("me", r[0].entry.uid)
        assertEquals(70, r[0].entry.xp)
        assertEquals("Tôi", r[0].entry.name)
        assertEquals(true, r[0].isMe)
    }

    @Test
    fun `chưa có trên máy chủ mà đã có điểm thì vẫn hiện mình`() {
        val r = Leaderboard.rank(listOf(e("a", 50)), e("me", 30))
        assertEquals(listOf("a", "me"), r.map { it.entry.uid })
    }

    @Test
    fun `chỉ lấy top 20`() {
        val r = Leaderboard.rank((1..30).map { e("u$it", it) }, null)
        assertEquals(20, r.size)
        assertEquals(30, r.first().entry.xp)
    }

    @Test
    fun `hạng của mình ngoài top lấy theo số người hơn điểm`() {
        val r = Leaderboard.rank((1..25).map { e("u$it", 100 + it) }, e("me", 5))
        assertEquals(26, Leaderboard.myRank(r, 5, 25))
        assertNull(Leaderboard.myRank(r, 5, null))
        assertNull(Leaderboard.myRank(r, 0, 25))
    }

    @Test
    fun `người cần vượt và số XP cần thêm`() {
        val r = Leaderboard.rank(listOf(e("a", 90), e("b", 60), e("me", 40)), e("me", 40))
        assertEquals("b" to 21, Leaderboard.nextTarget(r, 40)!!.let { it.first.uid to it.second })
        assertNull(Leaderboard.nextTarget(Leaderboard.rank(listOf(e("me", 99)), e("me", 99)), 99))
    }

    @Test
    fun `ngoài top thì tính XP cần để vào top`() {
        val r = Leaderboard.rank((1..25).map { e("u$it", 100 + it) }, e("me", 40))
        assertNull(Leaderboard.nextTarget(r, 40))
        assertEquals(106 - 40 + 1, Leaderboard.toEnterTop(r, 40))
        assertNull(Leaderboard.toEnterTop(Leaderboard.rank(listOf(e("a", 90)), e("me", 10)), 10))
    }

    @Test
    fun `XP tuần trên máy và khoảng ngày của tuần`() {
        val p = Progress(weeklyXp = 40, weekId = "2026-W52", dayXp = mapOf(LocalDate.of(2026, 12, 15) to 30, LocalDate.of(2026, 12, 17) to 5, LocalDate.of(2026, 12, 25) to 40))
        assertEquals(40, Leaderboard.myXp(p, "2026-W52"))
        assertEquals(35, Leaderboard.myXp(p, "2026-W51"))
        assertEquals(LocalDate.of(2026, 12, 21), Leaderboard.monday("2026-W52"))
        assertEquals("30/12 – 05/01", Leaderboard.range("2025-W01"))
        assertEquals(LocalDate.of(2020, 12, 28), Leaderboard.monday("2020-W53"))
        assertEquals(3, Leaderboard.daysLeft(LocalDate.of(2026, 12, 25)))
    }
}
