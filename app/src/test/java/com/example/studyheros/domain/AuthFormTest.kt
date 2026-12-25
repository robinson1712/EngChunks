package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthFormTest {
    @Test fun emailFormat() {
        assertEquals("Nhập email", AuthForm.emailError(" "))
        assertEquals("Email không đúng định dạng (ví dụ: ban@gmail.com)", AuthForm.emailError("ban@gmail"))
        assertEquals("Email không đúng định dạng (ví dụ: ban@gmail.com)", AuthForm.emailError("ban gmail.com"))
        assertNull(AuthForm.emailError(" son.nguyen+1@gm.uit.edu.vn "))
    }

    @Test fun signInNeedsEmailAndPassword() {
        assertFalse(AuthForm.signIn("a@b.co", "").ok)
        assertTrue(AuthForm.signIn("a@b.co", "x").ok) // đăng nhập không kiểm tra độ dài, để Firebase báo sai mật khẩu
    }

    @Test fun registerChecksEveryField() {
        val e = AuthForm.register("", "a@b", "123", "124")
        assertEquals("Nhập tên hiển thị", e.name)
        assertEquals("Email không đúng định dạng (ví dụ: ban@gmail.com)", e.email)
        assertEquals("Mật khẩu cần ít nhất 6 ký tự", e.password)
        assertEquals("Mật khẩu nhập lại không khớp", e.confirm)
        assertEquals("Mật khẩu không được chỉ có khoảng trắng", AuthForm.register("Sơn", "a@b.co", "      ", "      ").password)
        assertTrue(AuthForm.register("Sơn", "a@b.co", "123456", "123456").ok)
    }

    @Test fun firebaseCodesHaveVietnameseMessages() {
        assertEquals("Email hoặc mật khẩu không đúng.", AuthForm.message("ERROR_INVALID_CREDENTIAL"))
        assertEquals("Email hoặc mật khẩu không đúng.", AuthForm.message("ERROR_WRONG_PASSWORD"))
        assertTrue(AuthForm.message("ERROR_EMAIL_ALREADY_IN_USE").startsWith("Email này đã được đăng ký"))
        assertTrue(AuthForm.message("ERROR_XYZ").contains("ERROR_XYZ"))
    }
}
