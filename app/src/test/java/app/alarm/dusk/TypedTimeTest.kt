package app.alarm.dusk

import app.alarm.dusk.data.Alarm
import app.alarm.dusk.data.Rec
import app.alarm.dusk.data.Settings
import app.alarm.dusk.schedule.Occurrences
import app.alarm.dusk.ui.parseTypedTime
import app.alarm.dusk.ui.withAutoColon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TypedTimeTest {
    private fun t(h: Int, m: Int) = h * 60 + m

    @Test fun twentyFourHour() {
        assertEquals(t(7, 30), parseTypedTime("730", true, 0))
        assertEquals(t(7, 30), parseTypedTime("0730", true, 0))
        assertEquals(t(19, 5), parseTypedTime("19:05", true, 0))
        assertEquals(t(6, 0), parseTypedTime("6", true, 0))
        assertEquals(t(0, 15), parseTypedTime("0.15", true, 0))
        assertEquals(t(9, 0), parseTypedTime("9:", true, 0))
    }

    @Test fun twelveHourKeepsThePeriod() {
        val pm = t(18, 0)
        assertEquals(t(19, 30), parseTypedTime("730", false, pm))
        assertEquals(t(7, 30), parseTypedTime("730", false, t(6, 0)))
        assertEquals(t(12, 0), parseTypedTime("12", false, pm)) // 12 PM is noon
        assertEquals(t(0, 0), parseTypedTime("12", false, t(1, 0))) // 12 AM is midnight
        assertEquals(t(15, 0), parseTypedTime("15:00", false, t(1, 0))) // 24-hour input still works
    }

    @Test fun colonGoesInOnTheThirdDigit() {
        assertEquals("0", withAutoColon("0"))
        assertEquals("07", withAutoColon("07"))
        assertEquals("07:3", withAutoColon("073"))
        assertEquals("07:30", withAutoColon("0730"))
        assertEquals("07:30", withAutoColon("07:305")) // a fifth digit is dropped
        assertEquals("07:", withAutoColon("07:")) // backspacing past the minutes
        assertEquals("7:30", withAutoColon("7:30")) // typed colon kept
        assertEquals(t(7, 30), parseTypedTime(withAutoColon("0730"), true, 0))
    }

    @Test fun disabledAlarmNeverRings() {
        val a = Alarm(1, t(7, 0), Rec.MULTI, 0, (0..6).toSet(), enabled = false)
        assertNull(Occurrences.next(a, Settings()))
        assertEquals(true, Occurrences.next(a.copy(enabled = true), Settings()) != null)
    }

    @Test fun invalid() {
        assertNull(parseTypedTime("", true, 0))
        assertNull(parseTypedTime("2460", true, 0))
        assertNull(parseTypedTime("7:75", true, 0))
        assertNull(parseTypedTime("12345", true, 0))
        assertNull(parseTypedTime("1:2:3", true, 0))
    }
}
