package com.example.studyheros.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.sp

/** Typography mặc định của Material 3 nhưng đổi toàn bộ sang phông [font] người dùng chọn. */
fun typographyFor(font: AppFont): Typography {
    val d = Typography()
    fun TextStyle.withFont() = copy(fontFamily = font.family, fontSize = fontSize * font.scale, lineHeight = lineHeight * font.scale)
    // Material giãn chữ khá thưa; chỉ nhãn nhỏ mới cần giãn để dễ đọc
    fun TextStyle.heading() = withFont().copy(letterSpacing = 0.sp, lineBreak = LineBreak.Heading)
    fun TextStyle.body() = withFont().copy(letterSpacing = 0.sp, lineBreak = LineBreak.Paragraph)
    fun TextStyle.label() = withFont().copy(letterSpacing = 0.2.sp)
    return Typography(
        displayLarge = d.displayLarge.heading(),
        displayMedium = d.displayMedium.heading(),
        displaySmall = d.displaySmall.heading(),
        headlineLarge = d.headlineLarge.heading(),
        headlineMedium = d.headlineMedium.heading(),
        headlineSmall = d.headlineSmall.heading(),
        titleLarge = d.titleLarge.heading(),
        titleMedium = d.titleMedium.heading(),
        titleSmall = d.titleSmall.heading(),
        bodyLarge = d.bodyLarge.body(),
        bodyMedium = d.bodyMedium.body(),
        bodySmall = d.bodySmall.body(),
        labelLarge = d.labelLarge.withFont().copy(letterSpacing = 0.sp),
        labelMedium = d.labelMedium.label(),
        labelSmall = d.labelSmall.label(),
    )
}
