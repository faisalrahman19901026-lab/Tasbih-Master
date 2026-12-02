package com.tasbi_master.app.ui.screens.counter

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.components.OceanBackdrop
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiCard
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.components.TasbiTextField
import com.tasbi_master.app.ui.theme.SystemBarIconAppearanceForTheme
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.theme.TasbiTheme

/**
 * Add or edit a counter.
 *
 * Validation is local: the save action stays disabled until there is a name
 * and a target between 1 and 99,999. Editing preserves counts, rounds and the
 * running session timer because the view model only replaces the editable
 * fields.
 */
@Composable
fun CounterEditorScreen(
    isEditing: Boolean,
    name: String,
    arabicText: String,
    targetText: String,
    onNameChange: (String) -> Unit,
    onArabicChange: (String) -> Unit,
    onTargetChange: (String) -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    SystemBarIconAppearanceForTheme()

    val targetValue = targetText.toIntOrNull()
    val targetValid = targetValue != null &&
        targetValue >= MIN_TARGET &&
        targetValue <= MAX_TARGET
    val canSave = name.isNotBlank() && targetValid
    val showTargetError = targetText.isNotEmpty() && !targetValid

    OceanBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = TasbiSpacing.screenGutter,
                    end = TasbiSpacing.screenGutter,
                    top = TasbiSpacing.sm,
                    bottom = TasbiSpacing.lg
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = TasbiSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_arrow_back_24),
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack
                )
                Spacer(modifier = Modifier.width(TasbiSpacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            if (isEditing) {
                                R.string.editor_title_edit
                            } else {
                                R.string.editor_title_new
                            }
                        ),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            if (isEditing) {
                                R.string.editor_subtitle_edit
                            } else {
                                R.string.editor_subtitle_new
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(TasbiSpacing.lg))

            TasbiCard(modifier = Modifier.fillMaxWidth()) {
                TasbiTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = stringResource(R.string.editor_name_label),
                    placeholder = stringResource(R.string.editor_name_placeholder),
                    supportingText = stringResource(R.string.editor_name_helper),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    )
                )

                Spacer(modifier = Modifier.height(TasbiSpacing.lg))

                TasbiTextField(
                    value = arabicText,
                    onValueChange = onArabicChange,
                    label = stringResource(R.string.editor_arabic_label),
                    placeholder = stringResource(R.string.editor_arabic_placeholder),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None
                    )
                )

                Spacer(modifier = Modifier.height(TasbiSpacing.lg))

                TasbiTextField(
                    value = targetText,
                    onValueChange = { raw ->
                        onTargetChange(raw.filter { it.isDigit() }.take(5))
                    },
                    label = stringResource(R.string.editor_target_label),
                    placeholder = DEFAULT_TARGET.toString(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    supportingText = if (showTargetError) {
                        stringResource(R.string.editor_target_error)
                    } else {
                        stringResource(R.string.editor_target_helper)
                    },
                    isError = showTargetError
                )
            }

            Spacer(modifier = Modifier.height(TasbiSpacing.lg))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TasbiButton(
                    text = stringResource(R.string.editor_save),
                    onClick = onSave,
                    enabled = canSave,
                    modifier = Modifier.widthIn(min = 220.dp)
                )
            }

            if (isEditing) {
                Spacer(modifier = Modifier.height(TasbiSpacing.md))
                Text(
                    text = stringResource(R.string.editor_keeps_count_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = TasbiSpacing.md)
                )
            }
        }
    }
}

/**
 * Stateful editor entry point. Keeps the draft across configuration changes
 * and reports the final values only when the user saves.
 */
@Composable
fun CounterEditorRoute(
    editingId: String?,
    initialName: String,
    initialArabic: String,
    initialTarget: Int,
    onSave: (name: String, arabicText: String?, target: Int) -> Unit,
    onBack: () -> Unit
) {
    var name by rememberSaveable(editingId) { mutableStateOf(initialName) }
    var arabicText by rememberSaveable(editingId) { mutableStateOf(initialArabic) }
    var targetText by rememberSaveable(editingId) {
        mutableStateOf(initialTarget.coerceAtLeast(MIN_TARGET).toString())
    }

    CounterEditorScreen(
        isEditing = editingId != null,
        name = name,
        arabicText = arabicText,
        targetText = targetText,
        onNameChange = { name = it },
        onArabicChange = { arabicText = it },
        onTargetChange = { targetText = it },
        onSave = {
            val target = targetText.toIntOrNull() ?: DEFAULT_TARGET
            onSave(
                name.trim(),
                arabicText.trim().ifBlank { null },
                target.coerceIn(MIN_TARGET, MAX_TARGET)
            )
        },
        onBack = onBack
    )
}

private const val MIN_TARGET = 1
private const val MAX_TARGET = 1_000_000
private const val DEFAULT_TARGET = 33

@Preview(name = "Counter editor - Ocean dark", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun CounterEditorDarkPreview() {
    TasbiTheme(darkTheme = true) {
        CounterEditorScreen(
            isEditing = true,
            name = "SubhanAllah",
            arabicText = "سُبْحَانَ ٱللَّٰهِ",
            targetText = "33",
            onNameChange = {},
            onArabicChange = {},
            onTargetChange = {},
            onSave = {},
            onBack = {}
        )
    }
}

@Preview(name = "Counter editor - Ocean light", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun CounterEditorLightPreview() {
    TasbiTheme(darkTheme = false) {
        CounterEditorScreen(
            isEditing = false,
            name = "",
            arabicText = "",
            targetText = "33",
            onNameChange = {},
            onArabicChange = {},
            onTargetChange = {},
            onSave = {},
            onBack = {}
        )
    }
}
