package com.example.studyheros.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Đọc đúng định dạng JSON cũ trong SharedPreferences trước khi chép sang database. */
class LegacyPrefsImportTest {
    @Test fun parsesOldCards() {
        val c = LegacyPrefsImport.parseCards("""[{"id":"chunk-w1","t":"stay focused","m":"tập trung","topic":"work","lv":2,"next":"2026-12-30","done":false}]""").single()
        assertEquals("chunk-w1", c.id)
        assertEquals("stay focused" to "tập trung", c.text to c.meaning)
        assertEquals(2, c.saved!!.schedule.level)
        assertEquals(LocalDate.parse("2026-12-30"), c.saved.schedule.nextReview)
        assertEquals(0L, c.saved.at) // việc 90, AC-20: không biết lúc ghi nên không được đè bản trên máy chủ
    }

    @Test fun parsesOldResultsWithAndWithoutScores() {
        val list = LegacyPrefsImport.parseResults(
            """[{"q":"w-1","t":"hi","u":["w2"],"g":[true,false],"xp":25,"d":"2026-12-20"},
               {"q":"w-2","t":"","u":[],"g":[],"xp":0,"d":"2026-12-21","s":[100,-1,87,0]}]""",
        )
        assertEquals(2, list.size)
        assertTrue(list[0].scores.isEmpty())
        assertEquals(listOf(100, null, 87, 0), list[1].scores)
    }

    @Test fun parsesOldVocabProgress() {
        val m = LegacyPrefsImport.parseVocab("""{"12":[1,"2026-12-27",false],"40":[3,"2026-12-25",true]}""")
        assertEquals(1, m[12]!!.level)
        assertTrue(m[40]!!.mastered)
        assertNull(m[1])
    }

    @Test fun parsesOldSavedLesson() {
        val s = LegacyPrefsImport.parseSession("Build|w-1|w1,w2,w3", true)!!
        assertEquals(com.example.studyheros.domain.LessonStep.BUILD, s.step)
        assertEquals(listOf("w1", "w2", "w3"), s.chunkIds)
        assertTrue(s.inLesson)
        assertEquals(com.example.studyheros.domain.LessonStep.CHUNKS, LegacyPrefsImport.parseSession("Chunks|w-1|", false)!!.step)
        assertNull(LegacyPrefsImport.parseSession("Match|w-1|", true))
        assertNull(LegacyPrefsImport.parseSession("junk", true))
        assertNull(LegacyPrefsImport.parseSession(null, true))
    }

    @Test fun emptyOrMissingIsEmpty() {
        assertTrue(LegacyPrefsImport.parseCards(null).isEmpty())
        assertTrue(LegacyPrefsImport.parseResults("[]").isEmpty())
        assertTrue(LegacyPrefsImport.parseVocab(null).isEmpty())
    }
}
