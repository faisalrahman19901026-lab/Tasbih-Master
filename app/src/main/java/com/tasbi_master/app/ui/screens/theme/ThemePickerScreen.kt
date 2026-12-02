package com.tasbi_master.app.ui.screens.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasbi_master.app.R
import com.tasbi_master.app.core.model.ThemeMode
import com.tasbi_master.app.ui.components.OceanBackdrop
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiButtonStyle
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.theme.SystemBarIconAppearanceForTheme
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.theme.ThemeViewModel

@Composable
fun ThemePickerScreen(
    themeViewModel: ThemeViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    SystemBarIconAppearanceForTheme()
    val colorTheme by themeViewModel.colorTheme.collectAsStateWithLifecycle()
    val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()

    val themeChoices = listOf(
        "ocean" to R.string.theme_ocean,
        "sunset" to R.string.theme_sunset,
        "forest" to R.string.theme_forest,
        "lavender" to R.string.theme_lavender,
        "slate" to R.string.theme_slate
    )

    OceanBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = TasbiSpacing.screenGutter,
                    end = TasbiSpacing.screenGutter,
                    top = TasbiSpacing.sm,
                    bottom = TasbiSpacing.lg
                )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_arrow_back_24),
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(TasbiSpacing.sm))
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            Text(
                text = stringResource(R.string.theme_colour_theme),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(TasbiSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
                themeChoices.forEach { (key, labelRes) ->
                    TasbiButton(
                        text = stringResource(labelRes),
                        onClick = { themeViewModel.setColorTheme(key) },
                        style = if (colorTheme == key) TasbiButtonStyle.Primary else TasbiButtonStyle.Glass,
                        modifier = Modifier.padding(TasbiSpacing.xs)
                    )
                }
            }

            Spacer(modifier = Modifier.height(TasbiSpacing.lg))
            Text(
                text = stringResource(R.string.theme_brightness),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(TasbiSpacing.sm))
            Row(horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)) {
                ThemeMode.entries.forEach { mode ->
                    val labelRes = when (mode) {
                        ThemeMode.SYSTEM -> R.string.theme_mode_system
                        ThemeMode.LIGHT -> R.string.theme_mode_light
                        ThemeMode.DARK -> R.string.theme_mode_dark
                    }
                    TasbiButton(
                        text = stringResource(labelRes),
                        onClick = { themeViewModel.setThemeMode(mode) },
                        style = if (themeMode == mode) TasbiButtonStyle.Primary else TasbiButtonStyle.Glass
                    )
                }
            }
        }
    }
}
