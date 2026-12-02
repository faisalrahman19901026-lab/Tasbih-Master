package com.tasbi_master.app.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tasbi_master.app.ui.theme.LocalGlassColors

/** Visual weight of a TASBI button. */
enum class TasbiButtonStyle {
    /** Filled accent button for the primary action on a screen. */
    Primary,

    /** Frosted glass button for secondary actions. */
    Glass,

    /** Border-only button for low-emphasis actions. */
    Quiet,

    /** Error-tinted button for destructive confirmations. */
    Destructive
}

private val PillShape: Shape = RoundedCornerShape(percent = 50)

private data class TasbiButtonColors(
    val container: Brush?,
    val content: Color,
    val border: Color?
)

@Composable
private fun tasbiButtonColors(style: TasbiButtonStyle): TasbiButtonColors {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalGlassColors.current

    return when (style) {
        TasbiButtonStyle.Primary -> TasbiButtonColors(
            container = SolidColor(scheme.primary),
            content = scheme.onPrimary,
            border = null
        )

        TasbiButtonStyle.Glass -> TasbiButtonColors(
            container = glass.fill,
            content = scheme.onSurface,
            border = glass.border
        )

        TasbiButtonStyle.Quiet -> TasbiButtonColors(
            container = null,
            content = scheme.onSurfaceVariant,
            border = scheme.outlineVariant.copy(alpha = 0.55f)
        )

        TasbiButtonStyle.Destructive -> TasbiButtonColors(
            container = SolidColor(scheme.error),
            content = scheme.onError,
            border = null
        )
    }
}

/**
 * The standard TASBI pill button. Text-first, 48 dp minimum touch target and
 * a single restrained ripple — no blur or entrance animation.
 */
@Composable
fun TasbiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TasbiButtonStyle = TasbiButtonStyle.Primary,
    enabled: Boolean = true,
    icon: Painter? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
) {
    val colors = tasbiButtonColors(style)
    val interactionSource = remember { MutableInteractionSource() }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .then(colors.container?.let { Modifier.background(it, PillShape) } ?: Modifier)
            .then(colors.border?.let { Modifier.border(1.dp, it, PillShape) } ?: Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = colors.content,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.content
        )
    }
}

/** Circular icon-only variant used for navigation and count controls. */
@Composable
fun TasbiIconButton(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: TasbiButtonStyle = TasbiButtonStyle.Glass,
    size: Dp = 48.dp,
    enabled: Boolean = true
) {
    val colors = tasbiButtonColors(style)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .clip(CircleShape)
            .then(colors.container?.let { Modifier.background(it, CircleShape) } ?: Modifier)
            .then(colors.border?.let { Modifier.border(1.dp, it, CircleShape) } ?: Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = colors.content,
            modifier = Modifier.size(size * 0.46f)
        )
    }
}
