package com.tasky.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = md_purple_primary,
    onPrimary = md_purple_onPrimary,
    primaryContainer = md_purple_primaryContainer,
    onPrimaryContainer = md_purple_onPrimaryContainer,
    secondary = md_purple_secondary,
    secondaryContainer = md_purple_secondaryContainer,
    tertiary = md_purple_tertiary,
    tertiaryContainer = md_purple_tertiaryContainer,
)

private val DarkColors = darkColorScheme(
    primary = md_dark_primary,
    onPrimary = md_dark_onPrimary,
    primaryContainer = md_dark_primaryContainer,
    onPrimaryContainer = md_dark_onPrimaryContainer,
    secondary = md_dark_secondary,
    secondaryContainer = md_dark_secondaryContainer,
    tertiary = md_dark_tertiary,
    tertiaryContainer = md_dark_tertiaryContainer,
)

/**
 * Material You theme. On Android 12+ the color scheme is derived from the user's
 * wallpaper (dynamic color); below that it falls back to the brand palette above.
 */
@Composable
fun TaskyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
