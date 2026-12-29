package io.github.stivengjekaj.inlay.sources

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.CalendarContract
import io.github.stivengjekaj.inlay.expr.Value
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** One event of the device calendars. */
data class Event(val title: String, val begin: Long, val end: Long, val allDay: Boolean)

/**
 * The next events of the device calendars, read only. [query] gives null when the person did not grant the
 * calendar permission. Then the source gives no events, and calendar.permission is false.
 */
class CalendarSource(private val query: () -> Cursor?, private val now: () -> Long = System::currentTimeMillis) : DataSource {
    override val namespace = "calendar"

    override fun values(): Map<String, Value> {
        val t = now()
        val cursor = query()
        val events = cursor?.use { eventsFrom(it, t) }.orEmpty()
        return buildMap {
            put("calendar.permission", Value.Bool(cursor != null))
            put("calendar.count", Value.Num(events.size.toDouble()))
            events.getOrNull(0)?.let { putEvent("calendar.next", it, t) }
            events.getOrNull(1)?.let { putEvent("calendar.next2", it, t) }
            val list = events.take(LIST_SIZE)
            put("calendar.events.count", Value.Num(list.size.toDouble()))
            list.forEachIndexed { i, e ->
                putEvent("calendar.events.$i", e, t)
                put("calendar.events.$i.day", Value.Str(dayText(e.begin)))
            }
        }
    }

    private fun MutableMap<String, Value>.putEvent(prefix: String, e: Event, now: Long) {
        put("$prefix.title", Value.Str(e.title))
        put("$prefix.begin", Value.Num(e.begin.toDouble()))
        put("$prefix.end", Value.Num(e.end.toDouble()))
        put("$prefix.allDay", Value.Bool(e.allDay))
        put("$prefix.minutesUntil", Value.Num(((e.begin - now).coerceAtLeast(0) / 60_000).toDouble()))
        put("$prefix.time", Value.Str(if (e.allDay) "All day" else timeText(e.begin)))
    }

    private fun dayText(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault()))

    private fun timeText(millis: Long): String = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()))

    companion object {
        private val PROJECTION = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )
        private const val WEEK = 7L * 24 * 60 * 60 * 1000

        /** The events in calendar.events, for a list layer. */
        const val LIST_SIZE = 20

        /** The events that have not ended, sorted by begin. */
        fun eventsFrom(cursor: Cursor, now: Long): List<Event> {
            val title = cursor.getColumnIndex("title")
            val begin = cursor.getColumnIndex("begin")
            val end = cursor.getColumnIndex("end")
            val allDay = cursor.getColumnIndex("allDay")
            val out = mutableListOf<Event>()
            while (cursor.moveToNext()) {
                val allDayEvent = cursor.getInt(allDay) != 0
                // Android stores an all-day event at UTC midnight. The event day is that date in the local time zone.
                val beginMillis = if (allDayEvent) localDayStart(cursor.getLong(begin)) else cursor.getLong(begin)
                val endMillis = if (allDayEvent) localDayStart(cursor.getLong(end)) else cursor.getLong(end)
                val e = Event(cursor.getString(title).orEmpty(), beginMillis, endMillis, allDayEvent)
                if (e.end > now) out += e
            }
            return out.sortedBy { it.begin }
        }

        private fun localDayStart(utcMillis: Long): Long =
            Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

        fun of(context: Context): CalendarSource = CalendarSource({
            if (context.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
                null
            } else {
                val now = System.currentTimeMillis()
                runCatching { CalendarContract.Instances.query(context.contentResolver, PROJECTION, now - WEEK, now + WEEK) }.getOrNull()
            }
        })
    }
}
