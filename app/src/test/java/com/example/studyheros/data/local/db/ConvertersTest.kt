package com.example.studyheros.data.local.db

import com.example.studyheros.domain.model.LessonStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {
    private val converters = Converters()

    // việc 99, AC-9
    @Test fun allThreeStatusesAreReadUnchanged() {
        assertEquals(LessonStatus.DRAFT, converters.toStatus("DRAFT"))
        assertEquals(LessonStatus.PUBLISHED, converters.toStatus("PUBLISHED"))
        assertEquals(LessonStatus.HIDDEN, converters.toStatus("HIDDEN"))
    }

    // việc 99, AC-9: mọi giá trị khác, kể cả rỗng hoặc sai hoa thường
    @Test fun anyOtherValueIsReadAsDraft() {
        for (v in listOf("", " ", "LIVE", "published", "Hidden", "PUBLISHED ", " HIDDEN")) {
            assertEquals("'$v'", LessonStatus.DRAFT, converters.toStatus(v))
        }
    }

    // việc 99, AC-9: ghi rồi đọc lại không đổi trạng thái
    @Test fun aWrittenStatusIsReadBackUnchanged() {
        for (s in LessonStatus.values()) {
            assertEquals(s, converters.toStatus(converters.fromStatus(s)))
        }
    }
}
