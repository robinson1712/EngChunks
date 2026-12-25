package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiFeedbackTest {
    private val chill = Chunk("a", "free", "chill out", "thư giãn", "I chill out with a book.")
    private val hang = Chunk("b", "free", "hang out with", "đi chơi với", "I hang out with my friends.")

    @Test
    fun `giữ tối đa hai lỗi và nhận xét theo đúng cụm mục tiêu`() {
        val fix = """{"wrong":"a","right":"b","why":"c"}"""
        val json = """{"natural":"I like it.","fixes":[$fix,$fix,$fix],"chunks":[{"chunk":"Chill out","used":true,"note":"Tốt"},{"chunk":"lạ","used":true,"note":"x"}],"next":"Thêm ví dụ."}"""
        val f = AiFeedback.parse(json, listOf(chill, hang))!!
        assertEquals(2, f.fixes.size)
        assertEquals(listOf("chill out", "hang out with"), f.chunks.map { it.chunk })
        assertEquals(listOf(true, false), f.chunks.map { it.used })
        assertEquals("Tốt", f.chunks[0].note)
        assertTrue(f.fromAi)
    }

    @Test
    fun `bỏ lỗi rỗng hoặc sửa giống hệt`() {
        val json = """{"natural":"Hi.","fixes":[{"wrong":"go","right":"go","why":"x"},{"wrong":"","right":"a","why":"x"},{"wrong":"I goes","right":"I go","why":"chia"}],"next":"Ok"}"""
        assertEquals(listOf("I goes"), AiFeedback.parse(json, listOf(chill))!!.fixes.map { it.wrong })
    }

    @Test
    fun `từ chối câu trả lời hỏng hoặc rỗng`() {
        assertNull(AiFeedback.parse("xin lỗi", listOf(chill)))
        assertNull(AiFeedback.parse("""{"natural":"","fixes":[],"next":""}""", listOf(chill)))
    }

    @Test
    fun `chấm trên máy nhận ra cụm đã dùng kể cả dạng chia`() {
        val f = AiFeedback.local("At weekends I usually chilled out at home and watched films with my family because it helps me relax a lot after work", listOf(chill, hang))
        assertFalse(f.fromAi)
        assertEquals(listOf(true, false), f.chunks.map { it.used })
        assertTrue(f.chunks[1].note.contains(hang.example))
        assertTrue(f.next.contains("hang out with"))
    }

    @Test
    fun `chấm trên máy nhắc nói dài hơn khi dưới 20 từ`() {
        assertTrue(AiFeedback.local("I chill out.", listOf(chill)).next.contains("3 từ"))
        assertTrue(AiFeedback.local("", listOf(chill)).next.startsWith("Hãy tự trả lời"))
    }

    @Test
    fun `prompt bọc câu trả lời và cắt bớt khi quá dài`() {
        val p = AiFeedback.prompt("Q?", "x".repeat(5000), listOf(chill))
        assertTrue(p.contains("<<<") && p.contains(">>>"))
        assertTrue(p.length < 2_300)
    }
}
