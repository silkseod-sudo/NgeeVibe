package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NgeeDarkColorScheme = darkColorScheme(
    primary = NgeeIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E2240),
    onPrimaryContainer = NgeeIndigoLight,
    secondary = NgeePink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF35192B),
    onSecondaryContainer = Color(0xFFF9A8D4),
    tertiary = NgeeLime,
    onTertiary = Color(0xFF111805),
    background = NgeeBg,
    onBackground = NgeeText,
    surface = NgeeSurface,
    onSurface = NgeeText,
    surfaceVariant = NgeeSurfaceElevated,
    onSurfaceVariant = NgeeMuted,
    outline = NgeeBorder,
    outlineVariant = Color(0x14FFFFFF),
    error = NgeeDanger,
    onError = Color.White,
    errorContainer = NgeeDangerContainer,
    onErrorContainer = Color(0xFFFECACA),
)

private val NgeeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NgeeVibeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NgeeDarkColorScheme,
        typography = NgeeVibeTypography,
        shapes = NgeeShapes,
        content = content,
    )
}
