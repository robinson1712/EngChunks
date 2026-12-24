package com.example.studyheros.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
    outlineVariant = BlockLine,
    outline = BlockLine,
)

/** Hai màu nền chuyển sắc (trên → dưới) của [palette] theo chế độ sáng/tối. */
fun skyColors(palette: AppPalette, darkTheme: Boolean): List<Color> =
    // Phong cách block: nền phẳng, không chuyển sắc.
    if (darkTheme) listOf(palette.night, palette.night) else listOf(BlockBg, BlockBg)

@Composable
fun StudyHerosTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppPalette = Appearance.palette,
    font: AppFont = Appearance.font,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) darkScheme(palette) else lightScheme(palette),
        typography = typographyFor(font.family),
        shapes = BlockShapes,
        content = content
    )
}

/** Góc bo nhỏ dùng chung cho thẻ, nút, ô nhập (phong cách block vuông vức). */
val BlockShape = RoundedCornerShape(4.dp)

private val BlockShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = BlockShape,
    medium = BlockShape,
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(8.dp),
)
