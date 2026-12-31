package com.example.studyheros.data.local.db

import com.example.studyheros.domain.model.LessonStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    // AC-10
    @Test fun publishedAndHiddenAreReadUnchanged() {
        assertEquals(LessonStatus.PUBLISHED, converters.toStatus("PUBLISHED"))
        assertEquals(LessonStatus.HIDDEN, converters.toStatus("HIDDEN"))
    }

    // AC-10
    @Test fun theOldDraftValueIsReadAsHidden() {
        assertEquals(LessonStatus.HIDDEN, converters.toStatus("DRAFT"))
    }

    // AC-10: mọi giá trị khác, kể cả rỗng hoặc sai hoa thường
    @Test fun anyOtherValueIsReadAsHidden() {
        for (v in listOf("", "LIVE", "published", "PUBLISHED ")) {
            assertEquals("'$v'", LessonStatus.HIDDEN, converters.toStatus(v))
        }
    }

    // AC-10: ghi rồi đọc lại không đổi trạng thái
    @Test fun aWrittenStatusIsReadBackUnchanged() {
        for (s in listOf(LessonStatus.PUBLISHED, LessonStatus.HIDDEN)) {
            assertEquals(s, converters.toStatus(converters.fromStatus(s)))
        }
    }
}
