package com.example.studyheros.domain

import com.example.studyheros.data.local.LessonSessionCodec
import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kết quả từng cụm trong bài học (AC-20 tới AC-22, AC-24). */
class LessonRecallTest {
    private val first = Chunk("a", "t", "take a break", "nghỉ", "I take a break every hour.")
    private val second = Chunk("b", "t", "give up", "bỏ cuộc", "Never give up now.")
    private val start = SentenceBuildState(listOf(first, second))

    /** Chạm đúng theo thứ tự câu; trả về trạng thái cuối và kết quả xấu nhất thu được. */
    private fun solve(from: SentenceBuildState, hint: Boolean = false, earlier: Recall? = null): Pair<SentenceBuildState, Recall?> {
        var st = from
        var got = earlier
        for (i in from.words.indices) {
            val before = st
            st = st.tap(i)
            st.recallAfter(before, hint)?.let { got = Recall.worst(got, it) }
        }
        return st to got
    }

    // AC-20
    @Test fun tra_loi_sai_la_sai_du_co_goi_y_hay_khong() {
        assertEquals(Recall.FORGOT, Recall.of(false, false))
        assertEquals(Recall.FORGOT, Recall.of(false, true))
    }

    // AC-20
    @Test fun dung_co_goi_y_la_chua_chac_dung_khong_goi_y_la_nho() {
        assertEquals(Recall.SHAKY, Recall.of(true, true))
        assertEquals(Recall.REMEMBERED, Recall.of(true, false))
    }

    // AC-22
    @Test fun lan_dau_thi_lay_chinh_ket_qua_do() {
        for (r in Recall.values()) assertEquals(r, Recall.worst(null, r))
    }

    // AC-22
    @Test fun lay_ket_qua_xau_nhat_khong_phu_thuoc_thu_tu() {
        val order = listOf(Recall.REMEMBERED, Recall.SHAKY, Recall.FORGOT)
        for (i in order.indices) for (j in order.indices) {
            assertEquals(order[maxOf(i, j)], Recall.worst(order[i], order[j]))
        }
    }

    // AC-22
    @Test fun tra_loi_dung_sau_khi_sai_van_la_sai_va_tu_khac_khong_doi() {
        val run = LessonRun().answered("a", Recall.REMEMBERED).answered("b", Recall.REMEMBERED)
            .answered("a", Recall.FORGOT).answered("a", Recall.REMEMBERED)
        assertEquals(mapOf("a" to Recall.FORGOT, "b" to Recall.REMEMBERED), run.recalls)
    }

    // AC-22
    @Test fun bo_qua_truot_choi_lai_va_luyen_noi_khong_mat_ket_qua() {
        val run = LessonRun().answered("a", Recall.FORGOT).answered("b", Recall.SHAKY)
        val expected = mapOf("a" to Recall.FORGOT, "b" to Recall.SHAKY)
        assertEquals(expected, run.skip(0).recalls)
        assertEquals(expected, run.finishGame(0, false, 0).recalls)
        assertEquals(expected, run.finishGame(0, true, 100).finishGame(0, true, 100).recalls)
        assertEquals(expected, run.finishGame(1, true, 100).skip(1).recalls)
        assertEquals(expected, run.finishSpeaking(10).recalls)
    }

    // AC-21
    @Test fun ghep_dung_cau_khong_loi_la_nho() {
        val (st, got) = solve(start)
        assertTrue(st.solved)
        assertEquals(Recall.REMEMBERED, got)
    }

    // AC-21
    @Test fun ghep_dung_cau_co_dung_goi_y_la_chua_chac() {
        assertEquals(Recall.SHAKY, solve(start, hint = true).second)
    }

    // AC-21
    @Test fun mot_lan_cham_sai_chua_bi_tinh_loi_nen_van_la_nho() {
        val wrong = start.tap(3)
        assertNull(wrong.recallAfter(start, false))
        assertEquals(Recall.REMEMBERED, solve(wrong).second)
    }

    // AC-21
    @Test fun hai_lan_cham_sai_thi_chua_chac() {
        val once = start.tap(3)
        val twice = once.tap(3)
        assertEquals(Recall.SHAKY, twice.recallAfter(once, false))
        assertEquals(Recall.SHAKY, solve(twice, earlier = Recall.SHAKY).second)
    }

    // AC-21
    @Test fun cham_sai_bao_nhieu_lan_cung_khong_bao_gio_la_sai() {
        var st = start
        repeat(12) {
            val before = st
            st = st.tap(3)
            assertNotEquals(Recall.FORGOT, st.recallAfter(before, false))
            assertNotEquals(Recall.FORGOT, st.recallAfter(before, true))
        }
    }

    // AC-21: lỗi được tính ở lần chạm sai thứ hai, lúc đó đang ghép câu thứ hai
    @Test fun loi_bi_tinh_o_cau_nao_thi_cum_cau_do_chua_chac() {
        val (done, firstGot) = solve(start.tap(3))
        assertEquals(Recall.REMEMBERED, firstGot)
        val next = done.next()
        val wrong = next.tap(2) // câu "Never give up now.": từ đầu phải là Never
        assertEquals(Recall.SHAKY, wrong.recallAfter(next, false))
    }

    // AC-24
    @Test fun ket_qua_tung_tu_luu_va_doc_lai_duoc() {
        val r = mapOf("a" to Recall.REMEMBERED, "b" to Recall.SHAKY, "work-3" to Recall.FORGOT)
        assertEquals(r, LessonSessionCodec.decodeRecalls(LessonSessionCodec.encodeRecalls(r)))
    }

    // AC-24
    @Test fun map_rong_luu_va_doc_lai_van_rong() {
        assertEquals(emptyMap<String, Recall>(), LessonSessionCodec.decodeRecalls(LessonSessionCodec.encodeRecalls(emptyMap())))
    }

    // AC-24
    @Test fun khong_co_hoac_chuoi_hong_thi_map_rong() {
        for (s in listOf(null, "", "   ", "not json", "{")) {
            assertEquals("chuỗi $s", emptyMap<String, Recall>(), LessonSessionCodec.decodeRecalls(s))
        }
    }
}
