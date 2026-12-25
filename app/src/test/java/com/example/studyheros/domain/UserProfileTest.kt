package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class UserProfileTest {
    private val acc = Account.signedIn("u1", "  Trường Sơn  ", "son@example.com", "https://x/y.png")

    @Test fun newProfileIsAlwaysLearnerWithAllowedKeysOnly() {
        val p = UserProfile.newProfile(acc, "TS", 5L)
        assertEquals("learner", p["role"])
        assertEquals("Trường Sơn", p["displayName"])
        // các khoá phải nằm trong danh sách hasOnly của firestore.rules
        val allowed = setOf("displayName", "email", "photoUrl", "role", "createdAt", "lastLoginAt", "streak", "bestStreak", "totalXp", "weeklyXp", "weekId", "lastStudy", "updatedAt")
        assertEquals(emptySet<String>(), p.keys - allowed)
    }

    @Test fun loginUpdateNeverTouchesRole() {
        assertFalse("role" in UserProfile.loginUpdate(acc, "TS", 6L))
    }

    @Test fun longNameIsCutToRuleLimit() {
        val long = Account.signedIn("u1", "x".repeat(80), null)
        assertEquals(UserProfile.MAX_NAME, (UserProfile.newProfile(long, "TS", 1L)["displayName"] as String).length)
    }

    @Test fun unknownRoleFallsBackToLearner() {
        assertEquals(Role.ADMIN, Role.of("admin"))
        assertEquals(Role.LEARNER, Role.of("superuser"))
        assertEquals(Role.LEARNER, Role.of(null))
    }
}
