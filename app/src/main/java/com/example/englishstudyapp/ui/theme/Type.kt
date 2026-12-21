package com.example.englishstudyapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.englishstudyapp.R

// Font biến thiên: mỗi độ đậm lấy từ cùng một file. Cả hai font đều có tiếng Việt.
@OptIn(ExperimentalTextApi::class)
private fun family(res: Int) = FontFamily(
    listOf(400, 500, 600, 700, 800, 900).map {
        Font(res, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    }
)

private val Heading = family(R.font.baloo2)
private val Body = family(R.font.nunito)

// Dòng tiêu đề cao hơn mặc định để dấu chồng (Ấ, Ể, Ỗ) không bị cắt.
private fun TextStyle.heading() = copy(fontFamily = Heading, fontWeight = FontWeight.Bold, lineHeight = fontSize * 1.4f)
private fun TextStyle.body() = copy(fontFamily = Body)

val Typography = Typography().run {
    copy(
        displayLarge = displayLarge.heading(),
        displayMedium = displayMedium.heading(),
        displaySmall = displaySmall.heading(),
        headlineLarge = headlineLarge.heading(),
        headlineMedium = headlineMedium.heading(),
        headlineSmall = headlineSmall.heading(),
        titleLarge = titleLarge.heading(),
        titleMedium = titleMedium.body(),
        titleSmall = titleSmall.body(),
        bodyLarge = bodyLarge.body(),
        bodyMedium = bodyMedium.body(),
        bodySmall = bodySmall.body(),
        labelLarge = labelLarge.body(),
        labelMedium = labelMedium.body(),
        labelSmall = labelSmall.body(),
    )
}
