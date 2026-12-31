package com.example.studyheros.domain

import com.example.studyheros.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Test

class FillBlankOwnWordsTest {
    private fun blank(word: String, example: String) = FillBlankState.blank(VocabEntry(1, word, "nghĩa", example).toChunk())

    // AC-6
    @Test fun blanksAHyphenatedWord() {
        assertEquals("She is a ____ singer.", blank("well-known", "She is a well-known singer."))
    }

    // AC-6
    @Test fun blanksAWordWithAnApostrophe() {
        assertEquals("It is five ____ now.", blank("o'clock", "It is five o'clock now."))
    }

    // AC-6
    @Test fun blanksAWordWithSymbols() {
        assertEquals("I write ____ at work.", blank("C++", "I write C++ at work."))
        assertEquals("My language is ____", blank("C++", "My language is C++"))
    }

    // AC-6
    @Test fun blanksACapitalisedWordWhateverTheCase() {
        assertEquals("I speak ____.", blank("English", "I speak english."))
        assertEquals("____ stands are everywhere.", blank("hot dog", "Hot Dog stands are everywhere."))
    }

    // AC-6
    @Test fun blanksEveryOccurrenceSoTheAnswerIsNotShown() {
        assertEquals("____ is hot and ____ is good.", blank("tea", "Tea is hot and tea is good."))
    }

    // AC-5, AC-6
    @Test fun blanksEveryConjugatedOccurrence() {
        assertEquals("I ____ when she ____.", blank("take a break", "I take a break when she takes a break."))
    }

    // AC-5
    @Test fun leavesAWordInsideAnotherWordAlone() {
        assertEquals("That category has a ____.", blank("cat", "That category has a cat."))
    }

    // AC-6
    @Test fun aWordWithoutLatinLettersDoesNotDamageTheSentence() {
        assertEquals("I like tea.", blank("", "I like tea."))
        assertEquals("I like tea.", blank("!!!", "I like tea."))
        assertEquals("I like tea.", blank("猫", "I like tea."))
    }

    // AC-6: cụm của chủ đề vẫn che đúng một chỗ như trước
    @Test fun everyTopicChunkHasExactlyOneBlank() {
        val wrong = SeedData.chunks.filter { FillBlankState.blank(it).split("____").size != 2 }
        assertEquals(emptyList<String>(), wrong.map { "${it.id} ${it.text}: ${FillBlankState.blank(it)}" })
    }
}
