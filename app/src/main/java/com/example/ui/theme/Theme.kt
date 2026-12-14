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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberSecondaryContainer,
    onSecondaryContainer = AmberOnSecondaryContainer,
    tertiary = SlateTertiary,
    onTertiary = SlateOnTertiary,
    tertiaryContainer = SlateTertiaryContainer,
    onTertiaryContainer = SlateOnTertiaryContainer,
    background = IvoryBackground,
    onBackground = CharcoalOnBackground,
    surface = IvorySurface,
    onSurface = CharcoalOnBackground,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = Color(0xFF424844),
    surfaceContainerLow = WarmSurfaceContainer,
    outline = SageOutline,
    outlineVariant = SoftOutlineVariant,
    error = SemanticError
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldPrimaryContainer,
    onPrimaryContainer = DarkEmeraldOnPrimaryContainer,
    secondary = DarkAmberSecondary,
    onSecondary = Color(0xFF462800),
    secondaryContainer = DarkAmberSecondaryContainer,
    onSecondaryContainer = Color(0xFFFFE0B8),
    tertiary = Color(0xFF96CCF8),
    onTertiary = Color(0xFF00344E),
    background = DarkBackground,
    onBackground = Color(0xFFE5EAE6),
    surface = DarkSurface,
    onSurface = Color(0xFFE5EAE6),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFC2C9C4),
    outline = Color(0xFF8B938D),
    error = Color(0xFFF2B8B5)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun RaporDigitalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
