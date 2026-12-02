package com.tasbi_master.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.components.OceanBackdrop
import com.tasbi_master.app.ui.components.TasbiCard
import com.tasbi_master.app.ui.components.TasbiIconButton
import com.tasbi_master.app.ui.theme.SystemBarIconAppearanceForTheme
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.theme.TasbiTheme

/**
 * Lightweight destination used by the M03 navigation shortcuts (statistics
 * and settings). Each screen is replaced by its real implementation in a
 * later milestone.
 *
 * [context] optionally names the counter a statistics screen was opened for.
 */
@Composable
fun ComingSoonScreen(
    title: String,
    milestone: String,
    description: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    context: String? = null
) {
    SystemBarIconAppearanceForTheme()

    OceanBackdrop(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TasbiSpacing.sm)
            ) {
                TasbiIconButton(
                    icon = painterResource(R.drawable.ic_arrow_back_24),
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            TasbiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 480.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = stringResource(R.string.milestone_coming, milestone),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(TasbiSpacing.sm))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(TasbiSpacing.sm))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (context != null) {
                    Spacer(modifier = Modifier.height(TasbiSpacing.md))
                    Text(
                        text = context,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Preview(name = "Coming soon - dark", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun ComingSoonDarkPreview() {
    TasbiTheme(darkTheme = true) {
        ComingSoonScreen(
            title = "Statistics",
            milestone = "M07",
            description = "Daily totals, streaks and lifetime charts.",
            onBack = {}
        )
    }
}

@Preview(name = "Coming soon - light", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun ComingSoonLightPreview() {
    TasbiTheme(darkTheme = false) {
        ComingSoonScreen(
            title = "Statistics",
            milestone = "M07",
            description = "Daily totals, streaks and lifetime charts.",
            onBack = {}
        )
    }
}
