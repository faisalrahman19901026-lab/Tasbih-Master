package com.tasbi_master.app.core.model

/**
 * App-wide theme preference persisted in DataStore.
 *
 * The Ocean palette is the only palette for now; this controls whether the
 * light or dark Ocean scheme is used.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}
