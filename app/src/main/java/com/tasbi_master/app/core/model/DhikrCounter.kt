package com.tasbi_master.app.core.model

/**
 * A dhikr the user can count.
 *
 * M04 seeds the counter list with a small preset set; from there counters are
 * added, edited and deleted in memory until the Room-backed storage of M05
 * takes over.
 */
data class DhikrCounter(
    val id: String,
    val name: String,
    val arabicText: String?,
    val target: Int,
    val sortOrder: Int = 0
)

/** Starter dhikr set used until counters become user-managed. */
val defaultDhikrCounters: List<DhikrCounter> = listOf(
    DhikrCounter(
        id = "subhanallah",
        name = "SubhanAllah",
        arabicText = "سُبْحَانَ ٱللَّٰهِ",
        target = 33,
        sortOrder = 0
    ),
    DhikrCounter(
        id = "alhamdulillah",
        name = "Alhamdulillah",
        arabicText = "ٱلْحَمْدُ لِلَّٰهِ",
        target = 33,
        sortOrder = 1
    ),
    DhikrCounter(
        id = "allahuakbar",
        name = "Allahu Akbar",
        arabicText = "ٱللَّٰهُ أَكْبَرُ",
        target = 34,
        sortOrder = 2
    ),
    DhikrCounter(
        id = "lailahaillallah",
        name = "La ilaha illallah",
        arabicText = "لَا إِلَٰهَ إِلَّا ٱللَّٰهِ",
        target = 33,
        sortOrder = 3
    ),
    DhikrCounter(
        id = "astaghfirullah",
        name = "Astaghfirullah",
        arabicText = "أَسْتَغْفِرُ ٱللَّٰهَ",
        target = 33,
        sortOrder = 4
    )
)
