package com.example.studyheros.data.repository

import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MemoryLessonsTest {
    private fun word(id: Int, text: String = "w$id", example: String = "") = VocabEntry(id, text, "n$id", example = example)

    private fun lesson(id: String, vararg words: VocabEntry, title: String = "Bài $id", at: Long = 1) =
        MyLesson(id, title, words.toList(), at)

    private suspend fun LessonShelf.byId() = local().associateBy { it.id }

    // việc 102, AC-23
    @Test fun moi_mo_app_thi_rong_va_phat_ngay_danh_sach_rong() = runTest {
        val shelf = MemoryLessons()
        assertEquals(emptyList<MyLesson>(), shelf.local())
        assertEquals(emptyList<MyLesson>(), shelf.observe().first())
    }

    // việc 102, AC-23
    @Test fun tao_bai_thi_doc_thay_ngay() = runTest {
        val shelf = MemoryLessons()
        val l = lesson("l1", word(2), word(1))
        shelf.put(l)
        assertEquals(listOf(l), shelf.local())
        assertEquals(listOf(l), shelf.observe().first())
    }

    // việc 102, AC-23
    @Test fun put_cung_id_thi_thay_ca_bai_khong_nhan_doi() = runTest {
        val shelf = MemoryLessons()
        shelf.put(lesson("l1", word(1), word(2)))
        val edited = lesson("l1", word(3), title = "Mới", at = 9)
        shelf.put(edited)
        assertEquals(listOf(edited), shelf.local())
    }

    // việc 102, AC-23
    @Test fun xoa_bai_chi_xoa_dung_bai_do() = runTest {
        val shelf = MemoryLessons()
        shelf.put(lesson("l1", word(1)))
        shelf.put(lesson("l2", word(2)))
        shelf.remove("l1")
        assertEquals(listOf("l2"), shelf.local().map { it.id })
        shelf.remove("khong-co")
        assertEquals(listOf("l2"), shelf.local().map { it.id })
    }

    // việc 102, AC-22, AC-23
    @Test fun putWords_chi_doi_tu_giu_ten_va_updatedAt() = runTest {
        val shelf = MemoryLessons()
        shelf.put(lesson("l1", word(1), title = "Giữ", at = 5))
        shelf.put(lesson("l2", word(2)))
        shelf.putWords(lesson("l1", word(1, example = "Câu mới."), title = "Không được ghi", at = 99))
        assertEquals(lesson("l1", word(1, example = "Câu mới."), title = "Giữ", at = 5), shelf.byId()["l1"])
        assertEquals(lesson("l2", word(2)), shelf.byId()["l2"])
    }

    // việc 102, AC-22
    @Test fun putWords_bai_da_xoa_thi_khong_tao_lai() = runTest {
        val shelf = MemoryLessons()
        shelf.put(lesson("l1", word(1)))
        shelf.remove("l1")
        shelf.putWords(lesson("l1", word(1, example = "Câu.")))
        assertTrue(shelf.local().isEmpty())
    }

    // việc 102, AC-22
    @Test fun putWords_bai_chua_tung_co_thi_khong_tao() = runTest {
        val shelf = MemoryLessons()
        shelf.putWords(lesson("l1", word(1)))
        assertTrue(shelf.local().isEmpty())
    }

    // việc 102, AC-23: dòng chảy phát lại khi bài đổi
    @Test fun observe_phat_lai_sau_moi_lan_ghi() = runTest {
        val shelf = MemoryLessons()
        val seen = mutableListOf<List<String>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            shelf.observe().collect { list -> seen.add(list.map { it.title }) }
        }
        shelf.put(lesson("l1", word(1), title = "A"))
        shelf.put(lesson("l1", word(1), title = "B"))
        shelf.remove("l1")
        assertEquals(listOf(emptyList(), listOf("A"), listOf("B"), emptyList<String>()), seen)
    }
}
