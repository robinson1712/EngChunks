package com.example.studyheros.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import com.example.studyheros.ui.theme.Appearance
import com.example.studyheros.ui.theme.readableOn

/** Hai màu của một ô biểu tượng: [container] là nền nhạt (đục), [content] là biểu tượng hoặc chữ trên nền đó. */
class BadgeColors(val container: Color, val content: Color)

/**
 * Màu ô biểu tượng theo sắc [tint] khi đặt trên [surface]: nền là [tint] pha loãng (14% ở nền sáng, 24% ở nền tối),
 * biểu tượng cùng sắc, tương phản với nền ô ít nhất 3:1.
 */
fun badgeColors(tint: Color, surface: Color, dark: Boolean): BadgeColors {
    val container = tint.copy(alpha = if (dark) 0.24f else 0.14f).compositeOver(surface)
    return BadgeColors(container, tint.readableOn(container, 3f))
}

/** Ô vuông bo góc nền nhạt theo [tint], chứa biểu tượng [icon] cùng sắc. Chỉ để trang trí, TalkBack bỏ qua. */
@Composable
fun IconBadge(@DrawableRes icon: Int, tint: Color, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    BadgeBox(tint, size, modifier) { content -> AppIcon(icon, size = size * 0.54f, tint = content) }
}

/** Như [IconBadge] nhưng chứa chữ: số thứ tự bài, hoặc emoji lạ của chủ đề do admin nhập. */
@Composable
fun TextBadge(text: String, tint: Color, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    BadgeBox(tint, size, modifier) { content ->
        // admin gõ được tới 16 ký tự vào ô emoji nên chữ dài phải thu nhỏ
        Text(
            text, color = content, fontWeight = FontWeight.Bold, maxLines = 1,
            style = if (text.length > 8) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleMedium,
        )
    }
}

/** Ô của một chủ đề hoặc bài: [mark] là emoji có trong [topicIcon] thì vẽ biểu tượng, còn lại (số bài, emoji lạ) vẽ nguyên chữ. */
@Composable
fun TopicBadge(mark: String, tint: Color, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val icon = topicIcon(mark)
    if (icon != null) IconBadge(icon, tint, size, modifier) else TextBadge(mark, tint, size, modifier)
}

@Composable
private fun BadgeBox(tint: Color, size: Dp, modifier: Modifier, content: @Composable (color: Color) -> Unit) {
    val colors = badgeColors(tint, MaterialTheme.colorScheme.surface, Appearance.isDark())
    Box(modifier.size(size).clip(RoundedCornerShape(size / 3.2f)).background(colors.container), contentAlignment = Alignment.Center) {
        content(colors.content)
    }
}
