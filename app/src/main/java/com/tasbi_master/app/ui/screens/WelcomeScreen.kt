package com.tasbi_master.app.ui.screens

import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.tasbi_master.app.R
import com.tasbi_master.app.core.model.SyncChoice
import com.tasbi_master.app.core.policy.LegalDocuments
import com.tasbi_master.app.ui.components.TasbiButton
import com.tasbi_master.app.ui.components.TasbiButtonColorsOverride
import com.tasbi_master.app.ui.components.TasbiButtonStyle
import com.tasbi_master.app.ui.components.TasbiCard
import com.tasbi_master.app.ui.theme.SystemBarIconAppearance
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.viewmodel.SettingsViewModel

/** Link annotations inside the consent text. */
private const val CONSENT_LINK_PRIVACY = "privacy"
private const val CONSENT_LINK_TERMS = "terms"

/**
 * Fixed colours for the Welcome screen in Light mode only.
 *
 * Dark mode never reads these values: it keeps the Ocean Dark scheme
 * (Ocean Dark accent #83DFE9 / on-accent #023C4D) exactly as it was.
 */
private object WelcomeLightPalette {
    /** Screen background. */
    val Background = Color(0xFFF3FCFE)

    /** Titles, subtitles, body copy, consent text and footer notes. */
    val Text = Color(0xFF000000)

    /** Privacy Policy / Terms & Conditions links, including Bengali labels. */
    val Link = Color(0xFF00D3D3)

    /** Primary (filled) action button. */
    val PrimaryButton = Color(0xFF146B8C)
    val OnPrimaryButton = Color(0xFFFFFFFF)
    val PrimaryButtonDisabled = Color(0xFFD3EDF1)
    val OnPrimaryButtonDisabled = Color(0xFF2C6A78)

    /** Quiet (outline) secondary action button. */
    val QuietButtonText = Color(0xFF146B8C)
    val QuietButtonBorder = Color(0xFF7FCBD6)
    val QuietButtonDisabledText = Color(0xFF5B7B84)
    val QuietButtonDisabledBorder = Color(0xFFC3DDE4)
}

/**
 * Opens a legal document on GitHub in the browser. When the device cannot
 * handle the web URL (no browser, malformed URL, security restriction), the
 * in-app Privacy Policy / Terms screen is opened instead, so the text is
 * always reachable.
 */
private fun openLegalDocument(context: Context, url: String, inAppFallback: () -> Unit) {
    val opened = runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    }.getOrDefault(false)
    if (!opened) inAppFallback()
}

/**
 * First-launch welcome screen: lets the user choose between signing in with Google
 * for cloud backup or continuing in offline mode. Non-blocking — either choice
 * proceeds to the home screen.
 *
 * A mandatory consent gate requires the user to tick the checkbox before either
 * action becomes available. The "Privacy Policy" and "Terms & Conditions" words
 * inside the consent text are links: they open the authoritative Markdown files
 * in the repository (see [LegalDocuments.PRIVACY_POLICY_URL] and
 * [LegalDocuments.TERMS_AND_CONDITIONS_URL]), falling back to the in-app
 * document screens when no browser can open the URL.
 */
@Composable
fun WelcomeScreen(
    settingsViewModel: SettingsViewModel,
    onFinished: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // The screen follows the active scheme. Dark mode keeps every existing
    // colour untouched; only the light scheme switches to the fixed palette.
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val titleColor = if (isDarkTheme) MaterialTheme.colorScheme.onSurface else WelcomeLightPalette.Text
    val bodyColor = if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant else WelcomeLightPalette.Text
    val linkColor = if (isDarkTheme) MaterialTheme.colorScheme.primary else WelcomeLightPalette.Link

    // Light mode draws dark status-bar icons over the light background; dark
    // mode is left exactly as the splash already configured it.
    if (!isDarkTheme) SystemBarIconAppearance(lightIcons = false)

    // Consent gate: both choices stay disabled until the checkbox is ticked.
    var consentAccepted by rememberSaveable { mutableStateOf(false) }

    // Google Sign-In launcher: completes Google sign-in and bridges to Firebase Auth.
    val googleSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.let { data ->
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            if (task.isSuccessful) {
                task.result?.let { account ->
                    settingsViewModel.signInWithGoogle(account)
                }
            } else {
                Log.e("GoogleSignIn", "Google account picker failed", task.exception)
            }
        }
        // Whether sign-in succeeded, failed, or was cancelled, proceed to home.
        onFinished()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isDarkTheme) Modifier
                else Modifier.background(WelcomeLightPalette.Background)
            )
            .padding(
                start = TasbiSpacing.screenGutter,
                end = TasbiSpacing.screenGutter,
                top = TasbiSpacing.sm,
                bottom = TasbiSpacing.lg
            ),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            color = titleColor
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.xs))
        Text(
            text = stringResource(R.string.welcome_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = bodyColor
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.md))
        Text(
            text = stringResource(R.string.welcome_sync_title),
            style = MaterialTheme.typography.titleMedium,
            color = titleColor
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.xs))
        Text(
            text = stringResource(R.string.welcome_sync_body),
            style = MaterialTheme.typography.bodyMedium,
            color = bodyColor
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.md))

        // Mandatory consent gate. The checkbox is the only way to unlock the
        // buttons; the policy links inside the text open the documents and
        // never toggle the checkbox or the choice.
        val linkStyle = SpanStyle(
            color = linkColor
        )
        val privacyLabel = stringResource(R.string.welcome_consent_privacy_link)
        val termsLabel = stringResource(R.string.welcome_consent_terms_link)
        val consentText = buildAnnotatedString {
            append(stringResource(R.string.welcome_consent_prefix))
            append(" ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = CONSENT_LINK_PRIVACY,
                    styles = TextLinkStyles(style = linkStyle),
                    linkInteractionListener = { _ ->
                        openLegalDocument(
                            context,
                            LegalDocuments.PRIVACY_POLICY_URL,
                            onOpenPrivacyPolicy
                        )
                    }
                )
            ) {
                append(privacyLabel)
            }
            append(stringResource(R.string.welcome_consent_connector))
            append(" ")
            withLink(
                LinkAnnotation.Clickable(
                    tag = CONSENT_LINK_TERMS,
                    styles = TextLinkStyles(style = linkStyle),
                    linkInteractionListener = { _ ->
                        openLegalDocument(
                            context,
                            LegalDocuments.TERMS_AND_CONDITIONS_URL,
                            onOpenTerms
                        )
                    }
                )
            ) {
                append(termsLabel)
            }
            append(stringResource(R.string.welcome_consent_suffix))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(
                checked = consentAccepted,
                onCheckedChange = { consentAccepted = it }
            )
            Spacer(modifier = Modifier.width(TasbiSpacing.xxs))
            Text(
                text = consentText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = bodyColor
                )
            )
        }
        Spacer(modifier = Modifier.height(TasbiSpacing.md))

        // Continue with Gmail — saves GMAIL choice and launches Google sign-in.
        TasbiButton(
            text = stringResource(R.string.welcome_continue_gmail),
            onClick = {
                settingsViewModel.setSyncChoice(SyncChoice.GMAIL)
                googleSignInLauncher.launch(settingsViewModel.signInIntent)
            },
            style = TasbiButtonStyle.Primary,
            enabled = consentAccepted,
            colorsOverride = if (isDarkTheme) {
                null
            } else {
                TasbiButtonColorsOverride(
                    container = WelcomeLightPalette.PrimaryButton,
                    content = WelcomeLightPalette.OnPrimaryButton,
                    disabledContainer = WelcomeLightPalette.PrimaryButtonDisabled,
                    disabledContent = WelcomeLightPalette.OnPrimaryButtonDisabled
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.sm))

        // Continue offline — saves OFFLINE choice, no sign-in.
        TasbiButton(
            text = stringResource(R.string.welcome_continue_offline),
            onClick = {
                settingsViewModel.setSyncChoice(SyncChoice.OFFLINE)
                onFinished()
            },
            style = TasbiButtonStyle.Quiet,
            enabled = consentAccepted,
            colorsOverride = if (isDarkTheme) {
                null
            } else {
                TasbiButtonColorsOverride(
                    content = WelcomeLightPalette.QuietButtonText,
                    border = WelcomeLightPalette.QuietButtonBorder,
                    disabledContent = WelcomeLightPalette.QuietButtonDisabledText,
                    disabledBorder = WelcomeLightPalette.QuietButtonDisabledBorder
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.md))

        Text(
            text = stringResource(R.string.welcome_gmail_note),
            style = MaterialTheme.typography.labelSmall,
            color = bodyColor
        )
        Spacer(modifier = Modifier.height(TasbiSpacing.xs))
        Text(
            text = stringResource(R.string.welcome_privacy_note),
            style = MaterialTheme.typography.labelSmall,
            color = bodyColor
        )
    }
}