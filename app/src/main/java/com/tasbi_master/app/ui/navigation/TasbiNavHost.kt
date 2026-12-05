package com.tasbi_master.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tasbi_master.app.R
import com.tasbi_master.app.core.policy.LegalDocuments
import com.tasbi_master.app.ui.screens.ComingSoonScreen
import com.tasbi_master.app.ui.screens.LegalScreen
import com.tasbi_master.app.ui.screens.SplashScreen
import com.tasbi_master.app.ui.screens.WelcomeScreen
import com.tasbi_master.app.ui.screens.LanguageIntroPopup
import com.tasbi_master.app.ui.screens.counter.CounterEditorRoute
import com.tasbi_master.app.ui.screens.counter.CounterListRoute
import com.tasbi_master.app.ui.screens.counter.CounterViewModel
import com.tasbi_master.app.ui.screens.counter.MainCounterRoute
import com.tasbi_master.app.ui.screens.settings.SettingsScreen
import com.tasbi_master.app.ui.screens.statistics.StatisticsScreen
import com.tasbi_master.app.ui.screens.theme.FontPickerScreen
import com.tasbi_master.app.ui.screens.theme.LanguagePickerScreen
import com.tasbi_master.app.ui.screens.AboutScreen
import com.tasbi_master.app.ui.screens.theme.ThemePickerScreen
import com.tasbi_master.app.ui.theme.LANGUAGE_ENGLISH
import com.tasbi_master.app.ui.viewmodel.SettingsViewModel
import com.tasbi_master.app.ui.viewmodel.VolumeButtonViewModel

/**
 * Root navigation graph: splash first, then the main counter.
 *
 * The counter view model lives at this level (activity scoped) so the main
 * counter, the counter list and the editor all operate on the same counters.
 */
@Composable
fun TasbiNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    counterViewModel: CounterViewModel = viewModel(),
    volumeButtonViewModel: VolumeButtonViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    themeViewModel: com.tasbi_master.app.ui.theme.ThemeViewModel = viewModel()
) {
    NavHost(
        navController = navController,
        startDestination = TasbiDestination.Splash.route,
        modifier = modifier
    ) {
        composable(
            route = TasbiDestination.Splash.route,
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 350)) }
        ) {
            val syncChoice by settingsViewModel.syncChoice.collectAsStateWithLifecycle(null)

            SplashScreen(
                onFinished = {
                    if (syncChoice == null) {
                        navController.navigate(TasbiDestination.Welcome.route) {
                            popUpTo(TasbiDestination.Splash.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(TasbiDestination.Home.route) {
                            popUpTo(TasbiDestination.Splash.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(
            route = TasbiDestination.Welcome.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 450)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            WelcomeScreen(
                settingsViewModel = settingsViewModel,
                onFinished = {
                    navController.navigate(TasbiDestination.Home.route) {
                        popUpTo(TasbiDestination.Splash.route) { inclusive = true }
                        popUpTo(TasbiDestination.Welcome.route) { inclusive = true }
                    }
                },
                // Fallback targets for the consent links when no browser can
                // open the GitHub Markdown documents.
                onOpenPrivacyPolicy = {
                    navController.navigateOnce(TasbiDestination.PrivacyPolicy.route)
                },
                onOpenTerms = { navController.navigateOnce(TasbiDestination.Terms.route) }
            )
        }

        composable(
            route = TasbiDestination.Home.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 450)) }
        ) {
            // First-launch / post-clear-data language popup: appears right
            // after the sign-in (Welcome) step resolves, only while no
            // language choice has been recorded. X / outside tap / back
            // default to English and record the choice, so it never re-prompts.
            val languageSelected by themeViewModel.languageSelected.collectAsStateWithLifecycle()
            var showLanguageIntro by remember { mutableStateOf(false) }
            LaunchedEffect(languageSelected) {
                if (languageSelected == false) showLanguageIntro = true
            }
            if (showLanguageIntro) {
                LanguageIntroPopup(
                    onDismissToEnglish = {
                        themeViewModel.setLanguage(LANGUAGE_ENGLISH)
                        themeViewModel.setLanguageSelected(true)
                        showLanguageIntro = false
                    },
                    onLanguageSelected = { code ->
                        themeViewModel.setLanguage(code)
                        themeViewModel.setLanguageSelected(true)
                        showLanguageIntro = false
                    }
                )
            }

            MainCounterRoute(
                viewModel = counterViewModel,
                settingsViewModel = settingsViewModel,
                onToggleSoundCount = {
                    settingsViewModel.setSoundCount(!settingsViewModel.settings.value.soundCount)
                },
                onOpenCounters = { navController.navigateOnce(TasbiDestination.Counters.route) },
                onOpenStatistics = {
                    val activeId = counterViewModel.state.value.counterId
                    navController.navigateOnce(
                        TasbiDestination.Statistics.createRoute(activeId.ifBlank { null })
                    )
                },
                onOpenSettings = { navController.navigateOnce(TasbiDestination.Settings.route) },
                onAddCounter = {
                    navController.navigateOnce(TasbiDestination.CounterEditor.createRoute())
                }
            )
        }

        composable(
            route = TasbiDestination.Counters.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            val state by counterViewModel.state.collectAsStateWithLifecycle()

            CounterListRoute(
                state = state,
                onBack = { navController.popBackStack() },
                onAdd = {
                    navController.navigate(TasbiDestination.CounterEditor.createRoute())
                },
                onEdit = { id ->
                    navController.navigate(TasbiDestination.CounterEditor.createRoute(id))
                },
                onSelect = { id ->
                    counterViewModel.selectCounter(id)
                    navController.popBackStack()
                },
                onOpenStatistics = { id ->
                    navController.navigateOnce(TasbiDestination.Statistics.createRoute(id))
                },
                onReset = counterViewModel::resetCounter,
                onDelete = counterViewModel::deleteCounter,
                onReorder = counterViewModel::reorderCounters,
                onResetToDefault = counterViewModel::resetToDefault
            )
        }

        composable(
            route = TasbiDestination.CounterEditor.route,
            arguments = listOf(
                navArgument(TasbiDestination.CounterEditor.ARG_COUNTER_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) { backStackEntry ->
            val state by counterViewModel.state.collectAsStateWithLifecycle()
            val counterId = backStackEntry.arguments
                ?.getString(TasbiDestination.CounterEditor.ARG_COUNTER_ID)
            val editing = state.counters.firstOrNull { it.id == counterId }

            CounterEditorRoute(
                editingId = editing?.id,
                initialName = editing?.name ?: "",
                initialArabic = editing?.arabicText ?: "",
                initialTarget = editing?.target ?: 33,
                onSave = { name, arabicText, target ->
                    if (editing == null) {
                        counterViewModel.addCounter(name, arabicText, target)
                    } else {
                        counterViewModel.updateCounter(editing.id, name, arabicText, target)
                    }
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TasbiDestination.Statistics.route,
            arguments = listOf(
                navArgument(TasbiDestination.Statistics.ARG_COUNTER_ID) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            ),
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) { backStackEntry ->
            val counterId = backStackEntry.arguments
                ?.getString(TasbiDestination.Statistics.ARG_COUNTER_ID)

            StatisticsScreen(
                initialCounterId = counterId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TasbiDestination.Settings.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            SettingsScreen(
                settingsViewModel = settingsViewModel,
                volumeButtonViewModel = volumeButtonViewModel,
                onBack = { navController.popBackStack() },
                onOpenTheme = { navController.navigateOnce(TasbiDestination.Theme.route) },
                onOpenFont = { navController.navigateOnce(TasbiDestination.Font.route) },
                onOpenLanguage = { navController.navigateOnce(TasbiDestination.Language.route) },
                onOpenPrivacyPolicy = { navController.navigateOnce(TasbiDestination.PrivacyPolicy.route) },
                onOpenTerms = { navController.navigateOnce(TasbiDestination.Terms.route) },
                onOpenAbout = { navController.navigateOnce(TasbiDestination.About.route) }
            )
        }

        composable(
            route = TasbiDestination.PrivacyPolicy.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            LegalScreen(
                document = LegalDocuments.privacyPolicy,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TasbiDestination.Terms.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            LegalScreen(
                document = LegalDocuments.termsOfUse,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TasbiDestination.Theme.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            ThemePickerScreen(
                themeViewModel = themeViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TasbiDestination.Font.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            FontPickerScreen(
                themeViewModel = themeViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TasbiDestination.Language.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            LanguagePickerScreen(
                themeViewModel = themeViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = TasbiDestination.About.route,
            enterTransition = { fadeIn(animationSpec = tween(durationMillis = 300)) },
            exitTransition = { fadeOut(animationSpec = tween(durationMillis = 250)) }
        ) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}

/** Avoids stacking duplicate copies when a shortcut is tapped twice. */
private fun NavHostController.navigateOnce(route: String) {
    navigate(route) {
        launchSingleTop = true
    }
}
