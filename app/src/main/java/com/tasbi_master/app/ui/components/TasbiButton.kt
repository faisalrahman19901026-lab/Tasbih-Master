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

/**
 * Optional per-call colour overrides for [TasbiButton].
 *
 * Every field is nullable: `null` keeps the shared theme colour. The
 * `disabled*` fields let a screen provide a readable disabled label instead of
 * relying only on the default overall fade, which can wash the text out on a
 * light background.
 */
data class TasbiButtonColorsOverride(
    val container: Color? = null,
    val content: Color? = null,
    val border: Color? = null,
    val disabledContainer: Color? = null,
    val disabledContent: Color? = null,
    val disabledBorder: Color? = null
)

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
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    colorsOverride: TasbiButtonColorsOverride? = null
) {
    val baseColors = tasbiButtonColors(style)
    val interactionSource = remember { MutableInteractionSource() }

    val containerBrush: Brush? = if (enabled) {
        colorsOverride?.container?.let { SolidColor(it) } ?: baseColors.container
    } else {
        colorsOverride?.disabledContainer?.let { SolidColor(it) } ?: baseColors.container
    }
    val contentColor: Color = if (enabled) {
        colorsOverride?.content ?: baseColors.content
    } else {
        colorsOverride?.disabledContent ?: baseColors.content
    }
    val borderColor: Color? = if (enabled) {
        colorsOverride?.border ?: baseColors.border
    } else {
        colorsOverride?.disabledBorder ?: baseColors.border
    }
    // An explicit disabled label already reads as "disabled"; fading the whole
    // row on top of it would wash the text out.
    val hasExplicitDisabledLabel = !enabled && colorsOverride?.disabledContent != null
    val rowAlpha = if (enabled || hasExplicitDisabledLabel) 1f else 0.7f

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(PillShape)
            .then(containerBrush?.let { Modifier.background(it, PillShape) } ?: Modifier)
            .then(borderColor?.let { Modifier.border(1.dp, it, PillShape) } ?: Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .graphicsLayer { alpha = rowAlpha }
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (icon != null) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor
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
            .graphicsLayer { alpha = if (enabled) 1f else 0.7f },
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
