<div align="center">
  <a href="../README.md"><img src="assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Expressions

An expression connects a property of a layer to live data. Inlay evaluates it
each time that the widget updates. The language is small and pure: it has no
loops, no files, no network, and no side effects, so each expression ends.

## Where expressions go

**Text parts.** Put an expression in braces inside the text of a text layer:

```json
{"type": "text", "text": "{battery.level}%"}
```

Write `{{` for one `{`, and `}}` for one `}`. A `{` with no closing `}`, or a
part that does not parse, shows as written.

**Bindings.** A layer can have a `bindings` object. Each key is a property, and
each value is an expression:

```json
{
  "type": "rect",
  "bindings": {
    "width": "max(48, battery.level / 100 * 176)",
    "fill.color": "if(battery.charging, '#FF6FC3B2', '#FFF4B23E')",
    "visible": "battery.level < 90"
  }
}
```

| Property | Layers | Value |
|---|---|---|
| `visible` | all | true or false |
| `opacity` | all | 0 to 1 |
| `x`, `y`, `width`, `height`, `rotation` | all | a number in design units or degrees |
| `text` | text | any value, shown as text. It replaces the text parts. |
| `size` | text, clock | a number |
| `color` | text, clock | a color text, such as `'#FFEEEAE0'` |
| `fill.color` | rect, ellipse with a solid fill | a color text |
| `stroke.color`, `stroke.width` | rect, ellipse with a stroke | a color text, a number |
| `cornerRadius` | rect | a number |

A binding that fails keeps the value that the layer has without the binding.
A binding fails when it does not parse, when it gives `none`, when a number is
not a real number (for example after a division by zero), or when a color text
is not `#RRGGBB` or `#AARRGGBB`.

**List rows.** A list layer has a `source`, such as `calendar.events`, and
row layers. Each row layer reads its item as `item.<key>`, and all other names
as usual:

```json
{"type": "text", "text": "{item.time}  {item.title}"}
```

A source gives a list as `<source>.count` and, for each item,
`<source>.<index>.<key>`, so `calendar.events.0.title` works in any
expression too. A list shows at most 20 rows, and it scrolls on the home
screen. A widget shows its first two lists.

## Values

- Numbers: `12`, `0.5`
- Text: `'Inlay'` or `"Inlay"`
- `true`, `false`
- `none`: no value. An unknown name, or a source that has no data yet, gives
  `none`. A text part with `none` shows nothing.

## Operators

From the lowest priority to the highest:

| Operator | Meaning |
|---|---|
| `a \|\| b` | true when one side is true |
| `a && b` | true when both sides are true |
| `==`, `!=` | equal, not equal |
| `<`, `<=`, `>`, `>=` | compare two numbers. Any other compare is false. |
| `+`, `-` | add, subtract. `+` with text on one side joins the text. |
| `*`, `/`, `%` | multiply, divide, remainder |
| `!a`, `-a` | not, minus |

Use parentheses to change the order: `(1 + 2) * 3`.

## Functions

| Function | Result |
|---|---|
| `if(c, a, b)` | `a` when `c` is true, else `b`. Inlay evaluates only the side that it uses. |
| `round(x)`, `round(x, digits)` | `x` rounded |
| `floor(x)`, `ceil(x)`, `abs(x)` | the usual math |
| `min(a, b, ...)`, `max(a, b, ...)` | the smallest or largest number |
| `clamp(x, lo, hi)` | `x`, kept between `lo` and `hi` |
| `format(pattern, a, b, ...)` | the pattern with `{0}`, `{1}`, ... replaced |
| `pad(x, width)` | the number with zeros on the left: `pad(7, 2)` is `'07'` |
| `upper(t)`, `lower(t)`, `len(t)` | upper case, lower case, length |
| `mix(c1, c2, t)` | a color between `c1` and `c2`. `t` is from 0 to 1. |
| `alpha(c, a)` | the color `c` with the opacity `a` (0 to 1) |

## Sources

### time

`time.hour` (0 to 23), `time.hour12` (1 to 12), `time.minute`, `time.second`,
`time.day`, `time.month`, `time.year`, `time.weekday` (1 is Monday),
`time.ampm` (`'AM'` or `'PM'`), `time.millis`, `time.weekdayName`,
`time.monthName`, `time.date` (a medium date in the language of the phone).

A widget that reads `time` in a binding or a text part updates at most once
each minute. A clock layer needs no update: it is a native clock.

### battery

`battery.level` (0 to 100), `battery.charging` (true or false),
`battery.temperature` (degrees C), `battery.plugged` (`'ac'`, `'usb'`,
`'wireless'`, `'dock'`, or `'none'`).

The widget updates when the charger connects or disconnects, and at least
each 15 minutes.

### calendar

`calendar.permission` (true when Inlay can read the calendars),
`calendar.count` (the events of the next 7 days), and for the next two events,
`calendar.next.*` and `calendar.next2.*`:

| Name | Value |
|---|---|
| `.title` | the title |
| `.begin`, `.end` | the time in milliseconds |
| `.allDay` | true or false |
| `.time` | the start time as text, or `'All day'` |
| `.minutesUntil` | the minutes until the start. 0 when the event runs now. |

Inlay asks for the calendar permission when you place a widget that reads
`calendar`. It only reads the calendars. The widget updates when a calendar
changes, and at least each 15 minutes.

For a list layer, `calendar.events` gives the events of the next 7 days, at
most 20, with the keys `title`, `time`, `day` (such as `'Tue 8'`), `allDay`,
`minutesUntil`, `begin`, and `end`.

### media

`media.permission` (true when Inlay has notification access),
`media.active` (true when an app has a media session), `media.playing`,
`media.title`, `media.artist`, `media.album`, `media.app` (the name of the
app that plays).

A picture layer with the asset `media:art` shows the album art. A tap area
with the action `media` and the command `play_pause`, `next`, or `previous`
controls the app that plays.

Now playing needs notification access. Inlay reads no notification. It needs
the access only to see the media sessions. Inlay asks for it when you place a
widget that reads `media`.

### device

`device.storageFree`, `device.storageTotal`, `device.memoryFree`,
`device.memoryTotal` (gigabytes, one decimal), `device.network` (`'wifi'`,
`'cellular'`, `'ethernet'`, or `'none'`), `device.ringer` (`'normal'`,
`'vibrate'`, or `'silent'`), `device.model`.

The ringer and the network update the widget while the app process runs.
All values update at least each 15 minutes. The Wi-Fi name is not here,
because Android gives it only with the location permission.

### weather

Weather is off until you turn it on in **Weather** and choose a place. Then
Inlay asks Open-Meteo for the weather of that place each hour, while a widget
reads `weather`.

`weather.enabled`, `weather.temp`, `weather.high`, `weather.low`,
`weather.text` (such as `'Overcast'`), `weather.code` (the WMO code),
`weather.isDay`, `weather.humidity` (percent), `weather.wind`,
`weather.place`, `weather.updated` (milliseconds), `weather.stale` (true when
the weather is older than 3 hours).

The unit of the temperature and the wind is the unit that you choose: Celsius
and km/h, or Fahrenheit and mph.

### plugin

A plugin app gives `plugin.<namespace>.<field>`, and
`plugin.<namespace>.available` (true when the plugin is on the phone and
turned on). [plugins.md](plugins.md) describes plugins.

## Limits

An expression has at most 2000 characters and at most 64 levels of nesting.
