package com.example.studyheros.domain

import com.example.studyheros.domain.model.LessonStatus
import com.example.studyheros.domain.model.Question
import com.example.studyheros.domain.model.Topic
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminFilterTest {
    private val topics = listOf(Topic("free", "Thời gian rảnh", "🎧", 1), Topic("home", "Quê quán", "🏡", 2)).associateBy { it.id }
    private val ids = listOf("a", "b", "c", "d", "e")
    private val q1 = Question("q1", "free", "What do you do in your free time?", ids)
    private val q2 = Question("q2", "free", "Do you like music?", ids, status = LessonStatus.DRAFT)
    private val q3 = Question("q3", "home", "Where are you from?", ids, status = LessonStatus.HIDDEN)
    private val all = listOf(q1, q2, q3)

    @Test fun searchByQuestionOrTopicName() {
        assertEquals(listOf(q2), AdminFilter.apply(all, topics, " MUSIC ", null, null))
        assertEquals(listOf(q3), AdminFilter.apply(all, topics, "quê", null, null))
    }

    @Test fun filterByStatusAndTopic() {
        assertEquals(listOf(q2), AdminFilter.apply(all, topics, "", LessonStatus.DRAFT, null))
        assertEquals(listOf(q1, q2), AdminFilter.apply(all, topics, "", null, "free"))
        assertEquals(emptyList<Question>(), AdminFilter.apply(all, topics, "", LessonStatus.HIDDEN, "free"))
    }

    @Test fun countsPerStatus() {
        assertEquals(mapOf(LessonStatus.DRAFT to 1, LessonStatus.PUBLISHED to 1, LessonStatus.HIDDEN to 1), AdminFilter.counts(all))
    }
}
