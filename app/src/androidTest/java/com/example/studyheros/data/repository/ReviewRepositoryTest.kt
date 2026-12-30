package com.example.studyheros.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.local.AccountStorage
import com.example.studyheros.data.local.CardStore
import com.example.studyheros.domain.AccountScope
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
