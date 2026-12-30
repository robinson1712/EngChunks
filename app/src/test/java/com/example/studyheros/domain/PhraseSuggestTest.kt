package com.example.studyheros.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhraseSuggestTest {
    private val hotDog = Phrase("hot dog", "bánh mì kẹp xúc xích")
    private val walkTheDog = Phrase("walk the dog", "dắt chó đi dạo")

    @Test fun asksOnlyForTextWorthLookingUp() {
        assertEquals("dog", PhraseSuggest.query("  dog "))
        assertEquals("stay a focus", PhraseSuggest.query("stay  a focus"))
        assertNull(PhraseSuggest.query(""))
        assertNull(PhraseSuggest.query("d"))
        assertNull(PhraseSuggest.query("?!"))
        assertNull(PhraseSuggest.query("2026"))
        assertNull(PhraseSuggest.query("a".repeat(MyLessonForm.MAX_WORD + 1)))
    }

    @Test fun readsPhrasesAndDropsUnusableOnes() {
        val json = """[
            {"phrase":" hot  dog. ","meaning":"bánh mì kẹp xúc xích."},
            {"phrase":"Hot dog","meaning":"trùng"},
            {"phrase":"dog","meaning":"con chó"},
            {"phrase":"dog show","meaning":""},
            {"phrase":"dog tag"},
            {"phrase":"every dog has its day in the sun","meaning":"quá dài"},
            {"phrase":"walk the dog","meaning":"dắt chó đi dạo"},
            "lạ"
        ]"""
        assertEquals(listOf(hotDog, walkTheDog), PhraseSuggest.parse(json))
    }

    @Test fun emptyAnswerIsNotAnError() {
        assertEquals(emptyList<Phrase>(), PhraseSuggest.parse("[]"))
        assertNull(PhraseSuggest.parse("xin lỗi"))
        assertNull(PhraseSuggest.parse("""[{"phrase":"hot do"""))
    }

    @Test fun hidesPhrasesTheAppTeachesOrTheLessonAlreadyHas() {
        val rows = listOf(MyLessonForm.Row(1, "dog"), MyLessonForm.Row(2, "Walk the dog", "dắt chó"))
        val found = listOf(hotDog, walkTheDog, Phrase("stay focused", "tập trung"))
        assertEquals(listOf(hotDog), PhraseSuggest.choices(found, listOf("stay focused"), 1, rows))
        // dòng đang gõ không tự loại cụm của chính nó
        assertEquals(listOf(walkTheDog), PhraseSuggest.choices(listOf(walkTheDog), emptyList(), 2, rows))
    }

    @Test fun showsAtMostSix() {
        assertEquals(PhraseSuggest.MAX_SHOWN, PhraseSuggest.choices(List(10) { Phrase("dog $it", "m") }, emptyList(), 1, emptyList()).size)
    }
}
