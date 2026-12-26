package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val QuadDocLightColorScheme = lightColorScheme(
    primary = SapphirePrimary,
    onPrimary = Color.White,
    primaryContainer = SapphireContainerLight,
    onPrimaryContainer = OnSapphireContainerLight,
    secondary = SlateSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = SlateContainerLight,
    onSecondaryContainer = InkLight,
    tertiary = GoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainerLight,
    onTertiaryContainer = Color(0xFF451A03),
    background = CanvasLight,
    onBackground = InkLight,
    surface = SheetLight,
    onSurface = InkLight,
    surfaceVariant = SheetSubtleLight,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = SheetLight,
    surfaceContainerLow = CanvasLight,
    surfaceContainer = SheetSubtleLight,
    surfaceContainerHigh = SheetHighLight,
    surfaceContainerHighest = SlateContainerLight,
    outline = OutlineLight,
    outlineVariant = OutlineSubtleLight,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val QuadDocDarkColorScheme = darkColorScheme(
    primary = SapphirePrimaryDark,
    onPrimary = OnSapphireDark,
    primaryContainer = SapphireContainerDark,
    onPrimaryContainer = OnSapphireContainerDark,
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = InkDark,
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = CanvasDark,
    onBackground = InkDark,
    surface = SheetDark,
    onSurface = InkDark,
    surfaceVariant = SheetSubtleDark,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = CanvasDark,
    surfaceContainerLow = SheetDark,
    surfaceContainer = SheetSubtleDark,
    surfaceContainerHigh = SheetHighDark,
    surfaceContainerHighest = Color(0xFF2D3E63),
    outline = OutlineDark,
    outlineVariant = OutlineSubtleDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFEE2E2),
)

val QuadDocShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun QuadDocTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) QuadDocDarkColorScheme else QuadDocLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuadDocTypography,
        shapes = QuadDocShapes,
        content = content,
    )
}
