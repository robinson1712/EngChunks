package com.example.studyheros.domain

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExampleSuggestTest {
    private val hotDog = Phrase("hot dog", "bánh mì kẹp xúc xích")
    private val takeBreak = Phrase("take a break", "nghỉ một lát")
    private val words = listOf(hotDog, takeBreak)

    private val hotDogDone = hotDog.copy(example = "I eat a hot dog.", exampleVi = "Tôi ăn bánh mì xúc xích.")
    private val takeBreakDone = takeBreak.copy(example = "I take a break.", exampleVi = "Tôi nghỉ một lát.")

    private fun item(n: Int, p: Phrase) = """{"n":$n,"example":"${p.example}","exampleVi":"${p.exampleVi}"}"""

    private fun data(prompt: String) = JSONArray(prompt.substringAfter("<<<").substringBefore(">>>"))

    // AC-3, AC-11
    @Test fun promptListsTheWordsAsNumberedJsonBetweenTheMarkers() {
        val prompt = ExampleSuggest.prompt(words)
        assertEquals(true, prompt.contains("<<<") && prompt.contains(">>>"))
        val json = data(prompt)
        assertEquals(2, json.length())
        assertEquals(1, json.getJSONObject(0).getInt("n"))
        assertEquals("hot dog", json.getJSONObject(0).getString("word"))
        assertEquals("bánh mì kẹp xúc xích", json.getJSONObject(0).getString("meaning"))
        assertEquals(2, json.getJSONObject(1).getInt("n"))
        assertEquals("take a break", json.getJSONObject(1).getString("word"))
        assertEquals("nghỉ một lát", json.getJSONObject(1).getString("meaning"))
    }

    // AC-3
    @Test fun promptEscapesQuotesAndLineBreaks() {
        val json = data(ExampleSuggest.prompt(listOf(Phrase("say \"hi\"", "chào\nhỏi \\ gọi"))))
        assertEquals("say \"hi\"", json.getJSONObject(0).getString("word"))
        assertEquals("chào\nhỏi \\ gọi", json.getJSONObject(0).getString("meaning"))
    }

    // AC-11
    @Test fun writesInGroupsOfTen() {
        assertEquals(10, ExampleSuggest.BATCH)
    }

    // AC-3, AC-11
    @Test fun parseReturnsTheWordsWithSentencesInWordOrder() {
        val json = "[${item(2, takeBreakDone)},${item(1, hotDogDone)}]"
        assertEquals(listOf(hotDogDone, takeBreakDone), ExampleSuggest.parse(json, words))
    }

    // AC-7
    @Test fun parseDropsAWordWhoseSentenceIsUnusable() {
        val json = """[{"n":1,"example":"I like noodles.","exampleVi":"x"},${item(2, takeBreakDone)}]"""
        assertEquals(listOf(takeBreakDone), ExampleSuggest.parse(json, words))
    }

    // AC-7
    @Test fun parseDropsBrokenItems() {
        val json = """["lạ", 5, {"example":"I eat a hot dog."}, {"n":1}, ${item(2, takeBreakDone)}]"""
        assertEquals(listOf(takeBreakDone), ExampleSuggest.parse(json, words))
    }

    // AC-11
    @Test fun parseDropsUnknownNumbers() {
        val json = "[${item(0, hotDogDone)},${item(3, hotDogDone)},${item(-1, hotDogDone)},${item(2, takeBreakDone)}]"
        assertEquals(listOf(takeBreakDone), ExampleSuggest.parse(json, words))
    }

    // AC-11
    @Test fun parseKeepsOnlyTheFirstItemOfANumber() {
        val second = hotDog.copy(example = "A hot dog is cheap.", exampleVi = "Rẻ.")
        val json = "[${item(1, hotDogDone)},${item(1, second)}]"
        assertEquals(listOf(hotDogDone), ExampleSuggest.parse(json, words))
    }

    // AC-7
    @Test fun parseOfAnEmptyListIsEmptyNotAnError() {
        assertEquals(emptyList<Phrase>(), ExampleSuggest.parse("[]", words))
    }

    // AC-7
    @Test fun parseOfAnUnreadableAnswerIsNull() {
        assertNull(ExampleSuggest.parse("xin lỗi", words))
        assertNull(ExampleSuggest.parse("", words))
        assertNull(ExampleSuggest.parse("""[{"n":1,"example":"I eat""", words))
    }

    // AC-3
    @Test fun attachAddsTheSentenceAndKeepsWordAndMeaning() {
        assertEquals(hotDogDone, ExampleSuggest.attach(hotDog, hotDogDone.example, hotDogDone.exampleVi))
    }

    // AC-3
    @Test fun attachRemovesExtraSpaces() {
        assertEquals(takeBreakDone, ExampleSuggest.attach(takeBreak, "  I  take a   break. ", "  Tôi   nghỉ một lát.  "))
    }

    // AC-3, AC-6
    @Test fun attachTurnsCurlyApostrophesIntoStraightOnes() {
        val word = Phrase("o'clock", "giờ")
        val found = ExampleSuggest.attach(word, "It’s five o’clock.", "Năm giờ rồi.")
        assertEquals("It's five o'clock.", found.example)
        assertEquals("Năm giờ rồi.", found.exampleVi)
    }

    // AC-7
    @Test fun attachBlanksBothFieldsForAnUnusableSentence() {
        assertEquals(hotDog, ExampleSuggest.attach(hotDog, "I like noodles.", "Tôi thích mì."))
        assertEquals(hotDog, ExampleSuggest.attach(hotDog, "Hot dog.", "Xúc xích."))
        assertEquals(hotDog, ExampleSuggest.attach(hotDog, "", "Tôi thích mì."))
    }

    // AC-5: đúng 200 ký tự thì giữ
    @Test fun attachKeepsASentenceOfExactlyTwoHundredCharacters() {
        val example = "I like tea " + "x".repeat(189)
        assertEquals(200, example.length)
        assertEquals(example, ExampleSuggest.attach(Phrase("tea", "trà"), example, "Tôi thích trà.").example)
    }

    // AC-5: quá 1 ký tự thì bỏ cả hai
    @Test fun attachBlanksBothFieldsForASentenceOfTwoHundredAndOneCharacters() {
        val tea = Phrase("tea", "trà")
        val example = "I like tea " + "x".repeat(190)
        assertEquals(201, example.length)
        assertEquals(tea, ExampleSuggest.attach(tea, example, "Tôi thích trà."))
    }

    // AC-5
    @Test fun attachKeepsASentenceMeaningOfExactlyTwoHundredCharacters() {
        val vi = "a".repeat(200)
        assertEquals(vi, ExampleSuggest.attach(hotDog, "I eat a hot dog.", vi).exampleVi)
    }

    // AC-5
    @Test fun attachDropsOnlyASentenceMeaningThatIsTooLong() {
        assertEquals(hotDog.copy(example = "I eat a hot dog."), ExampleSuggest.attach(hotDog, "I eat a hot dog.", "a".repeat(201)))
    }
}
