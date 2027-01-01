package com.example.studyheros.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// background trong suốt để nền chuyển sắc ở MainActivity hiện qua mọi màn.
private fun darkScheme(p: AppPalette): ColorScheme = darkColorScheme(
    primary = p.primaryDark,
    onPrimary = p.night,
    secondary = Teal500,
    tertiary = Amber500,
    background = Color.Transparent,
    onBackground = Color.White,
    surface = p.nightCard,
    onSurface = Color.White,
    surfaceContainerLow = p.nightCard,
    surfaceContainer = p.nightCard,
    surfaceContainerHigh = p.nightCard,
    surfaceContainerHighest = p.nightCard,
    primaryContainer = p.darkContainer,
    onPrimaryContainer = Color.White,
    // thiếu các màu dưới thì Material lấy màu mặc định, viền và chữ ngả nâu tím
    onSurfaceVariant = lerp(Color(0xFFB6BDCC), p.primaryDark, 0.15f),
    outlineVariant = lerp(p.nightCard, Color.White, 0.13f),
    outline = lerp(p.nightCard, Color.White, 0.38f),
    surfaceVariant = lerp(p.nightCard, Color.White, 0.06f),
    secondaryContainer = p.darkContainer,
    onSecondaryContainer = Color.White,
    onSecondary = p.night,
    error = Color(0xFFFF8D9A),
    errorContainer = Color(0xFF4A1F28),
    onErrorContainer = Color(0xFFFFD9DD),
)

private fun lightScheme(p: AppPalette): ColorScheme = lightColorScheme(
    primary = p.primary,
    secondary = Teal500,
    tertiary = Amber500,
    background = Color.Transparent,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = InkSoft,
    surfaceVariant = p.soft,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    primaryContainer = p.soft,
    onPrimaryContainer = Ink,
    secondaryContainer = p.secondaryContainer,
    onSecondaryContainer = Ink,
    outlineVariant = p.line,
    outline = lerp(p.line, InkSoft, 0.45f),
    error = Color(0xFFC92A3F),
    errorContainer = Color(0xFFFCE4E7),
    onErrorContainer = Color(0xFF8C1D2C),
)

/** Hai màu nền chuyển sắc (trên → dưới) của [palette] theo chế độ sáng/tối. */
fun skyColors(palette: AppPalette, darkTheme: Boolean): List<Color> =
    if (darkTheme) listOf(palette.nightTop, palette.night) else listOf(palette.skyTop, palette.skyBottom)

@Composable
fun StudyHerosTheme(
    darkTheme: Boolean = Appearance.isDark(),
    palette: AppPalette = Appearance.palette,
    font: AppFont = Appearance.font,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme(palette) else lightScheme(palette),
        typography = typographyFor(font),
        // menu thả xuống và chip mặc định góc 4dp, 8dp, lạc với thẻ và nút bo 16–20dp
        shapes = Shapes(extraSmall = RoundedCornerShape(12.dp), small = RoundedCornerShape(12.dp)),
        content = content
    )
}
