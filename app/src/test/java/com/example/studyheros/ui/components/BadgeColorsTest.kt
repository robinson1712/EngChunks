package com.example.studyheros.ui.components

import androidx.compose.ui.graphics.Color
import com.example.studyheros.ui.theme.Blue600
import com.example.studyheros.ui.theme.FunPalette
import com.example.studyheros.ui.theme.NightCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.pow

/** Việc 107, AC-3. Tương phản tính bằng công thức WCAG viết riêng ở đây, không dựa vào hàm của app. */
class BadgeColorsTest {
    /** (màu chủ đạo, nightCard) của 6 bảng màu, chép từ AppPalettes: gọi thẳng thì phải nạp cả phông nhúng, không chạy được trên JVM. */
    private val palettes: List<Pair<Color, Color>> = listOf(
        Blue600 to NightCard,
        Color(0xFF2E8B57) to Color(0xFF1A2E22),
        Color(0xFF0F9DA8) to Color(0xFF183033),
        Color(0xFF7C4DDB) to Color(0xFF251E3F),
        Color(0xFFE0457B) to Color(0xFF33202B),
        Color(0xFFE8710A) to Color(0xFF332619),
    )

    private fun lightCases() = (FunPalette + palettes.map { it.first }).map { it to Color.White }
    private fun darkCases() = palettes.flatMap { (main, card) -> (FunPalette + main).map { it to card } }

    // AC-3
    @Test fun iconReachesThreeToOneOnLightSurface() {
        for ((tint, surface) in lightCases()) {
            val c = badgeColors(tint, surface, dark = false)
            assertTrue("$tint: ${ratio(c.content, c.container)}", ratio(c.content, c.container) >= 3f)
        }
    }

    // AC-3
    @Test fun iconReachesThreeToOneOnDarkSurface() {
        for ((tint, surface) in darkCases()) {
            val c = badgeColors(tint, surface, dark = true)
            assertTrue("$tint trên $surface: ${ratio(c.content, c.container)}", ratio(c.content, c.container) >= 3f)
        }
    }

    // AC-3: nền ô đục để tỉ lệ tương phản có nghĩa
    @Test fun badgeColorsAreOpaque() {
        val all = lightCases().map { badgeColors(it.first, it.second, false) } + darkCases().map { badgeColors(it.first, it.second, true) }
        for (c in all) {
            assertEquals(1f, c.container.alpha, 0.001f)
            assertEquals(1f, c.content.alpha, 0.001f)
        }
    }

    // AC-3: nền ô nhạt, biểu tượng đậm hơn nền
    @Test fun lightBadgeHasPaleBackgroundAndDarkerIcon() {
        for ((tint, surface) in lightCases()) {
            val c = badgeColors(tint, surface, dark = false)
            assertTrue("$tint nền chưa nhạt", ratio(c.container, surface) < 2f)
            assertTrue("$tint biểu tượng chưa đậm hơn nền", luminance(c.content) < luminance(c.container))
        }
    }

    // AC-3: cùng sắc
    @Test fun iconAndBackgroundKeepTheTintHue() {
        val all = lightCases().map { it.first to badgeColors(it.first, it.second, false) }
        for ((tint, c) in all) {
            assertTrue("$tint biểu tượng lệch sắc: ${c.content}", hueGap(tint, c.content) <= 15f)
            assertTrue("$tint nền lệch sắc: ${c.container}", hueGap(tint, c.container) <= 20f)
        }
    }

    private fun linear(v: Float) = if (v <= 0.04045f) v / 12.92f else ((v + 0.055f) / 1.055f).pow(2.4f)
    private fun luminance(c: Color) = 0.2126f * linear(c.red) + 0.7152f * linear(c.green) + 0.0722f * linear(c.blue)
    private fun ratio(a: Color, b: Color): Float {
        val x = luminance(a)
        val y = luminance(b)
        return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
    }

    private fun hue(c: Color): Float {
        val max = maxOf(c.red, c.green, c.blue)
        val d = max - minOf(c.red, c.green, c.blue)
        if (d == 0f) return -1000f
        val h = when (max) {
            c.red -> ((c.green - c.blue) / d) % 6f
            c.green -> (c.blue - c.red) / d + 2f
            else -> (c.red - c.green) / d + 4f
        } * 60f
        return if (h < 0f) h + 360f else h
    }

    private fun hueGap(a: Color, b: Color): Float {
        val d = abs(hue(a) - hue(b))
        return if (d > 180f) abs(360f - d) else d
    }
}
