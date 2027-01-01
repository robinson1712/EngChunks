package com.example.studyheros.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Việc 107, AC-4. Giá trị biên tính tay theo công thức WCAG. */
class ContrastTest {
    private val tints = FunPalette + listOf(Blue600, Teal500, Amber500, Rose500, Ink, InkSoft, Color.White, Color.Black)

    // AC-4
    @Test fun blackOnWhiteIsTwentyOne() {
        assertEquals(21f, contrast(Color.Black, Color.White), 0.01f)
    }

    // AC-4
    @Test fun sameColorIsOne() {
        assertEquals(1f, contrast(Color.White, Color.White), 0.001f)
        assertEquals(1f, contrast(Blue600, Blue600), 0.001f)
    }

    // AC-4
    @Test fun contrastDoesNotDependOnOrder() {
        assertEquals(contrast(Blue600, NightCard), contrast(NightCard, Blue600), 0.001f)
    }

    // AC-4: #767676 trên trắng là 4,54; #777777 là 4,48
    @Test fun contrastMatchesKnownGrays() {
        assertEquals(4.54f, contrast(Color(0xFF767676), Color.White), 0.02f)
        assertEquals(4.48f, contrast(Color(0xFF777777), Color.White), 0.02f)
    }

    // AC-4
    @Test fun colorJustAboveTextLevelIsKept() {
        val gray = Color(0xFF767676)
        assertEquals(gray, gray.readableOn(Color.White))
    }

    // AC-4: thiếu một bậc xám so với mức mặc định 4,5
    @Test fun colorJustBelowTextLevelIsDarkened() {
        val gray = Color(0xFF777777)
        val result = gray.readableOn(Color.White)
        assertNotEquals(gray, result)
        assertTrue(contrast(result, Color.White) >= 4.5f)
        assertOnlyDarker(gray, result)
    }

    // AC-4: #949494 trên trắng là 3,03
    @Test fun colorJustAboveIconLevelIsKept() {
        val gray = Color(0xFF949494)
        assertEquals(gray, gray.readableOn(Color.White, 3f))
    }

    // AC-4: #959595 trên trắng là 2,996
    @Test fun colorJustBelowIconLevelIsDarkened() {
        val gray = Color(0xFF959595)
        val result = gray.readableOn(Color.White, 3f)
        assertTrue(contrast(result, Color.White) >= 3f)
        assertOnlyDarker(gray, result)
    }

    // AC-4
    @Test fun passingColorOnDarkBackgroundIsKept() {
        assertEquals(Color.White, Color.White.readableOn(NightCard))
        assertEquals(Color.Black, Color.Black.readableOn(Color.White))
    }

    // AC-4
    @Test fun everyColorOnLightBackgroundReachesLevelByOnlyDarkening() {
        for (bg in listOf(Color.White, SkyBottom, BlueSoft)) for (tint in tints) for (min in listOf(3f, 4.5f)) {
            val result = tint.readableOn(bg, min)
            assertTrue("$tint trên $bg mức $min", contrast(result, bg) >= min)
            if (contrast(tint, bg) >= min) assertEquals(tint, result) else assertOnlyDarker(tint, result)
        }
    }

    // AC-4
    @Test fun everyColorOnDarkBackgroundReachesLevelByOnlyLightening() {
        for (bg in listOf(NightCard, Night, Color.Black)) for (tint in tints) for (min in listOf(3f, 4.5f)) {
            val result = tint.readableOn(bg, min)
            assertTrue("$tint trên $bg mức $min", contrast(result, bg) >= min)
            if (contrast(tint, bg) >= min) assertEquals(tint, result) else assertOnlyLighter(tint, result)
        }
    }

    private fun assertOnlyDarker(from: Color, to: Color) {
        val e = 0.003f
        assertTrue("$from -> $to", to.red <= from.red + e && to.green <= from.green + e && to.blue <= from.blue + e)
    }

    private fun assertOnlyLighter(from: Color, to: Color) {
        val e = 0.003f
        assertTrue("$from -> $to", to.red >= from.red - e && to.green >= from.green - e && to.blue >= from.blue - e)
    }
}
