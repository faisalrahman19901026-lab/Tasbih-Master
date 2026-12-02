package com.tasbi_master.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbi_master.app.ui.theme.LocalGlassColors

/**
 * Glass-morphic single-line text input used by the counter editor and the
 * list search bar. It keeps the Ocean surface language instead of pulling in
 * the default Material outlined field chrome.
 */
@Composable
fun TasbiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    singleLine: Boolean = true,
    textAlign: TextAlign = TextAlign.Start,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalGlassColors.current
    val shape = RoundedCornerShape(20.dp)
    val textStyle = MaterialTheme.typography.bodyLarge.copy(
        color = scheme.onSurface,
        textAlign = textAlign
    )

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            letterSpacing = 1.2.sp
        )
        Spacer(modifier = Modifier.height(6.dp))

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            cursorBrush = SolidColor(scheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(glass.fill)
                .border(
                    width = 1.dp,
                    color = if (isError) scheme.error else glass.border,
                    shape = shape
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(
                                color = scheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        )
                    }
                    innerTextField()
                }
            }
        )

        if (supportingText != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isError) {
                    scheme.error
                } else {
                    scheme.onSurfaceVariant.copy(alpha = 0.8f)
                },
                letterSpacing = 0.4.sp
            )
        }
    }
}
