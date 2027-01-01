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

    // việc 99, AC-4: đăng nhập lại của tài khoản tên rỗng, không email, không ảnh cũng không ghi role
    @Test fun loginUpdateOfABareAccountHasNoRoleKey() {
        val bare = Account.signedIn("u1", "", null)
        assertFalse("role" in UserProfile.loginUpdate(bare, "TS", 6L))
    }

    // việc 99, AC-4
    @Test fun newProfileOfABareAccountIsStillLearner() {
        val bare = Account.signedIn("u1", "", null)
        assertEquals("learner", UserProfile.newProfile(bare, "TS", 1L)["role"])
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

    // việc 99, AC-5: sai hoa thường, thừa khoảng trắng, rỗng, sai kiểu đều là Người học
    @Test fun onlyTheExactAdminStringIsAdmin() {
        for (v in listOf<Any?>("Admin", "ADMIN", "aDmIn", " admin", "admin ", "", "administrator", 1, true, listOf("admin"))) {
            assertEquals("'$v'", Role.LEARNER, Role.of(v))
        }
        assertEquals(Role.LEARNER, Role.of("learner"))
    }

    // việc 99, AC-1: chữ hiện ở dòng Vai trò
    @Test fun roleLabelsAreTheOnesShownInTheProfile() {
        assertEquals("Người học", Role.LEARNER.label)
        assertEquals("Quản trị viên", Role.ADMIN.label)
    }
}
