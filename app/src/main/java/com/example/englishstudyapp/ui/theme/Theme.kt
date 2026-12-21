package com.example.englishstudyapp.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// background trong suốt để nền chuyển sắc ở MainActivity hiện qua mọi màn.
private val DarkColorScheme = darkColorScheme(
    primary = Blue400,
    onPrimary = Night,
    secondary = Teal500,
    tertiary = Amber500,
    background = Color.Transparent,
    onBackground = Color.White,
    surface = NightCard,
    onSurface = Color.White,
    surfaceContainerLow = NightCard,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightCard,
    surfaceContainerHighest = NightCard,
    primaryContainer = Color(0xFF263A66),
    onPrimaryContainer = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = Blue600,
    secondary = Teal500,
    tertiary = Amber500,
    background = Color.Transparent,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = InkSoft,
    surfaceVariant = BlueSoft,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    primaryContainer = BlueSoft,
    onPrimaryContainer = Ink,
    secondaryContainer = Color(0xFFC9DAFB),
    onSecondaryContainer = Ink,
    outlineVariant = Line,
)

@Composable
fun EnglishStudyAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Giữ bảng màu thương hiệu; bật true nếu muốn màu động Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}