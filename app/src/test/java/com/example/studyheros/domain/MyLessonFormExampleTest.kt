package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyLessonFormExampleTest {
    private fun row(word: String = "tea", example: String = "", exampleVi: String = "", id: Int = 1) =
        MyLessonForm.Row(id, word, "nghĩa $word", example, exampleVi)

    private fun validate(vararg rows: MyLessonForm.Row) = MyLessonForm.validate("Bài 1", rows.toList())

    private fun assertExampleError(word: String, example: String) {
        val errors = validate(row(word, example))
        assertNotNull("$word | $example", errors.rows[1]?.example)
        assertEquals(false, errors.ok)
    }

    private fun assertSaves(word: String, example: String, exampleVi: String = "") {
        val errors = validate(row(word, example, exampleVi))
        assertTrue("$word | $example | $errors", errors.ok)
    }

    // AC-1
    @Test fun savesWithBothSentenceFieldsEmpty() {
        assertSaves("tea", "")
    }

    // AC-1
    @Test fun savesASentenceWithOrWithoutItsMeaning() {
        assertSaves("tea", "I like tea.")
        assertSaves("tea", "I like tea.", "Tôi thích trà.")
    }

    // AC-5
    @Test fun rejectsASentenceWithoutTheWord() {
        assertExampleError("give up", "He gave up too soon.")
        assertExampleError("cat", "Pick a category.")
    }

    // AC-5
    @Test fun rejectsASentenceThatIsOnlyTheWord() {
        assertExampleError("break the ice", "Break the ice.")
    }

    // AC-5
    @Test fun acceptsAnotherCaseAndAConjugatedVerb() {
        assertSaves("Tea", "I like tea.")
        assertSaves("take a break", "He takes a break.")
        assertSaves("take a break", "We are taking a break.")
    }

    // AC-6
    @Test fun acceptsHyphenApostropheAndSymbolWords() {
        assertSaves("well-known", "He is well-known here.")
        assertSaves("o'clock", "It is one o'clock.")
        assertSaves("C++", "I love C++ a lot.")
    }

    // AC-5: đúng giới hạn
    @Test fun acceptsASentenceOfExactlyTwoHundredCharacters() {
        val example = "I like tea " + "x".repeat(189)
        assertEquals(200, example.length)
        assertSaves("tea", example)
    }

    // AC-5: quá giới hạn 1
    @Test fun rejectsASentenceOfTwoHundredAndOneCharacters() {
        val example = "I like tea " + "x".repeat(190)
        assertEquals(201, example.length)
        assertExampleError("tea", example)
    }

    // AC-5
    @Test fun acceptsASentenceMeaningOfExactlyTwoHundredCharacters() {
        assertSaves("tea", "I like tea.", "a".repeat(200))
    }

    // AC-5
    @Test fun rejectsASentenceMeaningOfTwoHundredAndOneCharacters() {
        val errors = validate(row(example = "I like tea.", exampleVi = "a".repeat(201)))
        assertNotNull(errors.rows[1]?.exampleVi)
        assertNull(errors.rows[1]?.example)
        assertEquals(false, errors.ok)
    }

    // AC-5
    @Test fun aSentenceMeaningWithoutASentenceIsAnErrorOnTheSentence() {
        val errors = validate(row(exampleVi = "Tôi thích trà."))
        assertNotNull(errors.rows[1]?.example)
        assertEquals(false, errors.ok)
    }

    // AC-5
    @Test fun reportsTheErrorOnTheFaultyRowOnly() {
        val errors = validate(row(example = "I like tea."), row("milk", "I like tea.", id = 2))
        assertEquals(setOf(2), errors.rows.keys)
        assertNotNull(errors.rows[2]?.example)
    }

    // AC-1
    @Test fun wordsCarryTheSentenceAndItsMeaningTrimmed() {
        val words = MyLessonForm.words(listOf(row(example = "  I like   tea. ", exampleVi = " Tôi thích  trà.  ")))
        assertEquals("I like tea.", words.single().example)
        assertEquals("Tôi thích trà.", words.single().exampleVi)
    }

    // AC-1
    @Test fun wordsWithoutASentenceStayEmptyAndBlankRowsAreDropped() {
        val words = MyLessonForm.words(listOf(row(), MyLessonForm.Row(2)))
        assertEquals(listOf("tea"), words.map { it.word })
        assertEquals("", words.single().example)
        assertEquals("", words.single().exampleVi)
    }
}
