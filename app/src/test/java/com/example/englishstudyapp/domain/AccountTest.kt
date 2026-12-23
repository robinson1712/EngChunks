package com.example.englishstudyapp.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountTest {
    private val monday = LocalDate.of(2026, 12, 21)

    @Test fun guestIsGuestAndSignedInIsNot() {
        assertTrue(Account.GUEST.isGuest)
        assertFalse(Account.signedIn("abc", "An", "an@x.com").isGuest)
    }

    @Test fun displayNameFallsBackToEmailThenDefault() {
        assertEquals("An", Account.signedIn("1", "An", "an@x.com").displayName)
        assertEquals("an", Account.signedIn("1", " ", "an@x.com").displayName)
        assertEquals("Bạn", Account.signedIn("1", null, null).displayName)
        assertEquals("A", Account.signedIn("1", "an", null).initial)
    }

    @Test fun eachAccountAndGuestHaveSeparateStorage() {
        val a = AccountScope.storageName("cards", Account.signedIn("1", "A", null))
        val b = AccountScope.storageName("cards", Account.signedIn("2", "B", null))
        val g = AccountScope.storageName("cards", Account.GUEST)
        assertEquals(3, setOf(a, b, g).size)
        assertEquals("cards_guest", g)
    }

    @Test fun recordGrowsStreakAndXp() {
        val p = Progress().record(20, monday).record(10, monday.plusDays(1))
        assertEquals(2, p.streak)
        assertEquals(30, p.totalXp)
        assertEquals(30, p.weeklyXp)
        assertEquals(2, p.streakOn(monday.plusDays(1)))
    }

    @Test fun sameDayKeepsStreak() {
        val p = Progress().record(5, monday).record(5, monday)
        assertEquals(1, p.streak)
        assertEquals(10, p.totalXp)
    }

    @Test fun missedDayResetsStreak() {
        val p = Progress().record(5, monday).record(5, monday.plusDays(3))
        assertEquals(1, p.streak)
        assertEquals(0, Progress().record(5, monday).streakOn(monday.plusDays(3)))
    }

    @Test fun weeklyXpRestartsInNewWeek() {
        val p = Progress().record(40, monday).record(10, monday.plusDays(7))
        assertEquals(10, p.weeklyXp)
        assertEquals(50, p.totalXp)
        assertEquals(0, Progress().record(40, monday).weeklyXpOn(monday.plusDays(7)))
        assertNotEquals(0, Progress().record(40, monday).weeklyXpOn(monday.plusDays(6)))
    }

    @Test fun negativeXpIsIgnored() {
        assertEquals(0, Progress().record(-5, monday).totalXp)
    }
}
