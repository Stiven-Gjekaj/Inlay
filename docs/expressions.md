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

## Limits

An expression has at most 2000 characters and at most 64 levels of nesting.
