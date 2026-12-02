package com.tasbi_master.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Colours that define a frosted-glass panel on top of the ocean backdrop.
 */
@Immutable
data class GlassColors(
    val fill: Brush,
    val border: Color,
    val glow: Color
)

val LocalGlassColors = staticCompositionLocalOf {
    GlassDefaults.colors(darkTheme = true)
}

object GlassDefaults {
    val Shape: Shape = RoundedCornerShape(28.dp)
    val ContentPadding = PaddingValues(24.dp)

    fun colors(darkTheme: Boolean): GlassColors = if (darkTheme) {
        GlassColors(
            fill = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.White.copy(alpha = 0.05f)
                )
            ),
            border = Color.White.copy(alpha = 0.22f),
            glow = Lagoon.copy(alpha = 0.30f)
        )
    } else {
        GlassColors(
            fill = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.38f)
                )
            ),
            border = Color.White.copy(alpha = 0.85f),
            glow = OceanWave.copy(alpha = 0.20f)
        )
    }
}

/**
 * A translucent, lightly bordered surface with a soft accent glow.
 *
 * This is the single building block for the glassmorphic look: the backdrop
 * (or a blurred accent bloom) shows through the fill while the border keeps
 * the panel legible.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = GlassDefaults.Shape,
    contentPadding: PaddingValues = GlassDefaults.ContentPadding,
    underlay: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassColors.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(underlay, shape)
            .background(glass.fill)
            .border(width = 1.dp, color = glass.border, shape = shape)
            .padding(contentPadding),
        content = content
    )
}
