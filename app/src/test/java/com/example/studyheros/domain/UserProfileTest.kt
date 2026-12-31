package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class UserProfileTest {
    private val acc = Account.signedIn("u1", "  Trường Sơn  ", "son@example.com", "https://x/y.png")
    private val newProfileKeys = setOf("displayName", "email", "photoUrl", "createdAt", "lastLoginAt", "updatedAt")

    // AC-7: đúng 6 trường, không thiếu không thừa
    @Test fun newProfileHasExactlyTheSixFieldsAndNoRole() {
        val p = UserProfile.newProfile(acc, "TS", 5L)
        assertEquals(newProfileKeys, p.keys)
        assertFalse("role" in p)
        assertEquals("Trường Sơn", p["displayName"])
        assertEquals("son@example.com", p["email"])
        assertEquals("https://x/y.png", p["photoUrl"])
        assertEquals("TS", p["createdAt"])
    }

    // AC-8: đăng nhập lại không đụng role trên máy chủ
    @Test fun loginUpdateNeverTouchesRole() {
        assertFalse("role" in UserProfile.loginUpdate(acc, "TS", 6L))
    }

    @Test fun longNameIsCutToRuleLimit() {
        val long = Account.signedIn("u1", "x".repeat(80), null)
        assertEquals(UserProfile.MAX_NAME, (UserProfile.newProfile(long, "TS", 1L)["displayName"] as String).length)
    }
}
