package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = TealMintDeep,
    onPrimary = Color.White,
    primaryContainer = TealMintSoft,
    onPrimaryContainer = Color(0xFF04523E),
    secondary = NavyBrand,
    onSecondary = Color.White,
    secondaryContainer = NavyContainerLight,
    onSecondaryContainer = NavyBrand,
    tertiary = GoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = CanvasLight,
    onBackground = InkCharcoal,
    surface = CardLight,
    onSurface = InkCharcoal,
    surfaceVariant = ElevatedLight,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = CardLight,
    surfaceContainerLow = CanvasLight,
    surfaceContainer = ElevatedLight,
    surfaceContainerHigh = ElevatedHighLight,
    surfaceContainerHighest = BorderLight,
    outline = BorderStrongLight,
    outlineVariant = BorderLight,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColorScheme = darkColorScheme(
    primary = TealMint,
    onPrimary = OnTealDark,
    primaryContainer = TealMintDarkContainer,
    onPrimaryContainer = Color(0xFF6EE7B7),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = NavyContainerDark,
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = GoldAccent,
    onTertiary = Color(0xFF2D1A00),
    tertiaryContainer = Color(0xFF3B2809),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianSurfaceContainer,
    onSurfaceVariant = ObsidianInkMuted,
    surfaceContainerLowest = ObsidianSurfaceLowest,
    surfaceContainerLow = ObsidianBg,
    surfaceContainer = ObsidianSurfaceContainer,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianBorderStrong,
    outlineVariant = ObsidianBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainerDark,
    onErrorContainer = Color(0xFFFCA5A5),
)

val QuadDocShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun QuadDocTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = QuadDocTypography,
            shapes = QuadDocShapes,
            content = content,
        )
    }
}
