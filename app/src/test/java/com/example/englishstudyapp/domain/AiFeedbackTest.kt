package com.example.englishstudyapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AiFeedbackTest {
    @Test fun keepsAtMostTwoFixes() {
        val fix = """{"wrong":"a","right":"b","why":"c"}"""
        val feedback = AiFeedback.parse("""{"natural":"I like it.","fixes":[$fix,$fix,$fix],"next":"Thêm ví dụ."}""")!!
        assertEquals(2, feedback.fixes.size)
        assertEquals("I like it.", feedback.natural)
    }

    @Test fun rejectsBrokenOrEmptyAnswers() {
        assertNull(AiFeedback.parse("xin lỗi"))
        assertNull(AiFeedback.parse("""{"natural":"","fixes":[],"next":""}"""))
    }
}
