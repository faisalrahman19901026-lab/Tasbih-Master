package com.tasbi_master.app.ui.theme

import android.view.View
import androidx.activity.compose.LocalActivity
import androidx.core.view.WindowCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView

/**
 * Matches the status/navigation bar icon brightness to the screen background.
 * Edge-to-edge drawing makes the app responsible for this contrast.
 */
@Composable
fun SystemBarIconAppearance(lightIcons: Boolean) {
    val view = LocalView.current
    val activity = LocalActivity.current
    val window = activity?.window

    if (view.isInEditMode || window == null) return

    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !lightIcons
            isAppearanceLightNavigationBars = !lightIcons
        }
    }
}

/** Uses the active Ocean scheme's background to decide the icon brightness. */
@Composable
fun SystemBarIconAppearanceForTheme() {
    val lightIcons = MaterialTheme.colorScheme.background.luminance() < 0.5f
    SystemBarIconAppearance(lightIcons = lightIcons)
}