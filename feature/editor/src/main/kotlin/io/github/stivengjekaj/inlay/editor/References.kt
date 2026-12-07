package io.github.stivengjekaj.inlay.editor

/** One source name that a binding can read, with a label and an example value for the picker. */
data class Reference(val name: String, val label: String, val example: String)

/** Every source name of docs/expressions.md. The picker of the binding field lists them. */
object References {
    private fun event(prefix: String, which: String) = listOf(
        Reference("$prefix.title", "$which event: title", "'Design review'"),
        Reference("$prefix.time", "$which event: start time", "'14:30'"),
        Reference("$prefix.minutesUntil", "$which event: minutes until it starts", "45"),
        Reference("$prefix.allDay", "$which event: all day", "false"),
        Reference("$prefix.begin", "$which event: start in milliseconds", "1796686037000"),
        Reference("$prefix.end", "$which event: end in milliseconds", "1796687837000")
    )

    val all: List<Reference> = listOf(
        Reference("time.hour", "Hour, 0 to 23", "14"),
        Reference("time.hour12", "Hour, 1 to 12", "2"),
        Reference("time.minute", "Minute", "5"),
        Reference("time.second", "Second", "9"),
        Reference("time.ampm", "AM or PM", "'PM'"),
        Reference("time.day", "Day of the month", "8"),
        Reference("time.month", "Month, 1 to 12", "12"),
        Reference("time.year", "Year", "2026"),
        Reference("time.weekday", "Day of the week, 1 is Monday", "2"),
        Reference("time.weekdayName", "Name of the day", "'Tuesday'"),
        Reference("time.monthName", "Name of the month", "'December'"),
        Reference("time.date", "Date", "'8 Dec 2026'"),
        Reference("time.millis", "Time in milliseconds", "1796680000000"),
        Reference("battery.level", "Battery level, 0 to 100", "72"),
        Reference("battery.charging", "Battery charges", "true"),
        Reference("battery.temperature", "Battery temperature, degrees C", "31.2"),
        Reference("battery.plugged", "Charger: ac, usb, wireless, dock, or none", "'usb'"),
        Reference("calendar.permission", "Inlay can read the calendars", "true"),
        Reference("calendar.count", "Events in the next 7 days", "3")
    ) + event("calendar.next", "Next") + event("calendar.next2", "Second") + listOf(
        Reference("theme.background", "Theme: background color", "'#FF15171C'"),
        Reference("theme.surface", "Theme: surface color", "'#FF2A2E37'"),
        Reference("theme.text", "Theme: text color", "'#FFEEEAE0'"),
        Reference("theme.muted", "Theme: muted text color", "'#FF9A9CA3'"),
        Reference("theme.accent", "Theme: accent color", "'#FFF4B23E'"),
        Reference("theme.accent2", "Theme: second accent color", "'#FF6FC3B2'"),
        Reference("theme.headingFont", "Theme: heading font", "'fraunces'"),
        Reference("theme.bodyFont", "Theme: body font", "'inter'"),
        Reference("theme.wallpaper.primary", "Wallpaper: main color", "'#FF3A5BA0'"),
        Reference("theme.wallpaper.secondary", "Wallpaper: second color", "'#FF6FC3B2'"),
        Reference("theme.wallpaper.tertiary", "Wallpaper: third color", "'#FFE5484D'")
    )
}
