package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NoteSyncDarkColorScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E163B),
    onPrimaryContainer = ElectricIndigoLight,
    secondary = LuminousCyan,
    onSecondary = SlateAbyss,
    secondaryContainer = Color(0xFF0E253B),
    onSecondaryContainer = LuminousCyan,
    tertiary = EmeraldSuccess,
    onTertiary = SlateAbyss,
    tertiaryContainer = Color(0xFF0A2922),
    onTertiaryContainer = EmeraldSuccess,
    background = SlateAbyss,
    onBackground = ChalkWhite,
    surface = SlateSurface,
    onSurface = ChalkWhite,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = MutedSlate,
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant,
    error = RoseError,
    onError = Color.White,
    errorContainer = Color(0xFF31101C),
    onErrorContainer = Color(0xFFFDA4AF),
)

val LectraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LectraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NoteSyncDarkColorScheme,
        typography = LectraTypography,
        shapes = LectraShapes,
        content = content
    )
}
