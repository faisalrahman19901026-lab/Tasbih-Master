package com.tasbi_master.app.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasbi_master.app.R
import com.tasbi_master.app.ui.theme.OceanAbyss
import com.tasbi_master.app.ui.theme.OceanSpray
import com.tasbi_master.app.ui.theme.Pearl
import com.tasbi_master.app.ui.theme.SystemBarIconAppearance
import com.tasbi_master.app.ui.theme.TasbiSpacing
import com.tasbi_master.app.ui.theme.TasbiTheme
import kotlinx.coroutines.delay

/** How long the splash stays on screen before the home screen is shown. */
private const val SPLASH_HOLD_MILLIS = 1_600L

/**
 * Composed splash screen: the photo supplies only the ocean/mosque backdrop,
 * while the logo, wordmark, tagline and progress indicator are all Compose
 * elements layered on top.
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inPreview = LocalInspectionMode.current
    var revealed by remember { mutableStateOf(inPreview) }

    LaunchedEffect(Unit) {
        if (!inPreview) {
            // Start the clock on the first drawn frame so a slow cold start
            // cannot eat the whole hold time and skip the branding.
            withFrameNanos { }
            revealed = true
            delay(SPLASH_HOLD_MILLIS)
            onFinished()
        }
    }

    SystemBarIconAppearance(lightIcons = true)

    val logoAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splashLogoAlpha"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.92f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "splashLogoScale"
    )
    val titleAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(
            durationMillis = 600,
            delayMillis = 250,
            easing = LinearOutSlowInEasing
        ),
        label = "splashTitleAlpha"
    )
    val subtitleAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(
            durationMillis = 600,
            delayMillis = 350,
            easing = LinearOutSlowInEasing
        ),
        label = "splashSubtitleAlpha"
    )
    val taglineAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(
            durationMillis = 600,
            delayMillis = 400,
            easing = LinearOutSlowInEasing
        ),
        label = "splashTaglineAlpha"
    )
    val progressAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(
            durationMillis = 400,
            delayMillis = 450,
            easing = LinearOutSlowInEasing
        ),
        label = "splashProgressAlpha"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.splash_ocean_mosque),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Keeps the moonlit scene visible while guaranteeing readable text.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to OceanAbyss.copy(alpha = 0.55f),
                        0.35f to OceanAbyss.copy(alpha = 0.18f),
                        0.70f to OceanAbyss.copy(alpha = 0.45f),
                        1.0f to OceanAbyss.copy(alpha = 0.92f)
                    )
                )
        )

        // A soft pool of shade behind the wordmark keeps it crisp over the
        // moonlit water without hiding the scene.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        0.0f to OceanAbyss.copy(alpha = 0.30f),
                        0.72f to OceanAbyss.copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = TasbiSpacing.screenGutter),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier
                    .size(128.dp)
                    .graphicsLayer {
                        alpha = logoAlpha
                        scaleX = logoScale
                        scaleY = logoScale
                    }
            )

            Spacer(modifier = Modifier.height(TasbiSpacing.lg))

            Text(
                text = stringResource(R.string.app_title),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    translationY = (1f - titleAlpha) * 10.dp.toPx()
                }
            )

            Spacer(modifier = Modifier.height(TasbiSpacing.xs))

            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.labelLarge,
                color = Pearl.copy(alpha = 0.92f),
                letterSpacing = 1.5.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitleAlpha
                    translationY = (1f - subtitleAlpha) * 8.dp.toPx()
                }
            )
        }

        // Bottom block: tagline centered near the bottom with clean spacing,
        // progress indicator beneath it.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = TasbiSpacing.xl)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.labelMedium,
                color = Pearl.copy(alpha = 0.92f),
                letterSpacing = 2.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = taglineAlpha
                    translationY = (1f - taglineAlpha) * 8.dp.toPx()
                }
            )

            Spacer(modifier = Modifier.height(TasbiSpacing.md))

            LinearProgressIndicator(
                modifier = Modifier
                    .width(112.dp)
                    .height(3.dp)
                    .graphicsLayer { alpha = progressAlpha },
                color = OceanSpray,
                trackColor = Color.White.copy(alpha = 0.20f),
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Preview(name = "Splash - Ocean dark", showBackground = true, widthDp = 400, heightDp = 860)
@Composable
private fun SplashScreenPreview() {
    TasbiTheme(darkTheme = true) {
        SplashScreen(onFinished = {})
    }
}
