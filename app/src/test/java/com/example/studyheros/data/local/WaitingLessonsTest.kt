package com.example.studyheros.data.local

import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaitingLessonsTest {
    private fun lesson(vararg words: VocabEntry, title: String = "Bài 1", at: Long = 1) = MyLesson("l1", title, words.toList(), at)

    private fun assertRoundTrip(l: MyLesson) = assertEquals(l, WaitingLessons.decode(WaitingLessons.encode(l)))

    // ---- key ----

    // việc 102, AC-14
    @Test fun khoa_gom_tai_khoan_va_id_bai() {
        assertEquals("my_lesson_u_a_l1", WaitingLessons.key("u_a", "l1"))
    }

    // việc 102, AC-14
    @Test fun khac_tai_khoan_hoac_khac_bai_thi_khac_khoa() {
        assertNotEquals(WaitingLessons.key("u_a", "l1"), WaitingLessons.key("u_b", "l1"))
        assertNotEquals(WaitingLessons.key("u_a", "l1"), WaitingLessons.key("u_a", "l2"))
    }

    // ---- encode / decode ----

    // việc 102, AC-12
    @Test fun giu_du_id_ten_updatedAt_va_tu_theo_thu_tu() {
        assertRoundTrip(
            lesson(
                VocabEntry(0x7FFFFFFF, "zebra", "ngựa vằn", example = "A zebra.", exampleVi = "Một con ngựa vằn."),
                VocabEntry(0x60000000, "apple", "táo"),
                at = 1_798_761_600_000,
            ),
        )
    }

    // việc 102, AC-12
    @Test fun giu_tieng_Viet_dau_nhay_gach_cheo_va_xuong_dong() {
        val tricky = "Tiếng Việt: ắặễỡự \"nháy kép\" 'nháy đơn' \\ / {[,]}\ndòng hai\tTAB"
        assertRoundTrip(
            lesson(VocabEntry(0x60000001, tricky, tricky, example = tricky, exampleVi = tricky), title = tricky),
        )
    }

    // việc 102, AC-12
    @Test fun cau_trong_van_la_cau_trong() {
        val got = WaitingLessons.decode(WaitingLessons.encode(lesson(VocabEntry(0x60000001, "one", "một"))))
        assertEquals("", got?.words?.single()?.example)
        assertEquals("", got?.words?.single()?.exampleVi)
    }

    // việc 102, AC-12
    @Test fun bai_khong_co_tu_va_updatedAt_0_van_di_va_ve() {
        assertRoundTrip(lesson(at = 0))
    }

    // việc 102, AC-18, AC-27: từ của Sổ tay cũ dài tới 200, nghĩa 500
    @Test fun tu_dai_200_nghia_500_khong_bi_cat() {
        assertRoundTrip(lesson(VocabEntry(0x60000001, "x".repeat(200), "ệ".repeat(500))))
    }

    // việc 102, AC-6, AC-12
    @Test fun json_hong_thi_null_khong_crash() {
        val cut = WaitingLessons.encode(lesson(VocabEntry(0x60000001, "one", "một"))).dropLast(1)
        for (bad in listOf("", "   ", "{", "abc", "null", cut)) {
            assertNull("json = $bad", WaitingLessons.decode(bad))
        }
    }
}
