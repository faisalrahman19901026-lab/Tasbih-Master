package com.tasbi_master.app.ui.theme

import android.app.Application
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/** Backdrop brush behind all screens, matching the active light/dark scheme. */
val LocalOceanBackdrop = staticCompositionLocalOf { OceanGradients.Dark }

val OceanDarkColorScheme = darkColorScheme(
    primary = OceanSpray,
    onPrimary = OceanAbyss,
    primaryContainer = OceanTide,
    onPrimaryContainer = OceanMist,
    secondary = Color(0xFF34D399), // Vibrant green accent for dark mode
    onSecondary = Color(0xFF6EE7B7), // Light tint for secondary
    secondaryContainer = Color(0xFF064E3B), // Dark container for secondary
    onSecondaryContainer = Color(0xFFD1FAE5), // Light on secondary container
    tertiary = SunGlow,
    onTertiary = DeepNavy,
    tertiaryContainer = Color(0xFF5C4425),
    onTertiaryContainer = Color(0xFFFFE2B8),
    background = OceanAbyss,
    onBackground = Pearl,
    surface = OceanDeep,
    onSurface = Pearl,
    surfaceVariant = InkBlue,
    onSurfaceVariant = SlateBlue,
    surfaceContainerLowest = OceanAbyss,
    surfaceContainerLow = Color(0xFF052031),
    surfaceContainer = OceanDeep,
    surfaceContainerHigh = InkBlue,
    surfaceContainerHighest = Color(0xFF0E3D54),
    surfaceBright = OceanMid,
    surfaceDim = OceanAbyss,
    outline = Color(0xFF4F7E92),
    outlineVariant = Color(0xFF2A5568),
    error = Coral,
    onError = OceanAbyss,
    errorContainer = Color(0xFF7A2E22),
    onErrorContainer = Color(0xFFFFDAD3),
    inverseSurface = Pearl,
    inverseOnSurface = OceanDeep,
    inversePrimary = OceanTide,
    scrim = Color.Black
)

val OceanLightColorScheme = lightColorScheme(
    primary = OceanTide,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBEE9F5),
    onPrimaryContainer = Color(0xFF00343F),
    secondary = Color(0xFF1E7F6E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFAEF1E4),
    onSecondaryContainer = Color(0xFF00382F),
    tertiary = Color(0xFF8A5A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDB0),
    onTertiaryContainer = Color(0xFF2A1700),
    background = FoamWhite,
    onBackground = DeepNavy,
    surface = Color.White,
    onSurface = DeepNavy,
    surfaceVariant = Color(0xFFD3E8EF),
    onSurfaceVariant = Color(0xFF3F5661),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0FAFD),
    surfaceContainer = Color(0xFFE8F6FA),
    surfaceContainerHigh = Color(0xFFE1F1F6),
    surfaceContainerHighest = Color(0xFFDAEEF4),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFC7DDE5),
    outline = Color(0xFF6E8792),
    outlineVariant = Color(0xFFBFD6DF),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = DeepNavy,
    inverseOnSurface = FoamWhite,
    inversePrimary = OceanSpray,
    scrim = Color.Black
)

/**
 * TASBI's Ocean theme. Dynamic colour is intentionally disabled so the
 * glassmorphic brand palette stays consistent on every device.
 */
@Composable
fun TasbiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorTheme: String = "ocean",
    fontFamily: FontFamily = FontFamily.Default,
    content: @Composable () -> Unit
) {
    val colorScheme = tasbiColorScheme(colorTheme, darkTheme)
    val backdrop: Brush = if (darkTheme) OceanGradients.Dark else OceanGradients.Light
    val typography = TasbiTypography(fontFamily)

    CompositionLocalProvider(
        LocalOceanBackdrop provides backdrop,
        LocalGlassColors provides GlassDefaults.colors(darkTheme)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = TasbiShapes,
            content = content
        )
    }
}

data class ThemeSeed(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color
)

private val themeSeeds = mapOf(
    "ocean" to ThemeSeed(OceanTide, Lagoon, SunGlow),
    "sunset" to ThemeSeed(Color(0xFFE07A5F), Color(0xFFF2CC8F), Color(0xFF3D405B)),
    "forest" to ThemeSeed(Color(0xFF2D6A4F), Color(0xFF34D399), Color(0xFF6EE7B7)),
    "lavender" to ThemeSeed(Color(0xFF7B68EE), Color(0xFFD8BFD8), Color(0xFFE6E6FA)),
    "slate" to ThemeSeed(Color(0xFF607D8B), Color(0xFFB0BEC5), Color(0xFFECEFF1))
)

fun tasbiColorScheme(theme: String, dark: Boolean): ColorScheme {
    val base = if (dark) OceanDarkColorScheme else OceanLightColorScheme
    val seed = themeSeeds[theme] ?: themeSeeds.getValue("ocean")
    val scheme = base.copy(
        primary = seed.primary,
        secondary = seed.secondary,
        tertiary = seed.tertiary
    )
    // Ocean Dark (and System resolving to dark under Ocean) gets the
    // dedicated seafoam accent on solid/filled controls and the Arabic dhikr
    // text. Light, System-Light and every other colour theme are untouched.
    return if (theme == "ocean" && dark) {
        scheme.copy(
            primary = OceanDarkAccent,
            onPrimary = OceanDarkOnAccent
        )
    } else {
        scheme
    }
}