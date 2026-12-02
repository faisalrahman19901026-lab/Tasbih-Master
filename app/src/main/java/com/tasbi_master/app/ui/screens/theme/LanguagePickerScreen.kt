package com.tasbi_master.app.ui.screens.theme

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.components.OceanBackdrop
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiButtonStyle
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.theme.LANGUAGE_BENGALI
import com.tasbi_master.app.ui.theme.LANGUAGE_ENGLISH
import com.tasbi_master.app.ui.theme.SystemBarIconAppearanceForTheme
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.theme.ThemeViewModel

@Composable
fun LanguagePickerScreen(
    themeViewModel: ThemeViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    SystemBarIconAppearanceForTheme()
    val language by themeViewModel.language.collectAsStateWithLifecycle()

    // Only English (International) and Bengali (বাংলা) are offered. The
    // language names themselves are deliberately not translated, so the user
    // can always recognise their own language in the list.
    val choices = listOf(
        LANGUAGE_ENGLISH to stringResource(R.string.language_name_english),
        LANGUAGE_BENGALI to stringResource(R.string.language_name_bengali)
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
                    text = stringResource(R.string.language_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            Text(
                text = stringResource(R.string.language_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(TasbiSpacing.sm))

            choices.forEach { (code, label) ->
                TasbiButton(
                    text = label,
                    onClick = { themeViewModel.setLanguage(code) },
                    style = if (language == code) TasbiButtonStyle.Primary else TasbiButtonStyle.Glass
                )
                Spacer(modifier = Modifier.height(TasbiSpacing.xs))
            }
        }
    }
}
