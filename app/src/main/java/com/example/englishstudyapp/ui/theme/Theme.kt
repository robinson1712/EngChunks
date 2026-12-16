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

private val DarkColorScheme = darkColorScheme(
    primary = Indigo400,
    secondary = Teal500,
    tertiary = Amber500,
    background = Night,
    surface = NightCard,
    onBackground = Color.White,
    onSurface = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = Indigo600,
    secondary = Teal500,
    tertiary = Amber500,
    background = Mist,
    surface = Color.White,
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = InkSoft,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Ink,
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