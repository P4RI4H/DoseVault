package com.dosevault.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun MyApplicationTheme(
    customTheme: CustomThemeConfig = CustomThemeConfig(),
    content: @Composable () -> Unit,
) {
    // Generate a cohesive color scheme based on user-configured theme colors
    val dynamicScheme = if (customTheme.isDark) {
        darkColorScheme(
            primary = customTheme.primary,
            secondary = customTheme.secondary,
            background = customTheme.background,
            surface = customTheme.surface,
            onPrimary = customTheme.background,
            onSecondary = customTheme.text,
            onBackground = customTheme.text,
            onSurface = customTheme.text,
            primaryContainer = customTheme.primary.copy(alpha = 0.2f),
            onPrimaryContainer = customTheme.text,
            secondaryContainer = customTheme.secondary.copy(alpha = 0.2f),
            onSecondaryContainer = customTheme.text,
            surfaceVariant = customTheme.surface.copy(alpha = 0.8f),
            onSurfaceVariant = customTheme.text
        )
    } else {
        lightColorScheme(
            primary = customTheme.primary,
            secondary = customTheme.secondary,
            background = customTheme.background,
            surface = customTheme.surface,
            onPrimary = androidx.compose.ui.graphics.Color.White,
            onSecondary = customTheme.text,
            onBackground = customTheme.text,
            onSurface = customTheme.text,
            primaryContainer = customTheme.primary.copy(alpha = 0.12f),
            onPrimaryContainer = customTheme.text,
            secondaryContainer = customTheme.secondary.copy(alpha = 0.12f),
            onSecondaryContainer = customTheme.text,
            surfaceVariant = customTheme.surface.copy(alpha = 0.12f),
            onSurfaceVariant = customTheme.text
        )
    }

    CompositionLocalProvider(LocalCustomTheme provides customTheme) {
        MaterialTheme(
            colorScheme = dynamicScheme,
            typography = Typography,
            content = content
        )
    }
}
