package com.example.studyheros.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.ScheduleStore
import com.example.studyheros.data.local.db.AppDatabase
import com.example.studyheros.data.local.db.VocabProgressEntity
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.ForgettingCurve
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.SpacedRepetition
import com.example.studyheros.domain.VocabEntry
import com.example.studyheros.domain.VocabIds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

/** Ôn tập trên database thật của app: mỗi từ một lịch dù học ở đâu (việc 88), lịch nằm ở vocab_progress (việc 90). */
@RunWith(AndroidJUnit4::class)
class ReviewRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val schedules by lazy { ScheduleStore(context) }
    private val review by lazy { ReviewRepository(context) }
    private val dao by lazy { AppDatabase.get(context).user() }
    private val today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))

    // chỉ chạy với khách: tài khoản đăng nhập sẽ đồng bộ dữ liệu test lên máy chủ
    @Before fun guestOnly() = runBlocking<Unit> {
        assumeTrue(AccountStorage.owner(context) == AccountScope.GUEST_SUFFIX)
        clear()
    }

    // dữ liệu của khách vốn bị xoá mỗi lần mở app
    @After fun cleanUp() = runBlocking<Unit> { if (AccountStorage.owner(context) == AccountScope.GUEST_SUFFIX) clear() }

    private suspend fun clear() {
        dao.clearVocabProgress(AccountScope.GUEST_SUFFIX)
        dao.clearVocabPicks(AccountScope.GUEST_SUFFIX)
    }

    private fun at(level: Int, date: LocalDate) = SpacedRepetition.Schedule(level, date)

    /** Cụm thứ [i] của các chủ đề, chưa học. */
    private suspend fun word(i: Int = 0): VocabEntry = VocabRepository.all(context)[i]

    private suspend fun save(id: Int, s: SpacedRepetition.Schedule) =
        dao.upsertVocabProgress(listOf(VocabProgressEntity(AccountScope.GUEST_SUFFIX, id, s.level, s.nextReview.toString(), s.mastered, 1)))

    private suspend fun load(w: VocabEntry) = schedules.all().getValue(w.id)
    private suspend fun due(on: LocalDate = today) = review.queue(ReviewMode.SMART, on)

    // việc 90, AC-5
    @Test fun hoc_xong_bai_thi_moi_cum_co_lich() = runBlocking<Unit> {
        val words = List(4) { word(it) }
        save(words[3].id, at(2, today.plusDays(2)))
        schedules.learn(mapOf(words[0].id to Recall.REMEMBERED, words[1].id to Recall.FORGOT, words[2].id to null, words[3].id to null), today)
        assertEquals(SpacedRepetition.initial(today), load(words[0]))
        assertEquals(1, load(words[1]).lapses)
        assertEquals(SpacedRepetition.initial(today), load(words[2]))
        assertEquals(at(2, today.plusDays(2)), load(words[3]))
        assertEquals(listOf(words[1].id), due().map { it.word.id })
    }

    @Test fun cham_tu_den_han_thi_len_muc_va_het_can_on() = runBlocking<Unit> {
        val w = word()
        save(w.id, at(1, today))
        VocabPickStore(context).toggle(w.id)
        assertEquals(1, review.dueCount(today))
        val picked = review.queue(ReviewMode.PICKED, today).single()
        val r = review.answer(picked, true, today)
        assertTrue(r.changed)
        assertTrue(r.xp > 0)
        assertEquals(at(2, today.plusDays(7)), load(w))
        assertEquals(0, review.dueCount(today))
        assertEquals(0, review.observeDueCount(today).first())
    }

    // vừa học trong bài vừa luyện Flash card thì chỉ một lịch: ngày 1, 4, 11, 25
    @Test fun hoc_bai_roi_luyen_flash_card_chi_bi_hoi_theo_mot_lich() = runBlocking<Unit> {
        val w = word()
        val day0 = today.minusDays(25)
        schedules.learn(mapOf(w.id to Recall.REMEMBERED), day0)
        schedules.answer(mapOf(w.id to Recall.REMEMBERED), day0, drill = true)
        val asked = ArrayList<Int>()
        for (n in 0..25) {
            val day = day0.plusDays(n.toLong())
            due(day).forEach { asked += n; review.answer(it, true, day) }
        }
        assertEquals(listOf(1, 4, 11, 25), asked)
        assertTrue(load(w).mastered)
    }

    @Test fun sai_ba_lan_o_flash_card_thi_muc_nho_22_phan_tram() = runBlocking<Unit> {
        val w = word()
        save(w.id, at(2, today.plusDays(5)))
        repeat(3) { schedules.answer(mapOf(w.id to Recall.FORGOT), today, drill = true) }
        assertEquals(22, ForgettingCurve.percent(load(w), today))
        assertEquals(1, review.dueCount(today))
    }

    // việc 88, AC-10, AC-12, AC-32
    @Test fun on_som_thi_doi_ngay_on_mot_lan_trong_ngay_va_khong_co_xp() = runBlocking<Unit> {
        val w = word()
        save(w.id, at(1, today.plusDays(1)))
        val item = ReviewItem(w, load(w))
        val first = review.answer(item, true, today)
        assertTrue(first.changed)
        assertEquals(0, first.xp)
        assertEquals(today.plusDays(3), load(w).nextReview)
        val written = dao.vocabProgress(AccountScope.GUEST_SUFFIX)
        assertFalse(review.answer(item, true, today).changed)
        assertEquals(written, dao.vocabProgress(AccountScope.GUEST_SUFFIX)) // không ghi lại, kể cả lúc ghi
    }

    // việc 88, AC-13, AC-17, AC-33: chấm lại bằng bản chụp cũ vẫn theo lịch mới nhất
    @Test fun tu_bi_sai_van_can_on_trong_ngay_va_chi_co_xp_mot_lan() = runBlocking<Unit> {
        val w = word()
        save(w.id, at(2, today))
        val snapshot = due().single()
        assertTrue(review.answer(snapshot, false, today).xp > 0)
        val wrong = load(w)
        assertEquals(1, wrong.level)
        assertEquals(1, wrong.lapses)
        assertEquals(1, review.dueCount(today))
        // lượt "Gặp lại lần nữa" không gỡ lần sai
        assertFalse(review.answer(snapshot, true, today, again = true).changed)
        assertEquals(wrong, load(w))
        // phiên mới thì gỡ được nhưng không có XP
        assertEquals(0, review.answer(snapshot, true, today).xp)
        assertEquals(at(1, today.plusDays(3)), load(w))
        assertEquals(0, review.dueCount(today))
    }

    // việc 88, AC-18, AC-31
    @Test fun da_thuoc_qua_60_ngay_thi_duoc_nhac_lai() = runBlocking<Unit> {
        val w = word()
        save(w.id, SpacedRepetition.Schedule(3, today.minusDays(60), mastered = true))
        assertEquals(0, review.dueCount(today.minusDays(1)))
        review.answer(due().single(), true, today)
        assertEquals(0, review.dueCount(today))
        assertEquals(100, ForgettingCurve.percent(load(w), today))
        assertEquals(1, review.dueCount(today.plusDays(60)))
    }

    // việc 90, AC-7
    @Test fun tien_do_het_noi_dung_thi_khong_hoi_nhung_van_giu() = runBlocking<Unit> {
        val gone = VocabIds.newOwn()
        save(gone, at(0, today.minusDays(3)))
        assertEquals(0, review.dueCount(today))
        assertTrue(gone in schedules.all())
    }

    // từ mới chấm ở màn hình khoá thì có lịch, mai ôn
    @Test fun tu_moi_cham_nho_thi_mai_on() = runBlocking<Unit> {
        val w = word()
        val r = review.answer(ReviewItem(w, null), true, today)
        assertTrue(r.xp > 0)
        assertEquals(SpacedRepetition.initial(today), load(w))
    }
}
