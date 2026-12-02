package com.tasbi_master.app.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** Supported app languages. Everything else falls back to English. */
const val LANGUAGE_ENGLISH = "en"
const val LANGUAGE_BENGALI = "bn"

/** Normalises any persisted value (including legacy codes) to a supported tag. */
fun normalizeLanguageTag(value: String?): String =
    if (value == LANGUAGE_BENGALI) LANGUAGE_BENGALI else LANGUAGE_ENGLISH

fun localeForLanguage(value: String?): Locale =
    Locale.forLanguageTag(normalizeLanguageTag(value))

/**
 * A [ContextWrapper] that swaps only the resources/configuration for the
 * selected language while delegating everything else to the wrapped activity.
 *
 * Delegation matters: Compose screens use this context to launch share intents,
 * and a plain `createConfigurationContext` result is not an Activity, so
 * `startActivity` would require `FLAG_ACTIVITY_NEW_TASK`.
 */
class LocalizedContext(
    base: Context,
    language: String
) : ContextWrapper(base) {

    private val localizedResources: Resources = base.createConfigurationContext(
        Configuration(base.resources.configuration).apply {
            val locale = localeForLanguage(language)
            setLocale(locale)
            setLayoutDirection(locale)
        }
    ).resources

    override fun getResources(): Resources = localizedResources

    override fun getAssets(): AssetManager = localizedResources.assets
}
