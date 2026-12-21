package com.example.englishstudyapp.domain

import com.example.englishstudyapp.data.ContentRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrillTest {
    private val pool = ContentRepository.chunks(ContentRepository.allQuestions().first())

    @Test fun everyPhraseMakesAWellFormedRun() {
        ContentRepository.allChunks().forEach { c ->
            val run = Drill.build(listOf(c), ContentRepository.allChunks().filter { it.topicId == c.topicId })
            val choices = run.filterIsInstance<Exercise.Choose>()
            assertEquals(c.text, listOf(Pick.MEANING, Pick.LISTEN, Pick.PHRASE), choices.map { it.pick }.filter { it != Pick.WORD })
            choices.forEach { assertTrue(c.text, it.answer in it.options && it.options.distinct().size == 3) }
            val order = run.filterIsInstance<Exercise.Order>().single()
            assertTrue(c.text, order.tiles.toList().containsAll(order.answer))
            assertNotEquals(c.text, order.answer, order.tiles)
        }
    }

    @Test fun threePhrasesSkipTheWordGap() {
        val run = Drill.build(pool.take(3), pool)
        assertTrue(run.filterIsInstance<Exercise.Choose>().none { it.pick == Pick.WORD })
        assertEquals(3, run.filterIsInstance<Exercise.Match>().single().pairs.distinct().size.coerceAtMost(3))
        assertEquals(2, run.filterIsInstance<Exercise.Order>().size)
        assertTrue(run.last() is Exercise.Write)
    }

    @Test fun missedExerciseComesBackOnce() {
        val run = Drill.build(pool.take(1), pool)
        val i = run.indexOfFirst { it is Exercise.Choose }
        val once = Drill.withRetry(run, i)
        assertEquals(run.size + 1, once.size)
        assertEquals(once.size, Drill.withRetry(once, once.lastIndex).size)
        assertEquals(run, Drill.withRetry(run, 0))
    }

    @Test fun ownSentenceNeedsPhraseAndFourWords() {
        val c = pool.first()
        assertEquals(c, Drill.ownSentence("My town has ${c.text}", listOf(c)))
        assertNull(Drill.ownSentence(c.text, listOf(c)))
        assertNull(Drill.ownSentence("My town is very big", listOf(c)))
    }
}
