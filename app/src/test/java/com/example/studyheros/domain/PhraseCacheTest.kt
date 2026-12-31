package com.example.studyheros.domain

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mã AC trong file này là của việc 93. */
class PhraseCacheTest {
    private val hotDog = Phrase("hot dog", "bánh mì kẹp xúc xích", "I eat a hot dog.", "Tôi ăn bánh mì xúc xích.")
    private val walkTheDog = Phrase("walk the dog", "dắt chó đi dạo")
    private val catNap = Phrase("cat nap", "giấc ngủ ngắn")

    /** Từ chỉ gồm chữ cái, khác nhau với mỗi [i] dưới 676. */
    private fun word(i: Int) = "w${'a' + i / 26}${'a' + i % 26}"

    private fun PhraseCache.fill(count: Int) = apply { for (i in 0 until count) this[word(i)] = listOf(catNap) }

    private fun reload(cache: PhraseCache, max: Int = PhraseCache.MAX) = PhraseCache.decode(cache.encode(), max)

    // AC-14
    @Test fun unknownWordIsNull() = assertNull(PhraseCache()["dog"])

    // AC-14
    @Test fun storedWordReturnsItsPhrases() {
        val cache = PhraseCache()
        cache["dog"] = listOf(hotDog, walkTheDog)
        assertEquals(listOf(hotDog, walkTheDog), cache["dog"])
    }

    // AC-14
    @Test fun wordIsMatchedByItsNormalizedForm() {
        val cache = PhraseCache()
        cache["Dog!"] = listOf(hotDog)
        for (query in listOf("dog", "DOG", "  dog  ", "dog.")) {
            assertEquals("'$query'", listOf(hotDog), cache[query])
        }
    }

    // AC-15: kết quả rỗng còn nhớ trong lần mở app này, khác với chưa hỏi
    @Test fun emptyResultIsRememberedInMemory() {
        val cache = PhraseCache()
        cache["zzz"] = emptyList()
        assertEquals(emptyList<Phrase>(), cache["zzz"])
    }

    // AC-16
    @Test fun fullCacheDropsTheOldestWord() {
        val cache = PhraseCache(max = 2)
        cache["ant"] = listOf(hotDog)
        cache["bee"] = listOf(walkTheDog)
        cache["cow"] = listOf(catNap)
        assertNull(cache["ant"])
        assertEquals(listOf(walkTheDog), cache["bee"])
        assertEquals(listOf(catNap), cache["cow"])
    }

    // AC-16
    @Test fun readingAWordKeepsItFromBeingDropped() {
        val cache = PhraseCache(max = 2)
        cache["ant"] = listOf(hotDog)
        cache["bee"] = listOf(walkTheDog)
        cache["ant"]
        cache["cow"] = listOf(catNap)
        assertNull(cache["bee"])
        assertEquals(listOf(hotDog), cache["ant"])
        assertEquals(listOf(catNap), cache["cow"])
    }

    // AC-16
    @Test fun storingAKnownWordAgainCountsAsUseAndDropsNothing() {
        val cache = PhraseCache(max = 2)
        cache["ant"] = listOf(hotDog)
        cache["bee"] = listOf(walkTheDog)
        cache["Ant"] = listOf(catNap)
        cache["cow"] = listOf(catNap)
        assertNull(cache["bee"])
        assertEquals(listOf(catNap), cache["ant"])
    }

    // AC-16
    @Test fun defaultLimitIsTwoHundred() = assertEquals(200, PhraseCache.MAX)

    // AC-16
    @Test fun twoHundredWordsAreAllKeptByDefault() {
        val cache = PhraseCache().fill(200)
        for (i in 0 until 200) assertEquals(word(i), listOf(catNap), cache[word(i)])
    }

    // AC-16
    @Test fun theTwoHundredAndFirstWordDropsTheOldestByDefault() {
        val cache = PhraseCache().fill(201)
        assertNull(cache[word(0)])
        assertEquals(listOf(catNap), cache[word(1)])
        assertEquals(listOf(catNap), cache[word(200)])
    }

    // AC-14: còn sau khi mở lại app
    @Test fun phrasesSurviveEncodingWithAllFields() {
        val cache = PhraseCache()
        cache["dog"] = listOf(hotDog, walkTheDog)
        cache["cat"] = listOf(catNap)
        val loaded = reload(cache)
        assertEquals(listOf(hotDog, walkTheDog), loaded["dog"])
        assertEquals(listOf(catNap), loaded["cat"])
    }

    // AC-16
    @Test fun emptyResultIsNotWritten() {
        val cache = PhraseCache()
        cache["zzz"] = emptyList()
        cache["dog"] = listOf(hotDog)
        val loaded = reload(cache)
        assertNull(loaded["zzz"])
        assertEquals(listOf(hotDog), loaded["dog"])
    }

    // AC-16
    @Test fun recentUseOrderSurvivesEncoding() {
        val cache = PhraseCache(max = 2)
        cache["ant"] = listOf(hotDog)
        cache["bee"] = listOf(walkTheDog)
        cache["ant"]
        val loaded = reload(cache, max = 2)
        loaded["cow"] = listOf(catNap)
        assertNull(loaded["bee"])
        assertEquals(listOf(hotDog), loaded["ant"])
    }

    // AC-16
    @Test fun decodingWithASmallerLimitKeepsTheMostRecentlyUsed() {
        val cache = PhraseCache(max = 3)
        cache["ant"] = listOf(hotDog)
        cache["bee"] = listOf(walkTheDog)
        cache["cow"] = listOf(catNap)
        val loaded = reload(cache, max = 2)
        assertNull(loaded["ant"])
        assertEquals(listOf(walkTheDog), loaded["bee"])
        assertEquals(listOf(catNap), loaded["cow"])
    }

    // AC-16
    @Test fun decodedCacheStillHoldsOnlyTwoHundredByDefault() {
        val loaded = PhraseCache.decode(PhraseCache().fill(200).encode())
        loaded[word(200)] = listOf(catNap)
        assertNull(loaded[word(0)])
        assertEquals(listOf(catNap), loaded[word(1)])
    }

    // AC-16
    @Test fun missingOrBrokenFileGivesAnEmptyUsableCache() {
        val whole = PhraseCache().apply { this["dog"] = listOf(hotDog) }.encode()
        val broken = listOf(null, "", "   ", "không phải JSON", "{", "[", "123", "null", whole.substring(0, whole.length / 2))
        for (json in broken) {
            val cache = PhraseCache.decode(json)
            assertNull("'$json'", cache["dog"])
            cache["cat"] = listOf(catNap)
            assertEquals("'$json'", listOf(catNap), cache["cat"])
        }
    }

    // AC-16
    @Test fun phraseWithoutMeaningIsDroppedAlone() = assertBrokenPhraseIsDroppedAlone(removedValue = "nghia-hong")

    // AC-16
    @Test fun phraseWithoutTextIsDroppedAlone() = assertBrokenPhraseIsDroppedAlone(removedValue = "cum-hong")

    /**
     * Ghi ra JSON rồi xoá đúng trường mang giá trị [removedValue]. Không phụ thuộc tên khoá, chỉ giả định mỗi cụm
     * được ghi thành một đối tượng JSON có trường riêng cho cụm và cho nghĩa.
     */
    private fun assertBrokenPhraseIsDroppedAlone(removedValue: String) {
        val cache = PhraseCache()
        cache["dog"] = listOf(hotDog, Phrase("cum-hong", "nghia-hong"), walkTheDog)
        cache["cat"] = listOf(catNap)
        val root = JSONTokener(cache.encode()).nextValue()
        assertTrue("không tìm thấy trường '$removedValue' trong JSON", removeField(root, removedValue))

        val loaded = PhraseCache.decode(root.toString())
        assertEquals(listOf(hotDog, walkTheDog), loaded["dog"])
        assertEquals(listOf(catNap), loaded["cat"])
    }

    private fun removeField(node: Any?, value: String): Boolean = when (node) {
        is JSONObject -> {
            val names = node.keys().asSequence().toList()
            val hit = names.firstOrNull { node.get(it) == value }
            if (hit != null) {
                node.remove(hit)
                true
            } else {
                names.any { removeField(node.get(it), value) }
            }
        }
        is JSONArray -> (0 until node.length()).any { removeField(node.get(it), value) }
        else -> false
    }
}
