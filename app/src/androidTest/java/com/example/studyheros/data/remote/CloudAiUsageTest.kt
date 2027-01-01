package com.example.studyheros.data.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.studyheros.domain.AiUsage
import com.example.studyheros.domain.XpStreak
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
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
 * Trừ lượt bằng giao dịch thật của Firestore SDK (việc 103). Cần Firestore Emulator ở máy tính, cổng 8080, và
 * `adb reverse tcp:8080 tcp:8080`; không nối được thì bỏ qua. Emulator phải chạy bằng bản chép của firebase/firestore.rules có
 * `isOwner` luôn trả true, vì test không đăng nhập; phần ai được đọc, ghi do firebase/test/usage.rules.test.mjs kiểm.
 */
@RunWith(AndroidJUnit4::class)
class CloudAiUsageTest {
    private val uid = "test-" + UUID.randomUUID()
    private val today = LocalDate.now(XpStreak.VN)
    private val apps = mutableListOf<FirebaseApp>()

    /** Firestore của một "máy": FirebaseApp riêng nên kết nối và bộ nhớ đệm riêng. */
    private fun machine(port: Int = 8080): FirebaseFirestore {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val options = FirebaseOptions.Builder().setProjectId("demo-engchunks").setApplicationId("1:1:android:1").setApiKey("fake").build()
        val app = FirebaseApp.initializeApp(context, options, "u-" + UUID.randomUUID()).also { apps.add(it) }
        return FirebaseFirestore.getInstance(app).apply { useEmulator("127.0.0.1", port) }
    }

    private fun usage(db: FirebaseFirestore) = CloudAiUsage.of(db, uid)

    private suspend fun stored(db: FirebaseFirestore): AiUsage? =
        AiUsageDocs.usage(db.document("users/$uid/usage/ai").get(Source.SERVER).await().data)

    @Before fun requireEmulator() {
        val running = runCatching { Socket().use { it.connect(InetSocketAddress("127.0.0.1", 8080), 1000) } }.isSuccess
        assumeTrue("Firestore Emulator không chạy", running)
    }

    @After fun close() {
        runBlocking {
            apps.forEach { app ->
                runCatching { withTimeout(10_000) { FirebaseFirestore.getInstance(app).terminate().await() } }
                runCatching { app.delete() }
            }
        }
    }

    private fun test(block: suspend CoroutineScope.() -> Unit): Unit = runBlocking(Dispatchers.Default) { withTimeout(60_000) { block() } }

    // AC-2, AC-3, AC-4
    @Test fun hai_may_dung_chung_30_luot_roi_bao_het() = test {
        val a = machine()
        val b = machine()
        repeat(AiUsage.DAILY) { i -> assertTrue("lượt ${i + 1}", usage(if (i % 2 == 0) a else b).takeTurn(today)) }
        assertFalse(usage(a).takeTurn(today))
        assertFalse(usage(b).takeTurn(today))
        assertEquals(AiUsage(today, AiUsage.DAILY), stored(a))
    }

    // AC-5, AC-6
    @Test fun ba_may_tru_cung_luc_thi_luot_nao_duoc_gui_cung_duoc_dem() = test {
        val machines = List(3) { machine() }
        // nối sẵn để ba giao dịch thật sự chồng nhau
        machines.forEach { stored(it) }
        val sent = machines.map { async { usage(it).takeTurn(today) } }.awaitAll()
        assertEquals(listOf(true, true, true), sent)
        assertEquals(AiUsage(today, 3), stored(machines[0]))
    }

    // AC-11, AC-12
    @Test fun ngay_mai_bi_may_chu_tu_choi_thi_bao_khong_tru_duoc() = test {
        val db = machine()
        assertTrue(usage(db).takeTurn(today))
        assertTrue(runCatching { usage(db).takeTurn(today.plusDays(1)) }.exceptionOrNull() is IOException)
        assertEquals(AiUsage(today, 1), stored(db))
    }

    // AC-12
    @Test fun khong_toi_duoc_may_chu_thi_bao_khong_tru_duoc() = test {
        val db = machine()
        assertTrue(usage(db).takeTurn(today))
        // cổng không có ai nghe
        assertTrue(runCatching { usage(machine(port = 9)).takeTurn(today) }.exceptionOrNull() is IOException)
        assertEquals(AiUsage(today, 1), stored(db))
    }
}
