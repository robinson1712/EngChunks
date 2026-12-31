package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Kết quả gõ chữ quy ra Recall để xếp lịch ôn. */
class TypingRecallTest {
    // AC-17
    @Test fun chua_tra_loi_thi_khong_ghi_gi() {
        assertNull(TypingResult.WAITING.recall(hintUsed = false))
        assertNull(TypingResult.WAITING.recall(hintUsed = true))
    }

    // AC-17
    @Test fun go_dung_khong_goi_y_la_nho() {
        assertEquals(Recall.REMEMBERED, TypingResult.RIGHT.recall(hintUsed = false))
    }

    // AC-17
    @Test fun go_dung_co_goi_y_la_chua_chac() {
        assertEquals(Recall.SHAKY, TypingResult.RIGHT.recall(hintUsed = true))
    }

    // AC-17
    @Test fun go_sai_la_sai_du_co_goi_y_hay_khong() {
        assertEquals(Recall.FORGOT, TypingResult.WRONG.recall(hintUsed = false))
        assertEquals(Recall.FORGOT, TypingResult.WRONG.recall(hintUsed = true))
    }

    // AC-17
    @Test fun hien_dap_an_la_sai_du_co_goi_y_hay_khong() {
        assertEquals(Recall.FORGOT, TypingResult.REVEALED.recall(hintUsed = false))
        assertEquals(Recall.FORGOT, TypingResult.REVEALED.recall(hintUsed = true))
    }
}
