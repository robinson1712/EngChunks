package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PhraseSuggestExampleTest {
    private val hotDog = Phrase("hot dog", "bánh mì kẹp xúc xích")
    private val walkTheDog = Phrase("walk the dog", "dắt chó đi dạo", "I walk the dog.", "Tôi dắt chó đi dạo.")

    private val walkJson =
        """{"phrase":"walk the dog","meaning":"dắt chó đi dạo","example":"I walk the dog.","exampleVi":"Tôi dắt chó đi dạo."}"""

    private fun hotDogJson(example: String, exampleVi: String = "Câu dịch.") =
        """{"phrase":"hot dog","meaning":"bánh mì kẹp xúc xích","example":"$example","exampleVi":"$exampleVi"}"""

    // AC-2
    @Test fun readsTheSentenceAndItsMeaning() {
        assertEquals(listOf(walkTheDog), PhraseSuggest.parse("[$walkJson]"))
    }

    // AC-2
    @Test fun keepsAPhraseWhoseSentenceIsUnusableButBlanksBothFields() {
        assertEquals(listOf(hotDog, walkTheDog), PhraseSuggest.parse("[${hotDogJson("I like noodles.")},$walkJson]"))
        assertEquals(listOf(hotDog), PhraseSuggest.parse("[${hotDogJson("Hot dog.")}]"))
    }

    // AC-2
    @Test fun keepsAPhraseWhoseSentenceIsTooLongButBlanksBothFields() {
        val example = "I eat a hot dog " + "x".repeat(185)
        assertEquals(201, example.length)
        assertEquals(listOf(hotDog), PhraseSuggest.parse("[${hotDogJson(example)}]"))
    }

    // AC-2
    @Test fun aPhraseWithoutASentenceDoesNotLoseTheOthers() {
        val json = """[{"phrase":"hot dog","meaning":"bánh mì kẹp xúc xích"},$walkJson]"""
        assertEquals(listOf(hotDog, walkTheDog), PhraseSuggest.parse(json))
    }

    // AC-2
    @Test fun keepsASentenceWithoutAMeaning() {
        val json = """[{"phrase":"hot dog","meaning":"bánh mì kẹp xúc xích","example":"I eat a hot dog."}]"""
        assertEquals(listOf(hotDog.copy(example = "I eat a hot dog.")), PhraseSuggest.parse(json))
    }

    // AC-2, AC-5
    @Test fun dropsASentenceMeaningThatHasNoSentence() {
        val json = """[{"phrase":"hot dog","meaning":"bánh mì kẹp xúc xích","exampleVi":"Câu dịch."}]"""
        assertEquals(listOf(hotDog), PhraseSuggest.parse(json))
    }
}
