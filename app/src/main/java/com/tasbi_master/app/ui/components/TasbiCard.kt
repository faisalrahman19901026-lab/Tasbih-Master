package com.tasbi_master.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import com.tasbi_master.app.ui.theme.GlassDefaults
import com.tasbi_master.app.ui.theme.GlassSurface

/**
 * A glass panel with the standard content slot for TASBI screens.
 *
 * It is a thin wrapper over [GlassSurface] so screens share the same corner
 * radius, padding and border instead of re-declaring them. When [onClick] is
 * set the whole card becomes a single button; nested buttons still win.
 */
@Composable
fun TasbiCard(
    modifier: Modifier = Modifier,
    shape: Shape = GlassDefaults.Shape,
    contentPadding: PaddingValues = GlassDefaults.ContentPadding,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier
                    .clip(shape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = onClickLabel,
                        onClick = onClick
                    )
            } else {
                Modifier
            }
        ),
        shape = shape,
        contentPadding = contentPadding
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}
