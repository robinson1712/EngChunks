package com.example.studyheros.data.sync

import com.example.studyheros.data.local.db.CardEntity
import com.example.studyheros.data.local.db.SessionResultEntity
import com.example.studyheros.domain.Progress
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UserSyncMergeTest {
    private fun card(id: String, at: Long, deleted: Boolean = false) = CardEntity("u_1", id, "t$id", "m", "free", "", 0, "2026-12-26", false, at, deleted)
    private fun result(id: String) = SessionResultEntity(id, "u_1", "q", "", emptyList(), "1,1,1", 30, "2026-12-25", "100,100,100,80", 1)
    private val d25 = LocalDate.of(2026, 12, 25)

    @Test fun cardsNewerSideWinsAndMissingAreCopied() {
        val diff = UserSyncMerge.cards(
            local = listOf(card("a", 10), card("b", 30), card("c", 5)),
            remote = listOf(card("a", 20), card("b", 10), card("d", 1)),
        )
        assertEquals(listOf("a", "d"), diff.toLocal.map { it.id })
        assertEquals(listOf("b", "c"), diff.toRemote.map { it.id })
    }

    @Test fun deletionTravelsAsNewerTombstone() {
        val diff = UserSyncMerge.cards(listOf(card("a", 10)), listOf(card("a", 50, deleted = true)))
        assertEquals(true, diff.toLocal.single().deleted)
    }

    @Test fun equalCardsAreLeftAlone() {
        val diff = UserSyncMerge.cards(listOf(card("a", 10)), listOf(card("a", 10)))
        assertEquals(0, diff.toLocal.size + diff.toRemote.size)
    }

    @Test fun resultsAreUnionById() {
        val diff = UserSyncMerge.results(listOf(result("1"), result("2")), listOf(result("2"), result("3")))
        assertEquals(listOf("3"), diff.toLocal.map { it.id })
        assertEquals(listOf("1"), diff.toRemote.map { it.id })
    }

    @Test fun daysTakeTheLargerXp() {
        val diff = UserSyncMerge.days(mapOf(d25 to 30, d25.minusDays(1) to 10), mapOf(d25 to 50, d25.minusDays(2) to 5))
        assertEquals(setOf(d25 to 50, d25.minusDays(2) to 5), diff.toLocal.toSet())
        assertEquals(listOf(d25.minusDays(1) to 10), diff.toRemote)
    }

    @Test fun progressFollowsLatestStudyAndMaxXp() {
        val local = Progress(streak = 2, lastStudy = d25.minusDays(1), totalXp = 300, weeklyXp = 40, weekId = "2026-W52", bestStreak = 5)
        val remote = RemoteProgress(streak = 3, bestStreak = 3, totalXp = 250, weeklyXp = 90, weekId = "2026-W52", lastStudy = d25)
        val p = UserSyncMerge.progress(local, remote)
        assertEquals(3, p.streak)
        assertEquals(d25, p.lastStudy)
        assertEquals(300, p.totalXp)
        assertEquals(5, p.bestStreak)
        assertEquals(90, p.weeklyXp)
    }

    @Test fun newerWeekWins() {
        val local = Progress(weeklyXp = 400, weekId = "2026-W51")
        val p = UserSyncMerge.progress(local, RemoteProgress(weeklyXp = 20, weekId = "2026-W52"))
        assertEquals("2026-W52" to 20, p.weekId to p.weeklyXp)
        assertEquals(local, UserSyncMerge.progress(local, null))
    }

    @Test fun weeklyXpIsWrittenInStepsOfAtMost100() {
        assertEquals(listOf(100, 200, 250), UserSyncMerge.weeklySteps(0, 250))
        assertEquals(listOf(140), UserSyncMerge.weeklySteps(40, 140))
        assertEquals(listOf(140, 141), UserSyncMerge.weeklySteps(40, 141))
        assertEquals(emptyList<Int>(), UserSyncMerge.weeklySteps(90, 90))
    }
}
