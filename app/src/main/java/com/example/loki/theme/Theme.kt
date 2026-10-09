package com.example.loki.theme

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
    primary = LokiTealPrimaryDark,
    onPrimary = LokiTealOnPrimaryDark,
    primaryContainer = LokiTealContainerDark,
    onPrimaryContainer = LokiTealOnContainerDark,
    secondary = LokiSlateSecondaryDark,
    onSecondary = LokiSlateOnSecondaryDark,
    secondaryContainer = LokiSlateContainerDark,
    onSecondaryContainer = LokiSlateOnContainerDark,
    tertiary = LokiAmberTertiaryDark,
    onTertiary = LokiAmberOnTertiaryDark,
    tertiaryContainer = LokiAmberContainerDark,
    onTertiaryContainer = LokiAmberOnTertiaryDarkContainer,
    background = LokiSurfaceDark,
    onBackground = LokiOnSurfaceDark,
    surface = LokiSurfaceDark,
    onSurface = LokiOnSurfaceDark,
    surfaceVariant = LokiSurfaceVariantDark,
    onSurfaceVariant = LokiOnSurfaceVariantDark,
    outline = LokiCardBorderDark
)

private val LightColorScheme = lightColorScheme(
    primary = LokiTealPrimaryLight,
    onPrimary = LokiTealOnPrimaryLight,
    primaryContainer = LokiTealContainerLight,
    onPrimaryContainer = LokiTealOnContainerLight,
    secondary = LokiSlateSecondaryLight,
    onSecondary = LokiSlateOnSecondaryLight,
    secondaryContainer = LokiSlateContainerLight,
    onSecondaryContainer = LokiSlateOnContainerLight,
    tertiary = LokiAmberTertiaryLight,
    onTertiary = LokiAmberOnTertiaryLight,
    tertiaryContainer = LokiAmberContainerLight,
    onTertiaryContainer = LokiAmberOnTertiaryLightContainer,
    background = LokiSurfaceLight,
    onBackground = LokiOnSurfaceLight,
    surface = LokiSurfaceLight,
    onSurface = LokiOnSurfaceLight,
    surfaceVariant = LokiSurfaceVariantLight,
    onSurfaceVariant = LokiOnSurfaceVariantLight,
    outline = LokiCardBorderLight
)

@Composable
fun LokiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false by default to ensure signature Loki branding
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
