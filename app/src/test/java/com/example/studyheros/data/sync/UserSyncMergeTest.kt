package com.example.studyheros.data.sync

import com.example.studyheros.data.local.db.SessionResultEntity
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.domain.Progress
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UserSyncMergeTest {
    private fun vocab(id: Int, at: Long) = VocabProgressEntity("u_1", id, 0, "2026-12-26", false, at)
    private fun result(id: String) = SessionResultEntity(id, "u_1", "q", "", emptyList(), "1,1,1", 30, "2026-12-25", "100,100,100,80", 1)
    private val d25 = LocalDate.of(2026, 12, 25)

    @Test fun vocabNewerSideWinsAndMissingAreCopied() {
        val diff = UserSyncMerge.vocab(
            local = listOf(vocab(1, 10), vocab(2, 30), vocab(3, 5)),
            remote = listOf(vocab(1, 20), vocab(2, 10), vocab(4, 1)),
        )
        assertEquals(listOf(1, 4), diff.toLocal.map { it.vocabId })
        assertEquals(listOf(2, 3), diff.toRemote.map { it.vocabId })
    }

    @Test fun equalVocabIsLeftAlone() {
        val diff = UserSyncMerge.vocab(listOf(vocab(1, 10)), listOf(vocab(1, 10)))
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
