package com.example.studyheros.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.domain.AccountScope
import com.example.studyheros.domain.Recall
import com.example.studyheros.domain.Flashcard
import com.example.studyheros.domain.ReviewItem
import com.example.studyheros.domain.ReviewMode
import com.example.studyheros.domain.SpacedRepetition
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** Chấm thẻ sổ tay trên database thật của app. */
@RunWith(AndroidJUnit4::class)
class ReviewRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val store by lazy { CardStore(context) }
    private val review by lazy { ReviewRepository(context) }
    private val created = mutableListOf<String>()
    private val today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"))

    // chỉ chạy với khách: tài khoản đăng nhập sẽ đồng bộ dữ liệu test lên máy chủ
    @Before fun guestOnly() {
        assumeTrue(AccountStorage.owner(context) == AccountScope.GUEST_SUFFIX)
    }

    @After fun cleanUp() = runBlocking<Unit> { created.forEach { store.delete(it) } }

    private suspend fun add(schedule: SpacedRepetition.Schedule, topicId: String = ""): Flashcard {
        val id = "zzTest-" + UUID.randomUUID()
        return Flashcard(id, id, "nghĩa", topicId, schedule).also { created += id; store.upsert(it) }
    }

    private fun item(card: Flashcard) = ReviewItem(card, null, card.schedule)
    private suspend fun load(card: Flashcard) = store.observe().first().firstOrNull { it.id == card.id }
    private fun at(level: Int, date: LocalDate) = SpacedRepetition.Schedule(level, date)

    /** Thẻ quá hạn từ 2 năm trước: mức nhớ gần 0 nên luôn nằm đầu "App gợi ý". */
    private val overdue = at(0, today.minusYears(2))

    @Test fun the_den_han_co_trong_goi_y_va_cham_xong_thi_len_muc() = runBlocking<Unit> {
        val before = review.dueCount(today)
        val card = add(overdue)
        assertEquals(before + 1, review.dueCount(today))
        assertTrue(review.queue(ReviewMode.SMART, today).any { it.id == card.id })
        review.answer(item(card), true, today)
        assertEquals(at(1, today.plusDays(3)), load(card)!!.schedule)
        assertEquals(before, review.dueCount(today))
    }

    @Test fun cham_lai_bang_ban_chup_cu_van_theo_lich_moi_nhat() = runBlocking<Unit> {
        val snapshot = item(add(overdue))
        review.answer(snapshot, false, today)
        review.answer(snapshot, true, today)
        assertEquals(at(0, today.plusDays(1)), load(snapshot.card!!)!!.schedule)
    }

    @Test fun chi_the_den_han_co_xp() = runBlocking<Unit> {
        val card = add(overdue)
        assertTrue(review.answer(item(card), true, today) > 0)
        assertEquals(0, review.answer(item(card), true, today))
    }

    // việc 86, AC-1, AC-2, AC-23
    @Test fun the_bi_sai_van_can_on_trong_ngay_va_chi_co_xp_mot_lan() = runBlocking<Unit> {
        val before = review.dueCount(today)
        val card = add(overdue)
        assertTrue(review.answer(item(card), false, today) > 0)
        val wrong = load(card)!!.schedule
        assertEquals(1, wrong.lapses)
        assertTrue(wrong.lapsedOn(today))
        assertEquals(before + 1, review.dueCount(today))
        assertTrue(review.queue(ReviewMode.SMART, today).any { it.id == card.id })
        assertEquals(0, review.answer(item(card), true, today))
        assertEquals(at(0, today.plusDays(1)), load(card)!!.schedule)
        assertEquals(before, review.dueCount(today))
    }

    // việc 86, AC-6: nhớ ở lượt gặp lại trong cùng phiên thì chưa gỡ lần sai
    @Test fun gap_lai_trong_cung_phien_khong_go_lan_sai() = runBlocking<Unit> {
        val card = add(overdue)
        review.answer(item(card), false, today)
        val wrong = load(card)!!.schedule
        review.answer(item(card), true, today, again = true)
        assertEquals(wrong, load(card)!!.schedule)
        review.answer(item(card), false, today, again = true)
        assertEquals(2, load(card)!!.schedule.lapses)
    }

    // việc 86, AC-6, AC-21, AC-25: từ sai trong Flash card
    @Test fun tu_sai_trong_flash_card_vao_on_tap_ngay() = runBlocking<Unit> {
        val progress = VocabProgressStore(context)
        val dao = com.example.studyheros.data.local.db.AppDatabase.get(context).user()
        val known = progress.all().keys
        val words = VocabRepository.all(context).filter { it.id !in known }.take(2)
        assumeTrue(words.size == 2)
        val (once, twice) = words
        progress.review(listOf(once.id), Recall.FORGOT, today, drill = true)
        repeat(2) { progress.review(listOf(twice.id), Recall.FORGOT, today, drill = true) }
        progress.review(words.map { it.id }, Recall.REMEMBERED, today, drill = true) // nối đúng lại sau khi sai
        val shown = review.observeQueue(today).first().mapNotNull { it.vocab?.id }.filter { it == once.id || it == twice.id }
        assertEquals(listOf(twice.id, once.id), shown)
        assertEquals(2, progress.schedule(twice.id)!!.lapses)
        // trả về như chưa sai để lần chạy sau không bị ảnh hưởng: khách thì dữ liệu cũng tự xoá khi mở app
        dao.upsertVocabProgress(dao.vocabProgress(AccountStorage.owner(context)).filter { it.vocabId == once.id || it.vocabId == twice.id }
            .map { it.copy(lapses = 0, lapsedAt = null, nextReview = today.plusDays(1).toString()) })
    }

    @Test fun cham_the_da_xoa_khong_lam_the_song_lai() = runBlocking<Unit> {
        val card = add(overdue)
        store.delete(card.id)
        assertEquals(0, review.answer(item(card), true, today))
        assertNull(load(card))
    }

    /** Thẻ của bộ thẻ tự tạo (đã bỏ) nằm trong sổ tay và vẫn được nhắc ôn khi tới hạn. */
    @Test fun the_cua_bo_cu_van_o_so_tay_va_duoc_nhac_on() = runBlocking<Unit> {
        val card = add(overdue, topicId = "deck-cu")
        assertEquals(card, load(card))
        assertTrue(review.queue(ReviewMode.SMART, today).any { it.id == card.id })
    }
}
