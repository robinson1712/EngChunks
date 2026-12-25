package com.example.studyheros.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionStoreTest {
    @Test fun readsQuestionOfSavedLesson() {
        assertEquals("w-1", SessionStore.questionId("Match|w-1|w1,w2"))
        assertEquals("h-2", SessionStore.questionId("Chunks|h-2|"))
    }

    @Test fun nothingSavedOrBrokenGivesNull() {
        assertNull(SessionStore.questionId(null))
        assertNull(SessionStore.questionId("junk"))
        assertNull(SessionStore.questionId("Match||w1"))
    }
}
