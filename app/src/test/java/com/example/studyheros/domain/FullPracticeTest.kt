package com.example.studyheros.domain

import com.example.studyheros.domain.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FullPracticeTest {
    private val iceBreaker = VocabEntry(1, "break the ice", "phá vỡ sự ngại ngùng", "A joke can break the ice.", exampleVi = "Một câu đùa giúp bớt ngại.")
    private val noSentence = VocabEntry(2, "hot dog", "bánh mì kẹp xúc xích")
    private val takeBreak = VocabEntry(3, "take a break", "nghỉ một lát", "She takes a break at noon.", exampleVi = "Cô ấy nghỉ lúc trưa.")
    private val wrongSentence = VocabEntry(4, "give up", "bỏ cuộc", "He gave up too soon.")
    private val words = listOf(iceBreaker, noSentence, takeBreak, wrongSentence)
    private val lesson = MyLesson("lesson-1", "Bài của tôi", words)

    // AC-5
    @Test fun acceptsASentenceThatContainsTheWord() {
        assertTrue(FullPractice.fits("break the ice", "A joke can break the ice."))
    }

    // cụm của chủ đề có thể khớp câu bằng biến thể, nhưng câu phải còn chữ ngoài cụm
    @Test fun aChunkMayFitThroughItsVariant() {
        fun chunk(example: String, vararg variants: String) = Chunk("w1", "work", "take a break", "nghỉ", example, variants = variants.toList())
        assertTrue(FullPractice.fits(chunk("He took a break.", "took a break")))
        assertFalse(FullPractice.fits(chunk("He took a break.")))
        assertFalse(FullPractice.fits(chunk("Took a break.", "took a break")))
    }

    // AC-5
    @Test fun rejectsASentenceWithoutTheWord() {
        assertFalse(FullPractice.fits("hot dog", "I like noodles."))
        assertFalse(FullPractice.fits("give up", "He gave up too soon."))
    }

    // AC-5
    @Test fun rejectsAnEmptySentence() {
        assertFalse(FullPractice.fits("dog", ""))
        assertFalse(FullPractice.fits("dog", "   "))
    }

    // AC-5
    @Test fun rejectsASentenceThatIsOnlyTheWord() {
        assertFalse(FullPractice.fits("break the ice", "break the ice"))
        assertFalse(FullPractice.fits("break the ice", "Break the ice!"))
        assertFalse(FullPractice.fits("take a break", "Takes a break."))
    }

    // AC-5, AC-6: che hết mọi chỗ có từ mà không còn chữ nào thì không dùng được
    @Test fun rejectsASentenceThatOnlyRepeatsTheWord() {
        assertFalse(FullPractice.fits("tea", "Tea, tea, tea!"))
    }

    // AC-6
    @Test fun acceptsARepeatedWordWhenOtherTextRemains() {
        assertTrue(FullPractice.fits("tea", "Tea is hot and tea is good."))
    }

    // AC-5: từ nằm lọt trong từ khác không tính
    @Test fun doesNotCountAWordHiddenInsideAnotherWord() {
        assertFalse(FullPractice.fits("cat", "Pick a category."))
        assertTrue(FullPractice.fits("cat", "My cat is in that category."))
    }

    // AC-5
    @Test fun ignoresLetterCase() {
        assertTrue(FullPractice.fits("English", "I speak english."))
        assertTrue(FullPractice.fits("hot dog", "HOT DOG stands are everywhere."))
    }

    // AC-5
    @Test fun acceptsTheLeadingVerbConjugatedAsInTopics() {
        assertTrue(FullPractice.fits("take a break", "He takes a break every hour."))
        assertTrue(FullPractice.fits("take a break", "We are taking a break now."))
    }

    // AC-6
    @Test fun acceptsHyphenApostropheAndSymbolWords() {
        assertTrue(FullPractice.fits("well-known", "She is a well-known singer."))
        assertTrue(FullPractice.fits("o'clock", "It is five o'clock now."))
        assertTrue(FullPractice.fits("C++", "I write C++ at work."))
        assertTrue(FullPractice.fits("C++", "My favourite language is C++"))
    }

    // AC-6
    @Test fun doesNotReadASymbolWordAsItsLettersOnly() {
        assertFalse(FullPractice.fits("C++", "I got a C in maths."))
    }

    // AC-9, AC-10
    @Test fun splitsWordsIntoReadyAndMissingKeepingTheirOrder() {
        assertEquals(listOf(iceBreaker, takeBreak), FullPractice.ready(words))
        assertEquals(listOf(noSentence, wrongSentence), FullPractice.missing(words))
    }

    // AC-9, AC-12
    @Test fun anEmptyLessonHasNothingReadyOrMissing() {
        assertEquals(emptyList<VocabEntry>(), FullPractice.ready(emptyList()))
        assertEquals(emptyList<VocabEntry>(), FullPractice.missing(emptyList()))
    }

    // AC-9, AC-12
    @Test fun needsAtLeastThreeWords() {
        assertEquals(3, FullPractice.MIN_WORDS)
    }

    // AC-18
    @Test fun readsTheLessonIdBackFromItsQuestionId() {
        val id = "3f2b9c1e-7a44-4d0b-9e51-0c6f2a8d1b77"
        assertEquals(id, FullPractice.lessonId(FullPractice.questionId(id)))
        assertEquals("lesson-1", FullPractice.lessonId(FullPractice.questionId("lesson-1")))
    }

    // AC-18
    @Test fun aTopicQuestionIsNotAnOwnLesson() {
        assertNull(FullPractice.lessonId("w-1"))
    }

    // AC-9, AC-13, AC-16
    @Test fun turnsTheLessonIntoAQuestionOfReadyWordsOnly() {
        val q = FullPractice.question(lesson)
        assertEquals(FullPractice.questionId("lesson-1"), q.id)
        assertEquals("Bài của tôi", q.text)
        assertEquals(listOf("1", "3"), q.chunkIds)
    }

    // AC-9, AC-13
    @Test fun chunksFollowTheQuestionOrderAndKeepTheSentenceMeaning() {
        val chunks = FullPractice.chunks(lesson)
        assertEquals(FullPractice.question(lesson).chunkIds, chunks.map { it.id })
        assertEquals(listOf("break the ice", "take a break"), chunks.map { it.text })
        assertEquals(listOf("phá vỡ sự ngại ngùng", "nghỉ một lát"), chunks.map { it.meaning })
        assertEquals(listOf("A joke can break the ice.", "She takes a break at noon."), chunks.map { it.example })
        assertEquals(listOf("Một câu đùa giúp bớt ngại.", "Cô ấy nghỉ lúc trưa."), chunks.map { it.exampleVi })
    }

    // AC-13: chưa có nghĩa câu vẫn chơi được
    @Test fun keepsAWordWhoseSentenceHasNoTranslation() {
        val l = MyLesson("l", "t", listOf(VocabEntry(9, "hot dog", "xúc xích", "I eat a hot dog.")))
        assertEquals(listOf("9"), FullPractice.question(l).chunkIds)
    }

    // AC-9
    @Test fun aLessonWithoutSentencesHasNoChunks() {
        val l = MyLesson("l", "t", listOf(noSentence, wrongSentence))
        assertTrue(FullPractice.question(l).chunkIds.isEmpty())
        assertTrue(FullPractice.chunks(l).isEmpty())
    }

    // Các test AC-19: lượt dở đang chọn hai từ 1 và 3
    private val before = FullPractice.chunks(lesson)
    private val selected = listOf("1", "3")

    private fun after(vararg changed: VocabEntry) = FullPractice.chunks(MyLesson("lesson-1", "Bài của tôi", changed.toList()))

    // AC-19
    @Test fun keepsTheRunWhenNothingChanged() {
        assertTrue(FullPractice.keeps(selected, before, after(*words.toTypedArray())))
    }

    // AC-19
    @Test fun keepsTheRunWhenOnlyOtherWordsChanged() {
        val added = VocabEntry(5, "walk the dog", "dắt chó", "I walk the dog.")
        assertTrue(FullPractice.keeps(selected, before, after(iceBreaker, takeBreak, added)))
        assertTrue(FullPractice.keeps(listOf("1"), before, after(iceBreaker, takeBreak.copy(meaning = "giải lao"))))
    }

    // AC-19
    @Test fun keepsTheRunWhenWordsAreReordered() {
        assertTrue(FullPractice.keeps(selected, before, after(takeBreak, iceBreaker)))
    }

    // AC-19
    @Test fun dropsTheRunWhenASelectedWordIsDeleted() {
        assertFalse(FullPractice.keeps(selected, before, after(iceBreaker, noSentence)))
    }

    // AC-19
    @Test fun dropsTheRunWhenTheLessonBecomesEmpty() {
        assertFalse(FullPractice.keeps(selected, before, emptyList()))
    }

    // AC-19
    @Test fun dropsTheRunWhenASelectedWordChangesItsText() {
        assertFalse(FullPractice.keeps(selected, before, after(iceBreaker.copy(word = "break"), takeBreak)))
    }

    // AC-19
    @Test fun dropsTheRunWhenASelectedWordChangesItsMeaning() {
        assertFalse(FullPractice.keeps(selected, before, after(iceBreaker.copy(meaning = "làm quen"), takeBreak)))
    }

    // AC-19
    @Test fun dropsTheRunWhenASelectedWordChangesItsSentence() {
        assertFalse(FullPractice.keeps(selected, before, after(iceBreaker.copy(example = "Games break the ice."), takeBreak)))
    }

    // AC-19
    @Test fun dropsTheRunWhenASelectedWordChangesItsSentenceMeaning() {
        assertFalse(FullPractice.keeps(selected, before, after(iceBreaker.copy(exampleVi = "Khác."), takeBreak)))
    }
}
