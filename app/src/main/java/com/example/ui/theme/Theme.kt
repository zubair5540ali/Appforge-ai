package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AppForgeExtras(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassBorder: Color,
    val goldAccent: Color,
    val goldSubtle: Color,
    val violetGlow: Color,
    val primaryGradient: Brush,
    val goldGradient: Brush,
    val heroScrim: Brush,
    val codeBackground: Color,
)

val LocalAppForgeExtras = staticCompositionLocalOf {
    AppForgeExtras(
        isDark = true,
        glassSurface = GlassSurfaceDark,
        glassBorder = GlassBorderDark,
        goldAccent = ChampagneGold,
        goldSubtle = ChampagneGold.copy(alpha = 0.14f),
        violetGlow = ElectricVioletBright,
        primaryGradient = Brush.linearGradient(listOf(ElectricViolet, ElectricVioletBright, IndigoGlow)),
        goldGradient = Brush.linearGradient(listOf(RichGold, ChampagneGold)),
        heroScrim = Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack)),
        codeBackground = Color(0xFF0A0815),
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ElectricVioletBright,
    onPrimary = Color.White,
    primaryContainer = RoyalPurpleDeep,
    onPrimaryContainer = TextPrimaryDark,
    secondary = ChampagneGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = RoyalPurpleMid,
    onSecondaryContainer = ChampagneGold,
    tertiary = IndigoGlow,
    onTertiary = Color.White,
    background = ObsidianBlack,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = GlassBorderDark,
    error = CrimsonError,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalPurpleLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = RoyalPurpleDeep,
    secondary = AmberGoldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = AmberGoldDark,
    tertiary = RoyalVioletLightSecondary,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = TextPrimaryLight,
    surface = AlabasterSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = AlabasterElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = GlassBorderLight,
    error = CrimsonError,
    onError = Color.White,
)

private val AppForgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AppForgeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extras = if (darkTheme) {
        AppForgeExtras(
            isDark = true,
            glassSurface = GlassSurfaceDark,
            glassBorder = GlassBorderDark,
            goldAccent = ChampagneGold,
            goldSubtle = ChampagneGold.copy(alpha = 0.14f),
            violetGlow = ElectricVioletBright,
            primaryGradient = Brush.linearGradient(listOf(ElectricViolet, ElectricVioletBright, IndigoGlow)),
            goldGradient = Brush.linearGradient(listOf(RichGold, ChampagneGold)),
            heroScrim = Brush.verticalGradient(listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.92f))),
            codeBackground = Color(0xFF0A0815),
        )
    } else {
        AppForgeExtras(
            isDark = false,
            glassSurface = GlassSurfaceLight,
            glassBorder = GlassBorderLight,
            goldAccent = AmberGoldDark,
            goldSubtle = RichGold.copy(alpha = 0.15f),
            violetGlow = RoyalPurpleLightPrimary,
            primaryGradient = Brush.linearGradient(listOf(RoyalPurpleLightPrimary, ElectricViolet, IndigoGlow)),
            goldGradient = Brush.linearGradient(listOf(AmberGoldDark, RichGold)),
            heroScrim = Brush.verticalGradient(listOf(Color.Transparent, AlabasterBg.copy(alpha = 0.92f))),
            codeBackground = Color(0xFF141026),
        )
    }

    CompositionLocalProvider(LocalAppForgeExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppForgeTypography,
            shapes = AppForgeShapes,
            content = content,
        )
    }
}
