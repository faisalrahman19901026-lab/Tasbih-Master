package com.tasbi_master.app.core.model

/**
 * Backup/sync preference chosen on the Welcome screen and persisted in
 * DataStore under the `sync_choice` key.
 *
 * No sync is implemented yet. The value records the user's intent so a future
 * backup feature can read it, and so Settings can offer to change it later.
 */
enum class SyncChoice(val storageValue: String) {
    OFFLINE("offline"),
    GMAIL("gmail");

    companion object {
        /** Unknown or missing values fall back to the offline default. */
        fun fromStorage(value: String?): SyncChoice =
            entries.firstOrNull { it.storageValue == value } ?: OFFLINE
    }
}
