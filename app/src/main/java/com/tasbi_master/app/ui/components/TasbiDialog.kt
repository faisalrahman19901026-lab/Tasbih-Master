package com.tasbi_master.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.theme.GlassSurface

/**
 * Glassmorphic confirmation dialog in the Ocean style.
 *
 * The platform already dims the screen behind the dialog, so the panel reuses
 * the standard glass fill instead of adding another scrim layer.
 */
@Composable
fun TasbiDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissLabel: String = stringResource(R.string.dialog_cancel),
    destructive: Boolean = false,
    dismissible: Boolean = true
) {
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassSurface(
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp),
                shape = MaterialTheme.shapes.extraLarge,
                contentPadding = PaddingValues(24.dp),
                // A dialog sits over busy content; raise the opacity so the
                // message stays readable while the glass highlight remains.
                underlay = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(
                            space = 8.dp,
                            alignment = Alignment.End
                        )
                    ) {
                        TasbiButton(
                            text = dismissLabel,
                            onClick = onDismiss,
                            style = TasbiButtonStyle.Quiet
                        )
                        TasbiButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            style = if (destructive) {
                                TasbiButtonStyle.Destructive
                            } else {
                                TasbiButtonStyle.Primary
                            }
                        )
                    }
                }
            }
        }
    }
}
