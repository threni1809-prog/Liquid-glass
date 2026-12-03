package com.example.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val GlassDarkColorScheme = darkColorScheme(
    primary = GlassCyan,
    onPrimary = Color(0xFF001F2E),
    secondary = GlassIndigo,
    onSecondary = Color.White,
    tertiary = GlassGreen,
    background = Color(0xFF070A14),
    onBackground = GlassInkLight,
    surface = GlassSurfaceDark,
    onSurface = GlassInkLight,
    surfaceVariant = Color(0xFF192036),
    onSurfaceVariant = GlassInkMuted,
    error = GlassCoral
)

@Composable
fun GlassLauncherTheme(
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current)
    } else {
        GlassDarkColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
