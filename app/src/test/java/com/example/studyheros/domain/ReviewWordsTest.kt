package com.example.studyheros.domain

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** Từ nào được hỏi trong Ôn tập, Chọn từ và màn hình khoá (AC-26, AC-30 của việc 88, AC-7 của việc 90). */
class ReviewWordsTest {
    private val today = LocalDate.of(2026, 12, 20)
    private val time = LocalTime.of(9, 30)
    private val due = SpacedRepetition.Schedule(1, today)

    private val chunkWord = VocabEntry(VocabIds.ofChunk("c1"), "take a break", "nghỉ giải lao", chunkId = "c1", topicId = "work")
    private val ownWord = VocabEntry(VocabIds.newOwn(), "abandon", "từ bỏ")
    private val words = listOf(chunkWord, ownWord)

    // việc 90, AC-7
    @Test fun tien_do_khong_con_noi_dung_thi_khong_tinh_vao_so_can_on() {
        val hidden = VocabIds.ofChunk("c9")
        assertEquals(listOf(ownWord.id), ReviewPlan.smart(words, mapOf(ownWord.id to due, hidden to due), today).map { it.word.id })
        assertEquals(0, ReviewPlan.smart(words, mapOf(hidden to due), today).size)
        assertEquals(0, ReviewPlan.byRetention(words, mapOf(hidden to due), today).size)
    }

    // AC-26
    @Test fun hoc_xong_bai_thi_tu_nam_trong_da_hoc_va_khong_con_trong_goi_y_moi() {
        val schedules = mapOf(chunkWord.id to SpacedRepetition.learn(null, Recall.REMEMBERED, today, time))
        assertEquals(listOf(chunkWord.id), ReviewPlan.byRetention(words, schedules, today).map { it.word.id })
        assertEquals(listOf(ownWord.id), ReviewPlan.suggestNew(words, schedules.keys, 7, 10).map { it.id })
    }

    // AC-30
    @Test fun cham_o_tu_ban_chon_thi_so_can_on_giam() {
        val before = mapOf(ownWord.id to due, chunkWord.id to due)
        assertEquals(2, ReviewPlan.smart(words, before, today).size)
        val graded = SpacedRepetition.practice(due, Recall.REMEMBERED, today, time)
        assertEquals(1, ReviewPlan.smart(words, before + (ownWord.id to graded), today).size)
    }
}
