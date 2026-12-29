package io.github.stivengjekaj.inlay.sources

import android.database.MatrixCursor
import io.github.stivengjekaj.inlay.expr.Value
import java.time.Instant
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CalendarSourceTest {
    private val now = 1_800_000_000_000L
    private val minute = 60_000L

    private fun cursor(vararg rows: Array<Any>) = MatrixCursor(arrayOf("title", "begin", "end", "allDay")).apply { rows.forEach { addRow(it) } }

    @Test
    fun nextEventValues() {
        val c = cursor(
            arrayOf("Dentist", now + 90 * minute, now + 120 * minute, 0),
            arrayOf("Standup", now + 200 * minute, now + 215 * minute, 0)
        )
        val v = CalendarSource({ c }, { now }).values()
        assertEquals(Value.Str("Dentist"), v["calendar.next.title"])
        assertEquals(Value.Num(90.0), v["calendar.next.minutesUntil"])
        assertEquals(Value.Bool(false), v["calendar.next.allDay"])
        assertEquals(Value.Str("Standup"), v["calendar.next2.title"])
        assertEquals(Value.Num(2.0), v["calendar.count"])
        assertEquals(Value.Bool(true), v["calendar.permission"])
    }

    @Test
    fun endedEventIsSkipped() {
        val c = cursor(arrayOf("Gone", now - 60 * minute, now - minute, 0), arrayOf("Soon", now + minute, now + 2 * minute, 0))
        val v = CalendarSource({ c }, { now }).values()
        assertEquals(Value.Str("Soon"), v["calendar.next.title"])
        assertEquals(Value.Num(1.0), v["calendar.count"])
    }

    @Test
    fun runningEventIsNext() {
        val c = cursor(arrayOf("Now", now - minute, now + 30 * minute, 0))
        assertEquals(Value.Num(0.0), CalendarSource({ c }, { now }).values()["calendar.next.minutesUntil"])
    }

    @Test
    fun noPermissionGivesNoEvents() {
        val v = CalendarSource({ null }, { now }).values()
        assertEquals(Value.Num(0.0), v["calendar.count"])
        assertEquals(Value.None, v["calendar.next.title"] ?: Value.None)
        assertEquals(Value.Bool(false), v["calendar.permission"])
    }

    @Test
    fun eventsList() {
        // E1 is a real all-day event. Android stores it at UTC midnight, for full days.
        val allDayBegin = Instant.parse("2027-01-17T00:00:00Z").toEpochMilli()
        val rows = (0 until 25).map {
            if (it == 1) {
                arrayOf<Any>("E1", allDayBegin, allDayBegin + 24 * 60 * minute, 1)
            } else {
                arrayOf<Any>("E$it", now + (it + 1) * 24 * 60 * minute, now + (it + 1) * 24 * 60 * minute + 60 * minute, 0)
            }
        }
        val v = CalendarSource({ cursor(*rows.toTypedArray()) }, { now }).values()
        assertEquals(Value.Num(20.0), v["calendar.events.count"])
        assertEquals(Value.Str("E0"), v["calendar.events.0.title"])
        assertEquals(Value.Num(1440.0), v["calendar.events.0.minutesUntil"])
        assertEquals(Value.Bool(true), v["calendar.events.1.allDay"])
        assertEquals(Value.Str("All day"), v["calendar.events.1.time"])
        assertEquals(Value.Str("E19"), v["calendar.events.19.title"])
        assertEquals(null, v["calendar.events.20.title"])
        assertEquals(true, (v["calendar.events.0.day"] as Value.Str).v.isNotBlank())
    }

    private fun inZone(zone: String, block: () -> Unit) {
        val oldZone = TimeZone.getDefault()
        val oldLocale = Locale.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(zone))
        Locale.setDefault(Locale.US)
        try {
            block()
        } finally {
            TimeZone.setDefault(oldZone)
            Locale.setDefault(oldLocale)
        }
    }

    private fun millis(text: String) = Instant.parse(text).toEpochMilli()

    // An all-day event on Friday 15 January 2027. Android stores it in UTC.
    private fun holiday() = arrayOf<Any>("Holiday", millis("2027-01-15T00:00:00Z"), millis("2027-01-16T00:00:00Z"), 1)

    @Test
    fun allDayEventUsesTheLocalDay() = inZone("America/New_York") {
        // Thursday 14 January, 12:00 in New York.
        val v = CalendarSource({ cursor(holiday()) }, { millis("2027-01-14T17:00:00Z") }).values()
        assertEquals(Value.Str("Fri 15"), v["calendar.events.0.day"])
        assertEquals(Value.Num(720.0), v["calendar.events.0.minutesUntil"])
    }

    @Test
    fun allDayEventStaysOnItsLocalDayInNewYork() = inZone("America/New_York") {
        // Friday 15 January, 20:00 in New York.
        val v = CalendarSource({ cursor(holiday()) }, { millis("2027-01-16T01:00:00Z") }).values()
        assertEquals(Value.Num(1.0), v["calendar.count"])
    }

    @Test
    fun allDayEventEndsOnItsLocalDayInTokyo() = inZone("Asia/Tokyo") {
        // Saturday 16 January, 08:00 in Tokyo.
        val v = CalendarSource({ cursor(holiday()) }, { millis("2027-01-15T23:00:00Z") }).values()
        assertEquals(Value.Num(0.0), v["calendar.count"])
    }
}
