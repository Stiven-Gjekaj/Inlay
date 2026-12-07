package io.github.stivengjekaj.inlay.sources

import io.github.stivengjekaj.inlay.expr.Value
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeSourceTest {
    private val at = ZonedDateTime.of(2026, 12, 8, 14, 5, 9, 0, ZoneOffset.UTC)
    private val values = TimeSource { at }.values()

    @Test
    fun valuesForFixedTime() {
        assertEquals(Value.Num(14.0), values["time.hour"])
        assertEquals(Value.Num(2.0), values["time.hour12"])
        assertEquals(Value.Num(5.0), values["time.minute"])
        assertEquals(Value.Num(9.0), values["time.second"])
        assertEquals(Value.Str("PM"), values["time.ampm"])
        assertEquals(Value.Num(2.0), values["time.weekday"])
        assertEquals(Value.Num(8.0), values["time.day"])
        assertEquals(Value.Num(12.0), values["time.month"])
        assertEquals(Value.Num(2026.0), values["time.year"])
        assertEquals(Value.Num(at.toInstant().toEpochMilli().toDouble()), values["time.millis"])
    }

    @Test
    fun midnightIsTwelve() = assertEquals(Value.Num(12.0), TimeSource { at.withHour(0) }.values()["time.hour12"])

    @Test
    fun namesAreText() {
        assertEquals(true, (values["time.weekdayName"] as Value.Str).v.isNotBlank())
        assertEquals(true, (values["time.monthName"] as Value.Str).v.isNotBlank())
        assertEquals(true, (values["time.date"] as Value.Str).v.contains("2026"))
    }
}
