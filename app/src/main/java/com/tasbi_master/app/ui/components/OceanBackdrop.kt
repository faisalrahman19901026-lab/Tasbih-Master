package com.tasbi_master.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tasbi_master.app.ui.theme.Lagoon
import com.tasbi_master.app.ui.theme.LocalOceanBackdrop
import com.tasbi_master.app.ui.theme.OceanWave

/**
 * The shared Ocean backdrop: a cheap vertical gradient plus two static radial
 * blooms that give the glass surfaces something to refract.
 *
 * Gradients are used instead of blur so there are no clipped RenderEffect
 * edges and no per-frame GPU cost.
 */
@Composable
fun OceanBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LocalOceanBackdrop.current)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 110.dp, y = (-90).dp)
                .size(340.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Lagoon.copy(alpha = 0.30f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-120).dp, y = 140.dp)
                .size(360.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(OceanWave.copy(alpha = 0.26f), Color.Transparent)
                    ),
                    CircleShape
                )
        )

        content()
    }
}
