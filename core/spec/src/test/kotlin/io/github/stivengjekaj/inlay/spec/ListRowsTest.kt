package io.github.stivengjekaj.inlay.spec

import io.github.stivengjekaj.inlay.expr.Value
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ListRowsTest {
    private val ink = ArgbColor(0xFF15171C.toInt())
    private val gray = ArgbColor(0xFF888888.toInt())

    private val list = ListLayer(
        id = "l",
        frame = Frame(10f, 10f, 200f, 120f),
        source = "calendar.events",
        rowHeight = 30f,
        row = listOf(TextLayer("t", Frame(4f, 4f, 190f, 20f), text = "{item.title} at {item.time} {theme.mark}", size = 12f, color = ink))
    )

    private fun events(count: Int): (String) -> Value = { name ->
        when {
            name == "calendar.events.count" -> Value.Num(count.toDouble())

            name == "theme.mark" -> Value.Str("*")

            name.startsWith("calendar.events.") -> {
                val (i, key) = name.removePrefix("calendar.events.").split('.')
                Value.Str("$key$i")
            }

            else -> Value.None
        }
    }

    private fun texts(rows: List<WidgetSpec>) = rows.map { (it.layers.first() as TextLayer).text }

    @Test
    fun itemScope() {
        val rows = ListRows.rows(list, events(2))
        assertEquals(listOf("title0 at time0 *", "title1 at time1 *"), texts(rows))
        assertEquals(200f, rows[0].designWidth)
        assertEquals(30f, rows[0].designHeight)
    }

    @Test
    fun listIsCappedAt20() = assertEquals(ListLayer.MAX_ROWS, ListRows.rows(list, events(500)).size)

    @Test
    fun noCountGivesNoRows() {
        assertEquals(0, ListRows.rows(list, { Value.None }).size)
        assertEquals(0, ListRows.rows(list, events(-3)).size)
    }

    @Test
    fun dividerAddsALineToAllRowsButTheLast() {
        val rows = ListRows.rows(list.copy(divider = gray), events(3))
        assertEquals(listOf(2, 2, 1), rows.map { it.layers.size })
        val line = rows[0].layers.last() as RectLayer
        assertEquals(Frame(0f, 29f, 200f, 1f), line.frame)
        assertEquals(Fill.Solid(gray), line.fill)
    }

    @Test
    fun rowsTakeTheGivenWidth() {
        val rows = ListRows.rows(list.copy(divider = gray), events(2), widthUnits = 300f)
        assertEquals(300f, rows[0].designWidth)
        assertEquals(300f, (rows[0].layers.last() as RectLayer).frame.width)
    }
}
