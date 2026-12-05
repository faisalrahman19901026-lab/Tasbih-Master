package com.tasbi_master.app.core.model

/**
 * User-selectable clock format for the reminder time picker and its display.
 *
 * The underlying scheduling always stores the hour as 0..23 (24-hour value);
 * this choice only controls how the picker looks and how the time is shown.
 */
enum class TimeFormat(val storageValue: String) {
    H12("12h"),
    H24("24h");

    companion object {
        /** Unknown or missing values fall back to the 12-hour default. */
        fun fromStorage(value: String?): TimeFormat =
            entries.firstOrNull { it.storageValue == value } ?: H12
    }
}
