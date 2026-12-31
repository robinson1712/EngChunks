package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PhraseSuggestSkipTest {
    private val hotDog = Phrase("hot dog", "bánh mì kẹp xúc xích")
    private val walkTheDog = Phrase("walk the dog", "dắt chó đi dạo")
    private val stayFocused = Phrase("stay focused", "giữ sự tập trung")

    private fun numbered(n: Int) = List(n) { Phrase("dog $it", "nghĩa $it") }

    // AC-1
    @Test fun keepsAllWhenExactlySix() {
        assertEquals(numbered(6), PhraseSuggest.choices(numbered(6), emptyList<String>()))
    }

    // AC-1
    @Test fun dropsTheSeventh() {
        assertEquals(numbered(6), PhraseSuggest.choices(numbered(7), emptyList<String>()))
    }

    // AC-1, AC-6: giới hạn 6 tính sau khi loại
    @Test fun countsSixAfterSkipping() {
        val all = numbered(10)
        assertEquals(all.subList(3, 9), PhraseSuggest.choices(all, listOf("dog 0", "dog 1", "dog 2")))
    }

    // AC-1
    @Test fun emptyAnswerGivesNothing() {
        assertEquals(emptyList<Phrase>(), PhraseSuggest.choices(emptyList(), listOf("hot dog")))
    }

    // AC-6
    @Test fun skipsNotebookPhraseIgnoringCaseAndPunctuation() {
        val found = listOf(hotDog, walkTheDog)
        assertEquals(listOf(walkTheDog), PhraseSuggest.choices(found, listOf("  Hot   DOG!? ")))
    }

    // AC-6
    @Test fun skipsWhenTheSuggestionIsTheOneWithCapitalsAndPunctuation() {
        val found = listOf(Phrase("Walk the dog.", "m"), hotDog)
        assertEquals(listOf(hotDog), PhraseSuggest.choices(found, listOf("walk the dog")))
    }

    // AC-6: gạch nối tính như khoảng trắng
    @Test fun skipsHyphenatedVariant() {
        val found = listOf(Phrase("check in", "làm thủ tục"), hotDog)
        assertEquals(listOf(hotDog), PhraseSuggest.choices(found, listOf("Check-in")))
    }

    // AC-6: chỉ loại đúng cụm đó, không loại cụm chứa hoặc nằm trong nó
    @Test fun doesNotSkipPhrasesThatOnlyShareWords() {
        val found = listOf(hotDog, walkTheDog)
        assertEquals(found, PhraseSuggest.choices(found, listOf("dog", "walk the", "a hot dog")))
    }

    // AC-7
    @Test fun skipsPhraseTaughtInTopics() {
        val found = listOf(hotDog, stayFocused, walkTheDog)
        assertEquals(listOf(hotDog, walkTheDog), PhraseSuggest.choices(found, setOf("Stay focused")))
    }

    // AC-8
    @Test fun nothingLeftWhenEveryPhraseIsSkipped() {
        val found = listOf(hotDog, walkTheDog)
        assertEquals(emptyList<Phrase>(), PhraseSuggest.choices(found, listOf("walk the dog", "hot dog")))
    }

    // AC-1: giữ thứ tự Gemini trả về
    @Test fun keepsGeminiOrder() {
        val found = listOf(walkTheDog, stayFocused, hotDog)
        assertEquals(found, PhraseSuggest.choices(found, emptyList<String>()))
    }
}
