package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val UskoDarkColorScheme = darkColorScheme(
    primary = UskoCyan,
    onPrimary = UskoNavy,
    primaryContainer = UskoNavy,
    onPrimaryContainer = UskoLightBlue,
    secondary = UskoBlue,
    onSecondary = UskoTextPrimary,
    secondaryContainer = UskoBgElevated,
    onSecondaryContainer = UskoTextPrimary,
    tertiary = UskoTrackTextStart,
    background = UskoBgApp,
    onBackground = UskoTextPrimary,
    surface = UskoBgSurface,
    onSurface = UskoTextPrimary,
    surfaceVariant = UskoBgElevated,
    onSurfaceVariant = UskoTextSecondary,
    outline = UskoBorderStrong,
    outlineVariant = UskoBorderSubtle,
    error = UskoDanger
)

val UskoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun UskoEditTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UskoDarkColorScheme,
        typography = Typography,
        shapes = UskoShapes,
        content = content
    )
}
