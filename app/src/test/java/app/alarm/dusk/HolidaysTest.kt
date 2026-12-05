package app.alarm.dusk

import app.alarm.dusk.data.Holidays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HolidaysTest {
    private fun dateOf(code: String, year: Int, key: String) = Holidays.forYear(code, year).single { it.key == key }.date

    @Test fun easterDates() {
        assertEquals(LocalDate.of(2026, 4, 5), Holidays.easter(2026))
        assertEquals(LocalDate.of(2027, 3, 28), Holidays.easter(2027))
        assertEquals(LocalDate.of(2028, 4, 16), Holidays.easter(2028))
        assertEquals(LocalDate.of(2019, 4, 21), Holidays.easter(2019))
    }

    @Test fun finland() {
        assertEquals(LocalDate.of(2027, 3, 26), dateOf("FI", 2027, "good-friday"))
        assertEquals(LocalDate.of(2027, 3, 29), dateOf("FI", 2027, "easter-monday"))
        assertEquals(LocalDate.of(2027, 5, 6), dateOf("FI", 2027, "ascension"))
        assertEquals(LocalDate.of(2026, 6, 19), dateOf("FI", 2026, "midsummer-eve"))
        assertEquals(LocalDate.of(2027, 6, 25), dateOf("FI", 2027, "midsummer-eve"))
        assertEquals(LocalDate.of(2026, 10, 31), dateOf("FI", 2026, "all-saints"))
        assertEquals(LocalDate.of(2026, 12, 6), dateOf("FI", 2026, "independence"))
    }

    @Test fun ukWeekendSubstitutes() {
        // 2027: Christmas is a Saturday, so the bank holidays are Mon 27 and Tue 28 Dec.
        assertEquals(LocalDate.of(2027, 12, 27), dateOf("GB", 2027, "christmas"))
        assertEquals(LocalDate.of(2027, 12, 28), dateOf("GB", 2027, "boxing-day"))
        // 2022: Christmas a Sunday: Boxing Day Mon 26, Christmas substitute Tue 27.
        assertEquals(LocalDate.of(2022, 12, 27), dateOf("GB", 2022, "christmas"))
        assertEquals(LocalDate.of(2022, 12, 26), dateOf("GB", 2022, "boxing-day"))
        assertEquals(LocalDate.of(2027, 5, 3), dateOf("GB", 2027, "early-may"))
        assertEquals(LocalDate.of(2027, 5, 31), dateOf("GB", 2027, "spring-bank"))
    }

    @Test fun usObservedAndFloating() {
        assertEquals(LocalDate.of(2026, 11, 26), dateOf("US", 2026, "thanksgiving"))
        assertEquals(LocalDate.of(2026, 7, 3), dateOf("US", 2026, "independence")) // 4 July 2026 is a Saturday
        assertEquals(LocalDate.of(2027, 1, 18), dateOf("US", 2027, "mlk"))
    }

    @Test fun indiaFestivals() {
        assertEquals(LocalDate.of(2026, 11, 8), dateOf("IN", 2026, "diwali"))
        assertEquals(LocalDate.of(2027, 10, 29), dateOf("IN", 2027, "diwali"))
        assertEquals(LocalDate.of(2027, 3, 23), dateOf("IN", 2027, "holi"))
        assertEquals(LocalDate.of(2027, 4, 15), dateOf("IN", 2027, "ram-navami"))
        assertEquals(LocalDate.of(2027, 3, 26), dateOf("IN", 2027, "good-friday"))
        // The next 12 months from 5 Dec 2026: Christmas 2026, then 2027's list up to (not incl.) Christmas 2027.
        assertEquals(17,Holidays.upcoming("IN", LocalDate.of(2026, 12, 5)).size)
    }

    @Test fun generatedCountries() {
        assertTrue(Holidays.countries.size > 200)
        assertEquals("Japan", Holidays.name("JP"))
        // Japan 2026: 22 Sep sits between Respect for the Aged Day and the equinox, so it's a holiday too.
        assertTrue(Holidays.forYear("JP", 2026).any { it.date == LocalDate.of(2026, 9, 22) })
        assertEquals(LocalDate.of(2026, 2, 17), Holidays.forYear("SG", 2026).first { it.key == "chinese-new-year" }.date)
        assertTrue(Holidays.upcoming("AE", LocalDate.of(2026, 12, 5)).any { it.key == "eid-al-fitr" })
    }

    @Test fun indiaPastTheDoptTable() {
        assertEquals(LocalDate.of(2028, 10, 17), dateOf("IN", 2028, "diwali"))
        assertEquals("Diwali", Holidays.forYear("IN", 2028).single { it.key == "diwali" }.name)
        assertEquals(1, Holidays.forYear("IN", 2028).count { it.key == "independence" })
    }

    @Test fun upcomingSpansTheYearEnd() {
        val list = Holidays.upcoming("FI", LocalDate.of(2026, 12, 5))
        assertEquals(LocalDate.of(2026, 12, 6), list.first().date)
        assertTrue(list.all { it.date.isBefore(LocalDate.of(2027, 12, 5)) })
        assertTrue(list.zipWithNext().all { (a, b) -> !b.date.isBefore(a.date) })
    }

    @Test fun everyCountryHasHolidays() {
        for (c in Holidays.countries) assertTrue(c.name, Holidays.upcoming(c.code, LocalDate.of(2026, 1, 1)).isNotEmpty())
    }
}
