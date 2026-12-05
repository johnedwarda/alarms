package app.alarm.dusk.data

import java.time.LocalDate

/** How an alarm repeats. Days are indexed 0 = Monday … 6 = Sunday. */
enum class Rec { ONCE, WEEKLY, MULTI }

data class Alarm(
    val id: Int,
    /** Minutes after midnight, 0..1439. */
    val time: Int,
    val rec: Rec,
    /** The day for ONCE and WEEKLY alarms. */
    val day: Int,
    /** The days for MULTI alarms (daily, weekdays or any chosen set). */
    val days: Set<Int> = emptySet(),
    val name: String = "",
    /** Skip public holidays marked "Skip" in settings. */
    val skipHol: Boolean = false,
    /** A single upcoming date to stay silent on ("Dismiss next"). */
    val skipDate: LocalDate? = null,
    /** Off: kept on the grid (greyed) but never rings until turned back on. */
    val enabled: Boolean = true,
) {
    fun dayList(): List<Int> = when (rec) {
        Rec.MULTI -> days.sorted()
        else -> listOf(day)
    }

    val isRepeating get() = rec != Rec.ONCE
}

enum class ThemeMode { SYSTEM, DUSK, LIGHT }

enum class Sound(val label: String, val composer: String? = null) {
    SUNRISE("Sunrise"),
    BRIGHT("Bright morning"),
    CHIMES("Soft chimes"),
    BELL("Classic bell"),
    BACH_PRELUDE("Prelude in C", "Bach"),
    BACH_TOCCATA("Toccata", "Bach"),
    BEETHOVEN_ELISE("Für Elise", "Beethoven"),
    BEETHOVEN_JOY("Ode to Joy", "Beethoven"),
    BEETHOVEN_FIFTH("Fifth Symphony", "Beethoven"),
    SILENT("Silent"),
}

data class Settings(
    val allOn: Boolean = true,
    val theme: ThemeMode = ThemeMode.DUSK,
    val clock24: Boolean = true,
    val sound: Sound = Sound.SUNRISE,
    val snooze: Int = 10,
    val vibrate: Boolean = true,
    /** Country for public holidays (ISO code); blank = the country the phone is in. */
    val country: String = "",
    /** Holidays (by [Holiday.key]) set to ring. All others stay silent for alarms with skipHol. */
    val holRing: Set<String> = emptySet(),
    val introSeen: Boolean = false,
    val dotsTipDone: Boolean = false,
)

data class AppData(
    val alarms: List<Alarm> = emptyList(),
    val settings: Settings = Settings(),
    val nextId: Int = 1,
)
