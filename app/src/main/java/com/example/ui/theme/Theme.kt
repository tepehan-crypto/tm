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
    primary = TepehanCobalt,
    onPrimary = Color.White,
    primaryContainer = TepehanSkyContainer,
    onPrimaryContainer = TepehanOnSkyContainer,
    secondary = ApricotGold,
    onSecondary = Color.White,
    secondaryContainer = ApricotContainer,
    onSecondaryContainer = OnApricotContainer,
    tertiary = ValleyEmerald,
    onTertiary = Color.White,
    tertiaryContainer = ValleyEmeraldContainer,
    onTertiaryContainer = Color(0xFF0A3824),
    background = LimestoneLight,
    onBackground = InkCharcoal,
    surface = LimestoneSurface,
    onSurface = InkCharcoal,
    surfaceVariant = LimestoneVariant,
    onSurfaceVariant = MutedSlate,
    outline = SubtleOutline,
    outlineVariant = Color(0xFFE7E3DA)
)

private val DarkColorScheme = darkColorScheme(
    primary = TepehanCobaltLight,
    onPrimary = Color(0xFF04224A),
    primaryContainer = TepehanCobaltDark,
    onPrimaryContainer = Color(0xFFDCE9FF),
    secondary = ApricotAmber,
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = Color(0xFF5D3400),
    onSecondaryContainer = ApricotContainer,
    tertiary = Color(0xFF6DD4A4),
    onTertiary = Color(0xFF053822),
    tertiaryContainer = Color(0xFF155237),
    onTertiaryContainer = ValleyEmeraldContainer,
    background = ObsidianDark,
    onBackground = LightSandText,
    surface = ObsidianSurface,
    onSurface = LightSandText,
    surfaceVariant = ObsidianVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    outlineVariant = Color(0xFF263044)
)

val TepehanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TepehanMedyaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TepehanTypography,
        shapes = TepehanShapes,
        content = content
    )
}
