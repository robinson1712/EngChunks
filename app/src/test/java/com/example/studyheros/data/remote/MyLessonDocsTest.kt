package com.example.studyheros.data.remote

import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MyLessonDocsTest {
    private val a = 0x60000001
    private val b = 0x60000002

    private val sample = MyLesson(
        "l1",
        "Đồ ăn \"nhanh\"",
        listOf(
            VocabEntry(b, "hot dog", "xúc xích", example = "I eat a hot dog.", exampleVi = "Tôi ăn xúc xích."),
            VocabEntry(a, "it's fine", "ổn"),
        ),
        1_798_761_600_000,
    )

    // Firestore trả mọi số nguyên về dạng Long
    private fun asStored(v: Any?): Any? = when (v) {
        is Int -> v.toLong()
        is Map<*, *> -> v.entries.associate { it.key as String to asStored(it.value) }
        is List<*> -> v.map(::asStored)
        else -> v
    }

    @Suppress("UNCHECKED_CAST")
    private fun stored(l: MyLesson) = asStored(MyLessonDocs.toMap(l)) as Map<String, Any?>

    private fun wordMap(id: Long, word: String = "w$id", meaning: String = "n$id") =
        mapOf<String, Any?>("id" to id, "word" to word, "meaning" to meaning, "example" to "", "exampleVi" to "")

    private fun doc(vararg words: Any?) = mapOf<String, Any?>("title" to "Bài", "words" to words.toList(), "updatedAt" to 3L)

    // ---- ghi ----

    // việc 102, AC-1
    @Test fun ten_bo_suu_tap_va_truong_tu() {
        assertEquals("lessons", MyLessonDocs.COLLECTION)
        assertEquals("words", MyLessonDocs.WORDS)
    }

    // việc 102, AC-1
    @Test fun tai_lieu_co_dung_ba_truong() {
        val m = MyLessonDocs.toMap(sample)
        assertEquals(setOf("title", "words", "updatedAt"), m.keys)
        assertEquals("Đồ ăn \"nhanh\"", m["title"])
        assertEquals(1_798_761_600_000, (m["updatedAt"] as Number).toLong())
    }

    // việc 102, AC-1
    @Test fun moi_tu_co_du_5_khoa_dung_thu_tu_da_nhap() {
        val words = MyLessonDocs.words(sample)
        assertEquals(2, words.size)
        words.forEach { assertEquals(setOf("id", "word", "meaning", "example", "exampleVi"), it.keys) }
        assertEquals(listOf(b.toLong(), a.toLong()), words.map { (it["id"] as Number).toLong() })
        assertEquals(listOf("hot dog", "it's fine"), words.map { it["word"] })
        assertEquals(listOf("xúc xích", "ổn"), words.map { it["meaning"] })
        assertEquals(listOf("I eat a hot dog.", ""), words.map { it["example"] })
        assertEquals(listOf("Tôi ăn xúc xích.", ""), words.map { it["exampleVi"] })
    }

    // việc 102, AC-1
    @Test fun truong_words_trong_tai_lieu_giong_ham_words() {
        assertEquals(asStored(MyLessonDocs.words(sample)), asStored(MyLessonDocs.toMap(sample)["words"]))
    }

    // ---- đi và về ----

    // việc 102, AC-1, AC-2
    @Test fun di_va_ve_qua_firestore_giu_ten_tu_cau_thu_tu_id() {
        assertEquals(sample, MyLessonDocs.lesson("l1", stored(sample)))
    }

    // việc 102, AC-2
    @Test fun id_bai_lay_tu_ten_tai_lieu() {
        assertEquals("khac", MyLessonDocs.lesson("khac", stored(sample))?.id)
    }

    // việc 102, AC-2
    @Test fun id_tu_la_Long_o_bien_cua_Int_van_doc_dung() {
        val got = MyLessonDocs.lesson("l1", doc(wordMap(0x60000000L), wordMap(0x7FFFFFFFL)))
        assertEquals(listOf(0x60000000, Int.MAX_VALUE), got?.words?.map { it.id })
    }

    // ---- tài liệu hỏng ----

    // việc 102, AC-6
    @Test fun tai_lieu_rong_thi_bo_qua() {
        assertNull(MyLessonDocs.lesson("l1", emptyMap()))
    }

    // việc 102, AC-6
    @Test fun thieu_ten_hoac_thieu_danh_sach_tu_thi_bo_qua() {
        assertNull(MyLessonDocs.lesson("l1", stored(sample) - "title"))
        assertNull(MyLessonDocs.lesson("l1", stored(sample) - "words"))
    }

    // việc 102, AC-6
    @Test fun ten_hoac_danh_sach_tu_sai_kieu_thi_bo_qua_khong_crash() {
        for (bad in listOf<Any?>(null, 5L, true, listOf("x"))) {
            assertNull("title = $bad", MyLessonDocs.lesson("l1", stored(sample) + ("title" to bad)))
        }
        for (bad in listOf<Any?>(null, "abc", 5L, mapOf("id" to 1L))) {
            assertNull("words = $bad", MyLessonDocs.lesson("l1", stored(sample) + ("words" to bad)))
        }
    }

    // việc 102, AC-6
    @Test fun tu_thieu_id_tu_hoac_nghia_thi_bo_tu_do_giu_cac_tu_khac() {
        val got = MyLessonDocs.lesson(
            "l1",
            doc(wordMap(1L), wordMap(2L) - "id", wordMap(3L) - "word", wordMap(4L) - "meaning", wordMap(5L)),
        )
        assertEquals(listOf(1, 5), got?.words?.map { it.id })
        assertEquals("Bài", got?.title)
    }

    // việc 102, AC-6
    @Test fun phan_tu_khong_phai_tu_thi_bo_khong_crash() {
        val got = MyLessonDocs.lesson("l1", doc("abc", 7L, null, wordMap(1L)))
        assertEquals(listOf(1), got?.words?.map { it.id })
    }

    // việc 102, AC-6
    @Test fun thieu_cau_va_nghia_cau_thi_de_trong() {
        val got = MyLessonDocs.lesson("l1", doc(wordMap(1L) - "example" - "exampleVi"))
        assertEquals("", got?.words?.single()?.example)
        assertEquals("", got?.words?.single()?.exampleVi)
    }

    // việc 102, AC-6
    @Test fun thieu_updatedAt_thi_la_0() {
        assertEquals(0L, MyLessonDocs.lesson("l1", stored(sample) - "updatedAt")?.updatedAt)
    }
}
