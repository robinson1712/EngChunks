package com.example.studyheros.data.remote

import com.example.studyheros.domain.AiUsage
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mã AC trong file này là của việc 103. */
class AiUsageDocsTest {
    private val day = LocalDate.of(2026, 5, 10)

    private fun doc(day: Any? = "2026-05-10", used: Any? = 5L): Map<String, Any?> = mapOf("day" to day, "used" to used)

    // AC-16, AC-21
    @Test fun mapHasExactlyDayAndUsed() =
        assertEquals(setOf("day", "used"), AiUsageDocs.toMap(AiUsage(day, 5)).keys)

    // AC-16
    @Test fun dayIsWrittenAsIsoString() =
        assertEquals("2026-05-10", AiUsageDocs.toMap(AiUsage(day, 5))["day"])

    // AC-16: tháng và ngày một chữ số phải có số 0 đứng trước
    @Test fun dayIsZeroPadded() =
        assertEquals("2027-01-01", AiUsageDocs.toMap(AiUsage(LocalDate.of(2027, 1, 1), 1))["day"])

    // AC-16: used là số nguyên (Int hay Long đều là integer trên Firestore), không phải chuỗi hay số lẻ
    @Test fun usedIsWrittenAsAnInteger() {
        val used = AiUsageDocs.toMap(AiUsage(day, 30))["used"]
        assertTrue("used = $used", used is Int || used is Long)
        assertEquals(30L, (used as Number).toLong())
    }

    // AC-1: số từ Firestore về là Long
    @Test fun longFromFirestoreIsRead() =
        assertEquals(AiUsage(day, 5), AiUsageDocs.usage(doc(used = 5L)))

    // AC-3
    @Test fun thirtyUsedIsRead() =
        assertEquals(AiUsage(day, 30), AiUsageDocs.usage(doc(used = 30L)))

    // AC-4: ghi rồi đọc lại (qua Long như Firestore trả về) giữ nguyên
    @Test fun roundTripThroughFirestoreTypesKeepsTheCount() {
        for (used in listOf(1, 29, 30)) {
            val stored = AiUsageDocs.toMap(AiUsage(day, used))
                .mapValues { (_, v) -> if (v is Int) v.toLong() else v }
            assertEquals(AiUsage(day, used), AiUsageDocs.usage(stored))
        }
    }

    // AC-2: chưa có bộ đếm
    @Test fun missingDocumentIsNull() = assertNull(AiUsageDocs.usage(null))

    // AC-2
    @Test fun emptyDocumentIsNull() = assertNull(AiUsageDocs.usage(emptyMap()))

    // AC-16
    @Test fun missingDayIsNull() = assertNull(AiUsageDocs.usage(mapOf("used" to 5L)))

    // AC-16
    @Test fun missingUsedIsNull() = assertNull(AiUsageDocs.usage(mapOf("day" to "2026-05-10")))

    // AC-16
    @Test fun nullDayIsNull() = assertNull(AiUsageDocs.usage(doc(day = null)))

    // AC-16
    @Test fun nullUsedIsNull() = assertNull(AiUsageDocs.usage(doc(used = null)))

    // AC-16
    @Test fun numericDayIsNull() = assertNull(AiUsageDocs.usage(doc(day = 20260510L)))

    // AC-16
    @Test fun booleanDayIsNull() = assertNull(AiUsageDocs.usage(doc(day = true)))

    // AC-16
    @Test fun stringUsedIsNull() = assertNull(AiUsageDocs.usage(doc(used = "5")))

    // AC-16: used phải là số nguyên
    @Test fun fractionalUsedIsNull() = assertNull(AiUsageDocs.usage(doc(used = 5.5)))

    // AC-16
    @Test fun booleanUsedIsNull() = assertNull(AiUsageDocs.usage(doc(used = true)))

    // AC-16
    @Test fun emptyDayIsNull() = assertNull(AiUsageDocs.usage(doc(day = "")))

    // AC-16
    @Test fun unreadableDayIsNull() = assertNull(AiUsageDocs.usage(doc(day = "hom-nay")))

    // AC-16
    @Test fun dayWithoutZeroPaddingIsNull() = assertNull(AiUsageDocs.usage(doc(day = "2027-1-1")))

    // AC-16
    @Test fun dayInDayMonthYearOrderIsNull() = assertNull(AiUsageDocs.usage(doc(day = "10-05-2026")))

    // AC-16
    @Test fun impossibleMonthIsNull() = assertNull(AiUsageDocs.usage(doc(day = "2027-99-99")))

    // AC-16: 2027 không nhuận
    @Test fun februaryTwentyNinthInACommonYearIsNull() = assertNull(AiUsageDocs.usage(doc(day = "2027-02-29")))

    // AC-16
    @Test fun aprilThirtyFirstIsNull() = assertNull(AiUsageDocs.usage(doc(day = "2027-04-31")))

    // AC-16: 2028 nhuận
    @Test fun februaryTwentyNinthInALeapYearIsRead() =
        assertEquals(AiUsage(LocalDate.of(2028, 2, 29), 5), AiUsageDocs.usage(doc(day = "2028-02-29")))

    // AC-2
    @Test fun firstDayOfTheYearIsRead() =
        assertEquals(AiUsage(LocalDate.of(2027, 1, 1), 5), AiUsageDocs.usage(doc(day = "2027-01-01")))

    // AC-2
    @Test fun lastDayOfTheYearIsRead() =
        assertEquals(AiUsage(LocalDate.of(2026, 12, 31), 5), AiUsageDocs.usage(doc(day = "2026-12-31")))
}
