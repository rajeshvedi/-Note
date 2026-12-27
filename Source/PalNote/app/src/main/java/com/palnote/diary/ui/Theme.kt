package com.palnote.diary.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/** Light or dark follows the choice in Settings, which AppCompat has already applied to the screen. */
@Composable
fun DiaryTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val colors = if (dark) DarkColors else LightColors
    val base = if (dark) darkColorScheme() else lightColorScheme()
    CompositionLocalProvider(LocalDiaryColors provides colors) {
        MaterialTheme(
            colorScheme = base.copy(
                primary = colors.primary,
                onPrimary = colors.onPrimary,
                background = colors.paper,
                onBackground = colors.ink,
                surface = colors.paper,
                onSurface = colors.ink,
                onSurfaceVariant = colors.quiet,
                error = colors.error,
            ),
            typography = DiaryTypography,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.ink, content = content)
        }
    }
}

/** The language of the app, which can differ from the language of the phone. */
@Composable
fun currentLocale(): Locale = LocalConfiguration.current.locales[0]
