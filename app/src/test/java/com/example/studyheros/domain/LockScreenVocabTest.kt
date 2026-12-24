package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import kotlin.random.Random

class LockScreenVocabTest {
    private val today = LocalDate.of(2026, 12, 24)
    private fun word(id: Int, w: String = "w$id") = VocabEntry(id, w, "n", "", "nghĩa $id")
    private val words = (0 until 10).map { word(it) }

    @Test fun uu_tien_tu_den_han_on() {
        val progress = (0 until 10).associateWith { SpacedRepetition.Schedule(1, today.plusDays(3)) } +
            (7 to SpacedRepetition.Schedule(1, today.minusDays(1)))
        repeat(20) { assertEquals(7, LockScreenVocab.next(words, progress, today, rnd = Random(it))!!.id) }
    }

    @Test fun khong_lap_lai_tu_vua_hien() {
        val progress = mapOf(3 to SpacedRepetition.Schedule(1, today))
        repeat(20) { assertNotEquals(3, LockScreenVocab.next(words, progress, today, lastId = 3, rnd = Random(it))!!.id) }
    }

    @Test fun da_thuoc_het_van_co_tu() {
        val progress = words.associate { it.id to SpacedRepetition.Schedule(4, today, mastered = true) }
        repeat(20) { assertNotEquals(5, LockScreenVocab.next(words, progress, today, lastId = 5, rnd = Random(it))!!.id) }
    }

    @Test fun bo_tu_rong_tra_null() {
        assertNull(LockScreenVocab.next(emptyList(), emptyMap(), today))
    }

    @Test fun mot_tu_duy_nhat_van_hien() {
        assertEquals(0, LockScreenVocab.next(listOf(word(0)), emptyMap(), today, lastId = 0)!!.id)
    }

    @Test fun tieu_de_co_phien_am_va_tu_loai() {
        assertEquals("abandon /əˈbændən/ (v)", LockScreenVocab.title(VocabEntry(1, "abandon", "v", "/əˈbændən/", "bỏ rơi")))
        assertEquals("hello", LockScreenVocab.title(VocabEntry(1, "hello", "", "", "xin chào")))
    }

    @Test fun nhan_va_chuan_hoa_chu_ky() {
        assertEquals("15 phút", LockScreenVocab.label(15))
        assertEquals("3 giờ", LockScreenVocab.label(180))
        assertEquals(30, LockScreenVocab.normalize(25))
        assertEquals(15, LockScreenVocab.normalize(1))
        assertEquals(180, LockScreenVocab.normalize(1000))
    }
}
