package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

/** Lịch ôn khi luyện thêm và luật chấm của phần gõ chữ, nối từ. */
class PracticeScheduleTest {
    private val today = LocalDate.of(2026, 12, 27)
    private val time = LocalTime.of(9, 30)
    private fun s(level: Int, next: Long, mastered: Boolean = false) = SpacedRepetition.Schedule(level, today.plusDays(next), mastered)
    private fun practice(x: SpacedRepetition.Schedule?, correct: Boolean, on: LocalDate = today) =
        SpacedRepetition.practice(x, Recall.of(correct), on, time)
    /** Vừa sai một lần hôm nay, ở mức [level]. */
    private fun forgotten(level: Int = 0) = SpacedRepetition.Schedule(level, today, false, 1, today.atTime(time))

    @Test fun den_han_khi_ngay_on_khong_sau_hom_nay_va_chua_thuoc() {
        assertTrue(SpacedRepetition.isDue(s(1, 0), today))
        assertTrue(SpacedRepetition.isDue(s(1, -10), today))
        assertFalse(SpacedRepetition.isDue(s(1, 1), today))
        assertFalse(SpacedRepetition.isDue(s(3, -10, true), today))
    }

    // AC-8 (việc 88): từ mới nhớ thì mức 0, mai ôn
    @Test fun the_moi_nho_o_muc_0_mai_on() {
        assertEquals(s(0, 1), practice(null, true))
    }

    // AC-8 (việc 88)
    @Test fun the_moi_chua_nho_muc_0_on_ngay_hom_nay() {
        assertEquals(forgotten(), practice(null, false))
    }

    // AC-9 (việc 88)
    @Test fun den_han_nho_len_mot_muc() {
        assertEquals(s(1, 3), practice(s(0, 0), true))
        assertEquals(s(2, 7), practice(s(1, 0), true))
        assertEquals(s(3, 14), practice(s(2, 0), true))
    }

    // AC-9 (việc 88)
    @Test fun the_tre_han_tinh_lich_tu_hom_nay() {
        assertEquals(s(2, 7), practice(s(1, -20), true))
    }

    // AC-13 (việc 88): lùi một mức, mức 0 giữ 0
    @Test fun den_han_chua_nho_lui_mot_muc() {
        for ((level, after) in listOf(0 to 0, 1 to 0, 2 to 1, 3 to 2)) {
            assertEquals(forgotten(after), practice(s(level, 0), false))
        }
    }

    // AC-10, AC-18 (việc 88)
    @Test fun con_nho_tra_loi_dung_giu_muc_va_hen_lai_tu_hom_nay() {
        // mức 2 hẹn +4 (bắt đầu 4 - 7 = -3): hẹn lại 0 + 7
        assertEquals(s(2, 7).copy(since = today.minusDays(3)), practice(s(2, 4), true))
        // "Đã thuộc" nhớ lần cuối 5 ngày trước: vẫn thuộc, đếm lại 60 ngày
        val r = practice(practice(s(3, -5), true, today.minusDays(5)), true)
        assertTrue(r.mastered)
        assertEquals(today.plusDays(60), r.dueOn)
    }

    // AC-13 (việc 88): mức 2 về mức 1
    @Test fun con_nho_chua_nho_lui_mot_muc_on_ngay_hom_nay() {
        assertEquals(forgotten(1), practice(s(2, 4), false))
    }

    // AC-17 (việc 88): lượt gặp lại trong cùng một phiên tính theo drill
    @Test fun chua_nho_roi_nho_trong_cung_phien_van_can_on_hom_nay() {
        // thẻ mới giữ mức 0; mức 2 sai thì về mức 1
        for ((start, level) in listOf(null to 0, s(2, 0) to 1)) {
            assertEquals(forgotten(level), SpacedRepetition.drill(practice(start, false), Recall.REMEMBERED, today, time))
        }
    }

    // AC-8, AC-9, AC-18 (việc 88)
    @Test fun the_di_tu_moi_den_da_thuoc_theo_dung_ngay() {
        var x = practice(null, true)
        assertEquals(s(0, 1), x)
        // ngày 1: 1+3=4; ngày 4: 4+7=11; ngày 11: 11+14=25
        for ((day, level, next) in listOf(Triple(1L, 1, 4L), Triple(4L, 2, 11L), Triple(11L, 3, 25L))) {
            val on = today.plusDays(day)
            assertFalse(SpacedRepetition.isDue(x, on.minusDays(1)))
            assertTrue(SpacedRepetition.isDue(x, on))
            x = practice(x, true, on)
            assertEquals(s(level, next), x)
        }
        assertFalse(SpacedRepetition.isDue(x, today.plusDays(24)))
        x = practice(x, true, today.plusDays(25))
        assertTrue(x.mastered)
        assertEquals(today.plusDays(85), x.dueOn) // 25 + 60
    }

    // AC-1, AC-19 (việc 88)
    @Test fun app_goi_y_tron_the_cua_bo_voi_tu_vung_theo_muc_nho_tang_dan() {
        val words = listOf(
            VocabEntry(1, "w1", "nghĩa 1"), VocabEntry(2, "w2", "nghĩa 2"),
            VocabEntry(100, "card-80", "nghĩa"), VocabEntry(101, "card-41", "nghĩa"),
        )
        // w1 0,79; w2 0,26; card-80 0,80; card-41 0,41
        val schedules = mapOf(1 to s(3, -1), 2 to s(0, -5), 100 to s(0, 0), 101 to s(0, -3))
        val q = ReviewPlan.smart(words, schedules, today)
        assertEquals(listOf("w2", "card-41", "w1", "card-80"), q.map { it.text })
    }

    private fun entry(word: String, meaning: String = "nghĩa", id: Int = 0) = VocabEntry(id, word, meaning)

    @Test fun go_chu_bo_qua_hoa_thuong_dau_phu_va_dau_cau() {
        assertTrue(Vocab.isCorrect("APPLE", entry("apple")))
        assertTrue(Vocab.isCorrect("cafe", entry("café")))
        assertTrue(Vocab.isCorrect("how are you", entry("How are you?")))
    }

    @Test fun go_sai_chu_thi_sai() {
        assertFalse(Vocab.isCorrect("appel", entry("apple")))
    }

    @Test fun mat_truoc_cua_the_cung_mat_sau_cung_dung() {
        val big = entry("big", "to lớn", 1)
        assertTrue(Vocab.isCorrect("Large", big, listOf(entry("large", "to lớn", 2))))
    }

    @Test fun mat_truoc_chi_co_ky_hieu_go_y_nguyen_la_dung() {
        assertTrue(Vocab.isCorrect("?!", entry("?!")))
        assertTrue(Vocab.isCorrect("+", entry("+")))
    }

    @Test fun mat_truoc_ky_hieu_go_ky_hieu_khac_la_sai() {
        assertFalse(Vocab.isCorrect("-", entry("+")))
        assertFalse(Vocab.isCorrect("!?", entry("?!")))
    }

    @Test fun o_trong_khong_bao_gio_dung() {
        for (input in listOf("", "   ")) {
            assertFalse(Vocab.isCorrect(input, entry("apple")))
            assertFalse(Vocab.isCorrect(input, entry("?!")))
        }
    }

    @Test fun chu_d_gach_khong_coi_la_d() {
        assertFalse(Vocab.isCorrect("di", entry("đi", "go")))
        assertTrue(Vocab.isCorrect("ĐI", entry("đi", "go")))
    }

    @Test fun noi_tu_moi_vong_toi_da_5_cap_va_moi_tu_dung_mot_lan() {
        val words = (1..12).map { entry("w$it", "m$it", it) }
        val rounds = Vocab.rounds(words, 5)
        assertTrue(rounds.all { it.size in 1..5 })
        assertEquals(words, rounds.flatten().sortedBy { it.id })
    }
}
