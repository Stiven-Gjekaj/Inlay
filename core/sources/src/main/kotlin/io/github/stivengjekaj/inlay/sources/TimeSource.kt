package io.github.stivengjekaj.inlay.sources

import io.github.stivengjekaj.inlay.expr.Value
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

/** The time now. A drawn value that reads it updates at most once each minute. */
class TimeSource(private val now: () -> ZonedDateTime = { ZonedDateTime.now() }) : DataSource {
    override val namespace = "time"

    override fun values(): Map<String, Value> {
        val t = now()
        val locale = Locale.getDefault()
        val hour12 = (t.hour % 12).let { if (it == 0) 12 else it }
        return mapOf(
            "time.hour" to num(t.hour),
            "time.hour12" to num(hour12),
            "time.minute" to num(t.minute),
            "time.second" to num(t.second),
            "time.day" to num(t.dayOfMonth),
            "time.month" to num(t.monthValue),
            "time.year" to num(t.year),
            "time.weekday" to num(t.dayOfWeek.value),
            "time.ampm" to Value.Str(if (t.hour < 12) "AM" else "PM"),
            "time.millis" to Value.Num(t.toInstant().toEpochMilli().toDouble()),
            "time.weekdayName" to Value.Str(t.dayOfWeek.getDisplayName(TextStyle.FULL, locale)),
            "time.monthName" to Value.Str(t.month.getDisplayName(TextStyle.FULL, locale)),
            "time.date" to Value.Str(t.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)))
        )
    }

    private fun num(n: Int) = Value.Num(n.toDouble())
}
