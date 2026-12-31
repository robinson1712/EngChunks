package com.example.studyheros.domain

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Câu chuyện nhiều ngày (AC-36 tới AC-43). Ngày 0 = ngày học. */
class StudyStoryTest {
    private val d0 = LocalDate.of(2026, 12, 1)
    private val time = LocalTime.of(9, 30)
    private fun day(n: Int) = d0.plusDays(n.toLong())

    private fun asked(s: SpacedRepetition.Schedule, n: Int) = SpacedRepetition.isDue(s, day(n))

    private fun review(s: SpacedRepetition.Schedule, n: Int, r: Recall = Recall.REMEMBERED) = SpacedRepetition.practice(s, r, day(n), time)

    /** Luyện ở Flash card trong ngày học. */
    private fun flashCard(s: SpacedRepetition.Schedule, r: Recall) = SpacedRepetition.drill(s, r, d0, time)

    private fun learned() = SpacedRepetition.learn(null, Recall.REMEMBERED, d0, time)

    /** Chạy từ ngày [from] tới [to], ngày nào bị hỏi thì ôn và nhớ. Trả về các ngày bị hỏi. */
    private fun run(start: SpacedRepetition.Schedule, from: Int, to: Int): Pair<List<Int>, SpacedRepetition.Schedule> {
        var w = start
        val days = mutableListOf<Int>()
        for (n in from..to) {
            if (asked(w, n)) {
                days += n
                w = review(w, n)
                assertFalse("ngày $n vẫn bị hỏi sau khi ôn", asked(w, n))
            }
        }
        return days to w
    }

    // AC-36: 0+1=1, 1+3=4, 4+7=11, 11+14=25, 25+60=85, 85+60=145
    @Test fun hoc_dung_het_va_luyen_flash_card_cung_ngay_chi_bi_hoi_1_4_11_25_85() {
        val start = flashCard(learned(), Recall.REMEMBERED)
        assertEquals(SpacedRepetition.Schedule(0, day(1)), start)
        assertFalse(asked(start, 0))
        val (days, _) = run(start, 1, 144)
        assertEquals(listOf(1, 4, 11, 25, 85), days)
    }

    // AC-37: tự ôn ngày 1 thì mức 1, hẹn 1+3=4
    @Test fun tu_on_ngay_1_thi_khong_bi_hoi_lai_va_lan_sau_la_ngay_4() {
        val w = review(learned(), 1)
        assertFalse(asked(w, 1))
        val (days, _) = run(w, 2, 4)
        assertEquals(listOf(4), days)
    }

    // AC-38: ôn ngày 1 hẹn 4; tự ôn ngày 2 hẹn 2+3=5
    @Test fun tu_on_som_ngay_2_thi_ngay_4_khong_hoi_ngay_5_hoi() {
        var w = review(learned(), 1)
        assertEquals(day(4), w.nextReview)
        w = review(w, 2)
        assertFalse(asked(w, 3))
        assertFalse(asked(w, 4))
        assertTrue(asked(w, 5))
    }

    // AC-39, AC-11: lên mức ở ngày 1, 4, 11, 25
    @Test fun tu_on_moi_ngay_thi_khong_bi_hoi_them_va_da_thuoc_ngay_25() {
        var w = learned()
        val ups = mutableListOf<Int>()
        for (n in 1..25) {
            val before = w
            w = review(w, n)
            val after = w
            assertFalse("ngày $n", asked(w, n))
            if (after.level > before.level || (after.mastered && !before.mastered)) ups += n
            if (n < 25) assertFalse("ngày $n", after.mastered)
        }
        assertEquals(listOf(1, 4, 11, 25), ups)
        assertTrue(w.mastered)
    }

    // AC-40: mức 3 hẹn ngày 0; nhầm thì mức 2, nhớ thì hẹn 7; 7 lên mức 3 hẹn 21; 21 thì "Đã thuộc"
    @Test fun muc_3_noi_nham_mot_lan_roi_nho_cung_ngay_thi_hoi_ngay_7_va_21() {
        var w = flashCard(SpacedRepetition.Schedule(3, d0), Recall.FORGOT)
        assertEquals(SpacedRepetition.Schedule(2, d0, false, 1, d0.atTime(time)), w)
        w = review(w, 0)
        assertEquals(SpacedRepetition.Schedule(2, day(7)), w)
        val (days, end) = run(w, 1, 21)
        assertEquals(listOf(7, 21), days)
        assertTrue(end.mastered)
    }

    // AC-40: nhầm hai lần: mức 0, 2 lần sai; nhớ ngày 0 còn 1, nhớ ngày 1 mới hết
    @Test fun nham_hai_lan_lien_thi_ve_muc_dau_va_phai_nho_hai_lan() {
        var w = flashCard(flashCard(SpacedRepetition.Schedule(3, d0), Recall.FORGOT), Recall.FORGOT)
        assertEquals(0, w.level)
        assertEquals(2, w.lapses)
        w = review(w, 0)
        assertEquals(1, w.lapses)
        w = review(w, 0)
        assertEquals(1, w.lapses)
        assertTrue(asked(w, 1))
        w = review(w, 1)
        assertEquals(0, w.lapses)
        assertEquals(0, w.level)
    }

    // AC-41
    @Test fun da_thuoc_ngay_25_bi_sai_ngay_85_thi_den_han_ngay_o_muc_3() {
        val (days, mastered) = run(learned(), 1, 25)
        assertEquals(listOf(1, 4, 11, 25), days)
        assertTrue(mastered.mastered)
        assertTrue(asked(mastered, 85))
        val w = review(mastered, 85, Recall.FORGOT)
        assertEquals(SpacedRepetition.Schedule(3, day(85), false, 1, day(85).atTime(time)), w)
        assertTrue(asked(w, 85))
    }

    // AC-42, AC-22
    @Test fun bai_4_tu_sai_mot_tu_o_tro_noi_thi_chi_tu_do_den_han_ngay() {
        val ids = listOf("a", "b", "c", "d")
        var run = ids.fold(LessonRun()) { r, id -> r.answered(id, Recall.REMEMBERED) }
        run = run.answered("b", Recall.FORGOT).finishGame(0, false, 80)
        run = ids.fold(run) { r, id -> r.answered(id, Recall.REMEMBERED) }
        val words = ids.associateWith { SpacedRepetition.learn(null, run.recalls[it], d0, time) }
        assertEquals(SpacedRepetition.Schedule(0, d0, false, 1, d0.atTime(time)), words.getValue("b"))
        assertTrue(asked(words.getValue("b"), 0))
        for (id in listOf("a", "c", "d")) {
            assertEquals(SpacedRepetition.Schedule(0, day(1)), words.getValue(id))
            assertFalse(asked(words.getValue(id), 0))
        }
    }

    // AC-43: ngày 1 đến hạn, học lại đúng thì mức 1, hẹn 4
    @Test fun hoc_lai_ca_bai_dung_ngay_den_han_thi_len_muc_va_khong_con_bi_doi_on() {
        val start = learned()
        assertTrue(asked(start, 1))
        val w = SpacedRepetition.learn(start, Recall.REMEMBERED, day(1), time)
        assertEquals(SpacedRepetition.Schedule(1, day(4)), w)
        assertFalse(asked(w, 1))
    }
}
