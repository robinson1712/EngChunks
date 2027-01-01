package com.example.studyheros.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle

/** Typography mặc định của Material 3 nhưng đổi toàn bộ sang phông [font] người dùng chọn. */
fun typographyFor(font: AppFont): Typography {
    val d = Typography()
    fun TextStyle.withFont() = copy(fontFamily = font.family, fontSize = fontSize * font.scale, lineHeight = lineHeight * font.scale)
    return Typography(
        displayLarge = d.displayLarge.withFont(),
        displayMedium = d.displayMedium.withFont(),
        displaySmall = d.displaySmall.withFont(),
        headlineLarge = d.headlineLarge.withFont(),
        headlineMedium = d.headlineMedium.withFont(),
        headlineSmall = d.headlineSmall.withFont(),
        titleLarge = d.titleLarge.withFont(),
        titleMedium = d.titleMedium.withFont(),
        titleSmall = d.titleSmall.withFont(),
        bodyLarge = d.bodyLarge.withFont(),
        bodyMedium = d.bodyMedium.withFont(),
        bodySmall = d.bodySmall.withFont(),
        labelLarge = d.labelLarge.withFont(),
        labelMedium = d.labelMedium.withFont(),
        labelSmall = d.labelSmall.withFont(),
    )
}
