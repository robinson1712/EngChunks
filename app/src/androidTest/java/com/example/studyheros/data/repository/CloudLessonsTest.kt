package com.example.studyheros.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.data.remote.MyLessonDocs
import com.example.studyheros.data.remote.await
import com.example.studyheros.domain.MyLesson
import com.example.studyheros.domain.VocabEntry
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cần Firestore Emulator với rules mở ở máy tính, cổng 8080, và `adb reverse tcp:8080 tcp:8080`; không nối được thì bỏ qua. Không dùng
 * 10.0.2.2 vì từ Android 17 app phải xin quyền mới vào được mạng nội bộ.
 */
@RunWith(AndroidJUnit4::class)
class CloudLessonsTest {
    /** Một "máy": FirebaseApp riêng nên bộ nhớ đệm và kết nối riêng. */
    private class Machine(val app: FirebaseApp, val store: FirebaseFirestore, uid: String) {
        val errors = CopyOnWriteArrayList<Throwable>()
        val ref = store.collection("users").document(uid).collection(MyLessonDocs.COLLECTION)
        val shelf = CloudLessons(ref) { e, _ -> errors.add(e) }

        /** Chờ tới khi danh sách máy này thấy thoả [ok]. */
        suspend fun see(ok: (List<MyLesson>) -> Boolean): List<MyLesson> = shelf.observe().first { ok(it) }

        /** Chờ máy chủ nhận (hoặc từ chối) mọi lệnh ghi đang đợi. */
        suspend fun sync() {
            store.waitForPendingWrites().await()
        }

        suspend fun offline() {
            store.disableNetwork().await()
        }

        suspend fun online() {
            store.enableNetwork().await()
        }

        /** Hỏi thẳng máy chủ, không qua bộ nhớ đệm. */
        suspend fun onServer(id: String) = ref.document(id).get(Source.SERVER).await().exists()
    }

    private val uid = "test-" + UUID.randomUUID()
    private val machines = mutableListOf<Machine>()

    private fun machine(): Machine {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val options = FirebaseOptions.Builder()
            .setProjectId("demo-engchunks")
            .setApplicationId("1:1:android:1")
            .setApiKey("fake")
            .build()
        val app = FirebaseApp.initializeApp(context, options, "m-" + UUID.randomUUID())
        val store = FirebaseFirestore.getInstance(app)
        store.useEmulator("127.0.0.1", 8080)
        return Machine(app, store, uid).also { machines.add(it) }
    }

    @Before fun requireEmulator() {
        val running = runCatching { Socket().use { it.connect(InetSocketAddress("127.0.0.1", 8080), 1000) } }.isSuccess
        assumeTrue("Firestore Emulator không chạy", running)
    }

    @After fun close() {
        runBlocking {
            machines.forEach { m ->
                runCatching { withTimeout(10_000) { m.store.terminate().await() } }
                runCatching { m.app.delete() }
            }
        }
    }

    private fun test(block: suspend CoroutineScope.() -> Unit): Unit = runBlocking { withTimeout(60_000) { block() } }

    private fun word(id: Int, text: String = "w$id", example: String = "", exampleVi: String = "") =
        VocabEntry(id, text, "nghĩa $id", example = example, exampleVi = exampleVi)

    private fun lesson(id: String, vararg words: VocabEntry, title: String = "Bài $id", at: Long = 1) =
        MyLesson(id, title, words.toList(), at)

    private fun List<MyLesson>.of(id: String) = firstOrNull { it.id == id }

    private val original = lesson(
        "l1",
        word(0x60000009, "hot dog", "I eat a hot dog.", "Tôi ăn xúc xích."),
        word(0x60000001, "it's \"fine\""),
        word(0x60000005, "táo"),
        title = "Đồ ăn",
        at = 1_798_761_600_000,
    )

    // việc 102, AC-1, AC-2
    @Test fun may_A_luu_thi_may_B_thay_dung_bai_tu_thu_tu_va_id() = test {
        val a = machine()
        val b = machine()
        a.shelf.put(original)
        assertEquals(listOf(original), b.see { it.isNotEmpty() })
        assertTrue(a.errors.isEmpty() && b.errors.isEmpty())
    }

    // việc 102, AC-7
    @Test fun mat_mang_luu_thi_may_do_thay_ngay_co_mang_lai_thi_tu_gui() = test {
        val a = machine()
        val b = machine()
        a.offline()
        a.shelf.put(original)
        assertEquals(listOf(original), a.shelf.local())
        assertFalse(b.onServer("l1"))
        a.online()
        assertEquals(listOf(original), b.see { it.isNotEmpty() })
    }

    // việc 102, AC-5, AC-7
    @Test fun mat_mang_xoa_thi_may_do_het_ngay_co_mang_lai_thi_may_kia_mat() = test {
        val a = machine()
        val b = machine()
        a.shelf.put(original)
        a.sync()
        b.see { it.of("l1") != null }
        a.offline()
        a.shelf.remove("l1")
        assertTrue(a.shelf.local().isEmpty())
        assertTrue(b.onServer("l1"))
        a.online()
        a.sync()
        assertFalse(b.onServer("l1"))
        b.see { it.of("l1") == null }
    }

    // việc 102, AC-10
    @Test fun may_B_ghi_de_ca_bai_thi_may_A_thay_ban_cua_B() = test {
        val a = machine()
        val b = machine()
        a.shelf.put(original)
        a.sync()
        b.see { it.of("l1") != null }
        val edited = lesson("l1", word(0x60000001, "fine"), title = "Bản của B", at = original.updatedAt + 1)
        b.shelf.put(edited)
        assertEquals(listOf(edited), a.see { it.of("l1")?.title == "Bản của B" })
    }

    // việc 102, AC-10
    @Test fun ban_toi_may_chu_sau_thang_ca_bai_khong_tron_tu() = test {
        val a = machine()
        val b = machine()
        a.shelf.put(original)
        a.sync()
        b.see { it.of("l1") != null }
        val fromA = lesson("l1", word(0x60000001, "của A"), title = "A", at = 10)
        val fromB = lesson("l1", word(0x60000002, "của B"), title = "B", at = 20)
        a.offline()
        a.shelf.put(fromA) // sửa trước nhưng tới máy chủ sau
        b.shelf.put(fromB)
        b.sync()
        a.online()
        a.sync()
        assertEquals(listOf(fromA), b.see { it.of("l1")?.title == "A" })
    }

    // việc 102, AC-10
    @Test fun hai_may_sua_hai_bai_khac_nhau_thi_giu_ca_hai() = test {
        val a = machine()
        val b = machine()
        val first = lesson("l1", word(1))
        val second = lesson("l2", word(2))
        a.offline()
        a.shelf.put(first)
        b.shelf.put(second)
        b.sync()
        a.online()
        a.sync()
        val c = machine()
        assertEquals(listOf(first, second), c.see { it.size == 2 }.sortedBy { it.id })
    }

    // việc 102, AC-5
    @Test fun may_A_xoa_thi_may_B_mat_dung_bai_do() = test {
        val a = machine()
        val b = machine()
        a.shelf.put(lesson("l1", word(1)))
        a.shelf.put(lesson("l2", word(2)))
        a.sync()
        b.see { it.size == 2 }
        a.shelf.remove("l1")
        assertEquals(listOf("l2"), b.see { it.of("l1") == null }.map { it.id })
    }

    // việc 102, AC-22
    @Test fun them_cau_chi_doi_tu_giu_ten_va_updatedAt() = test {
        val a = machine()
        val b = machine()
        a.shelf.put(lesson("l1", word(1), title = "Giữ", at = 5))
        a.sync()
        a.shelf.putWords(lesson("l1", word(1, example = "Câu mới."), title = "Không được ghi", at = 99))
        a.sync()
        assertEquals(
            listOf(lesson("l1", word(1, example = "Câu mới."), title = "Giữ", at = 5)),
            b.see { it.of("l1")?.words?.single()?.example == "Câu mới." },
        )
    }

    // việc 102, AC-22
    @Test fun may_B_ghi_cau_vao_bai_may_A_da_xoa_thi_khong_dung_lai_bai() = test {
        val a = machine()
        val b = machine()
        a.shelf.put(lesson("l1", word(1)))
        a.sync()
        b.see { it.of("l1") != null }
        b.offline()
        a.shelf.remove("l1")
        a.sync()
        b.shelf.putWords(lesson("l1", word(1, example = "Câu mới.")))
        b.online()
        b.sync()
        assertFalse(a.onServer("l1"))
        b.see { it.of("l1") == null }
    }

    // việc 102, AC-22
    @Test fun ghi_cau_vao_bai_khong_co_thi_khong_tao_bai() = test {
        val a = machine()
        a.shelf.putWords(lesson("khong-co", word(1, example = "Câu.")))
        a.sync()
        assertFalse(a.onServer("khong-co"))
    }

    // việc 102, AC-9
    @Test fun may_moi_phat_lan_dau_la_danh_sach_day_du_khong_phai_rong() = test {
        val a = machine()
        val first = lesson("l1", word(1))
        val second = lesson("l2", word(2))
        a.shelf.put(first)
        a.shelf.put(second)
        a.sync()
        val fresh = machine()
        assertEquals(listOf(first, second), fresh.shelf.observe().first().sortedBy { it.id })
    }

    // việc 102, AC-9: chưa có bài thật thì vẫn phát danh sách rỗng, không treo
    @Test fun tai_khoan_chua_co_bai_thi_phat_danh_sach_rong() = test {
        val a = machine()
        assertEquals(emptyList<MyLesson>(), a.shelf.observe().first())
    }

    // việc 102, AC-6
    @Test fun tai_lieu_hong_tren_may_chu_thi_bo_qua_bai_do() = test {
        val a = machine()
        a.ref.document("hong").set(mapOf("title" to "Thiếu danh sách từ", "updatedAt" to 1L)).await()
        a.shelf.put(lesson("l1", word(1)))
        a.sync()
        val b = machine()
        assertEquals(listOf("l1"), b.see { it.isNotEmpty() }.map { it.id })
    }
}
