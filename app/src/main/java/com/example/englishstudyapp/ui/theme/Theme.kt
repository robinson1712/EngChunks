package com.example.englishstudyapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Chỉ có giao diện sáng, kể cả khi máy bật chế độ tối.
private val Colors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = PrimarySoft,
    onPrimaryContainer = OnPrimarySoft,
    secondary = Success,
    onSecondary = Color.White,
    secondaryContainer = Selected,
    onSecondaryContainer = Ink,
    tertiary = Aqua,
    tertiaryContainer = SuccessSoft,
    onTertiaryContainer = Ink,
    error = Warning,
    errorContainer = WarningSoft,
    onErrorContainer = Ink,
    background = Mist,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Element,
    onSurfaceVariant = InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = InkSoft,
    outlineVariant = Line,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun EnglishStudyAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, typography = Typography, shapes = AppShapes, content = content)
}
