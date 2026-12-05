package com.tasbi_master.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * "Ocean" brand palette for TASBI.
 *
 * Deep sea blues carry the surfaces, seafoam and lagoon accents carry
 * highlights, and a warm sun glow is reserved for tertiary emphasis.
 */
val OceanAbyss = Color(0xFF03131F)
val OceanDeep = Color(0xFF072A3F)
val OceanMid = Color(0xFF0E4560)
val OceanTide = Color(0xFF146B8C)
val OceanWave = Color(0xFF2A9DBF)
val OceanSpray = Color(0xFF6FD8DD)
val Seafoam = Color(0xFF9BEDE2)
val OceanMist = Color(0xFFD8F4F8)
val FoamWhite = Color(0xFFF3FCFE)

val Lagoon = Color(0xFF3ED6C4)
val SunGlow = Color(0xFFFFC98A)
val Coral = Color(0xFFFF8E7A)

/**
 * Ocean Dark accent: applied only when the active theme is Ocean Dark
 * (or System resolving to dark under Ocean). Solid/filled controls, the
 * Arabic dhikr text and the About GitHub link pick it up via
 * [androidx.compose.material3.ColorScheme.primary], with [OceanDarkOnAccent]
 * as the crisp on-accent label colour.
 */
val OceanDarkAccent = Color(0xFF83DFE9)
val OceanDarkOnAccent = Color(0xFF023C4D)

val Pearl = Color(0xFFEAF7FB)
val SlateBlue = Color(0xFF9FBECB)
val DeepNavy = Color(0xFF06202F)
val InkBlue = Color(0xFF0A3448)

/** Backdrop brushes used behind the translucent glass surfaces. */
object OceanGradients {
    val Dark: Brush = Brush.verticalGradient(
        colors = listOf(OceanAbyss, OceanDeep, OceanMid)
    )

    val Light: Brush = Brush.verticalGradient(
        colors = listOf(FoamWhite, OceanMist, Color(0xFFB9E4EE))
    )
}

