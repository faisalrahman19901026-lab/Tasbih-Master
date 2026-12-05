package com.tasbi_master.app.ui.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiButtonStyle
import com.tasbi_master.app.ui.components.TasbiCard
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.theme.LANGUAGE_BENGALI
import com.tasbi_master.app.ui.theme.LANGUAGE_ENGLISH
import com.tasbi_master.app.ui.theme.TasbiSpacing

/**
 * First-launch / post-clear-data language selection popup, shown right after
 * the sign-in (Welcome) step.
 *
 * - The two options use the exact labels from the existing Language setting:
 *   "English (International)" and "Bengali (বাংলা)".
 * - Choosing an option applies it immediately via the same DataStore key the
 *   Language screen uses, and records the completion flag.
 * - The `X` button, an outside tap, or system back all default to English and
 *   record the completion flag, so the popup never re-appears afterwards.
 */
@Composable
fun LanguageIntroPopup(
    onDismissToEnglish: () -> Unit,
    onLanguageSelected: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismissToEnglish,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TasbiCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TasbiSpacing.screenGutter)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.language_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_close_24),
                    contentDescription = stringResource(R.string.dialog_cancel),
                    onClick = onDismissToEnglish
                )
            }
            Spacer(modifier = Modifier.height(TasbiSpacing.xs))
            Text(
                text = stringResource(R.string.language_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(TasbiSpacing.md))
            TasbiButton(
                text = stringResource(R.string.language_name_english),
                onClick = { onLanguageSelected(LANGUAGE_ENGLISH) },
                style = TasbiButtonStyle.Glass,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(TasbiSpacing.sm))
            TasbiButton(
                text = stringResource(R.string.language_name_bengali),
                onClick = { onLanguageSelected(LANGUAGE_BENGALI) },
                style = TasbiButtonStyle.Glass,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
