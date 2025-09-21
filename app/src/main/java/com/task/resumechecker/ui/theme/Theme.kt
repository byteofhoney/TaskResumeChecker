package com.task.resumechecker.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightBrownColorScheme = lightColorScheme(
    primary = BrownPrimary,
    onPrimary = BrownOnPrimary,
    secondary = BrownSecondary,
    onSecondary = BrownOnSecondary,
    surface = BrownSurface,
    onSurface = BrownOnSurface,
    background = BrownBackground,
    onBackground = BrownOnSurface
)

private val DarkBrownColorScheme = darkColorScheme(
    primary = DarkBrownPrimary,
    onPrimary = DarkBrownOnPrimary,
    secondary = DarkBrownSecondary,
    onSecondary = DarkBrownOnSecondary,
    surface = DarkBrownSurface,
    onSurface = DarkBrownOnSurface,
    background = DarkBrownBackground,
    onBackground = DarkBrownOnSurface
)

@Composable
fun ResumeCheckerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        darkTheme -> DarkBrownColorScheme
        else -> LightBrownColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.primary.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}