package com.example.studyheros.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Tỉ lệ tương phản WCAG giữa hai màu đục, từ 1 (giống hệt) tới 21 (đen trên trắng); không phụ thuộc thứ tự. */
fun contrast(a: Color, b: Color): Float {
    val x = a.luminance()
    val y = b.luminance()
    return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
}

/**
 * Màu này chỉnh vừa đủ để đọc được trên [background] (màu đục): đậm dần về đen trên nền sáng, nhạt dần về trắng trên nền tối,
 * dừng ngay khi tương phản đạt [min]. Đã đạt thì trả về chính nó. [min] là 4.5 cho chữ thường, 3 cho chữ lớn và biểu tượng.
 */
fun Color.readableOn(background: Color, min: Float = 4.5f): Color {
    if (contrast(this, background) >= min) return this
    // 0.18 là độ sáng mà chữ đen và chữ trắng tương phản ngang nhau
    val target = if (background.luminance() > 0.18f) Color.Black else Color.White
    for (step in 1..24) {
        val next = lerp(this, target, step * 0.04f)
        if (contrast(next, background) >= min) return next
    }
    return target
}
