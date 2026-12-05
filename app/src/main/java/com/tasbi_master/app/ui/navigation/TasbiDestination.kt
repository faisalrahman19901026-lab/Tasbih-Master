package com.tasbi_master.app.ui.navigation

import android.net.Uri

/**
 * Top-level navigation destinations.
 *
 * The splash is shown once at launch and the main counter is the app's home.
 * M04 adds the counter editor and makes statistics counter-aware without
 * touching the settings destination.
 */
sealed interface TasbiDestination {
    val route: String

    data object Splash : TasbiDestination {
        override val route: String = "splash"
    }

    data object Welcome : TasbiDestination {
        override val route: String = "welcome"
    }

    data object Home : TasbiDestination {
        override val route: String = "home"
    }

    data object Counters : TasbiDestination {
        override val route: String = "counters"
    }

    data object CounterEditor : TasbiDestination {
        const val ARG_COUNTER_ID = "counterId"

        override val route: String = "counter-editor?$ARG_COUNTER_ID={$ARG_COUNTER_ID}"

        fun createRoute(counterId: String? = null): String = if (counterId == null) {
            "counter-editor"
        } else {
            "counter-editor?$ARG_COUNTER_ID=${Uri.encode(counterId)}"
        }
    }

    data object Statistics : TasbiDestination {
        const val ARG_COUNTER_ID = "counterId"

        override val route: String = "statistics?$ARG_COUNTER_ID={$ARG_COUNTER_ID}"

        fun createRoute(counterId: String? = null): String = if (counterId == null) {
            "statistics"
        } else {
            "statistics?$ARG_COUNTER_ID=${Uri.encode(counterId)}"
        }
    }

    data object Settings : TasbiDestination {
        override val route: String = "settings"
    }

    data object Theme : TasbiDestination {
        override val route: String = "theme"
    }

    data object Font : TasbiDestination {
        override val route: String = "font"
    }

    data object Language : TasbiDestination {
        override val route: String = "language"
    }

    data object PrivacyPolicy : TasbiDestination {
        override val route: String = "privacy-policy"
    }

    data object Terms : TasbiDestination {
        override val route: String = "terms"
    }

    data object About : TasbiDestination {
        override val route: String = "about"
    }
}
