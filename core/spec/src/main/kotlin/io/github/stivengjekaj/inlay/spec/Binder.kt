package io.github.stivengjekaj.inlay.spec

import io.github.stivengjekaj.inlay.expr.Expr
import io.github.stivengjekaj.inlay.expr.ExprException
import io.github.stivengjekaj.inlay.expr.Node
import io.github.stivengjekaj.inlay.expr.Value
import io.github.stivengjekaj.inlay.expr.asText
import io.github.stivengjekaj.inlay.expr.truthy

/**
 * Turns a spec with bindings and text parts into a plain spec for one set of values, so that the renderer needs no
 * knowledge of expressions. A binding that fails keeps the constant value of its property.
 *
 * Bindable names: visible, opacity, x, y, width, height, rotation, text, size, color, fill.color, stroke.color,
 * stroke.width, cornerRadius, font. A text holds parts in braces, such as "{battery.level}%". "{{" writes "{".
 */
object Binder {
    private const val CACHE_SIZE = 200

    /** A parse that failed. The cache keeps it too, so that a bad expression does not parse again each minute. */
    private val failed = Node.Literal(Value.None)

    private val cache = object : LinkedHashMap<String, Node>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Node>?) = size > CACHE_SIZE
    }

    fun bind(spec: WidgetSpec, scope: (String) -> Value): WidgetSpec = spec.copy(layers = spec.layers.map { bindLayer(it, scope) })

    /** All the names that the bindings and text parts of the spec read. Native clock text is not here: it needs no update. */
    fun references(spec: WidgetSpec): Set<String> = spec.layers.flatMap { layerReferences(it) }.toSet()

    private fun layerReferences(layer: Layer): Set<String> {
        val own = layer.bindings.values.flatMap { parsed(it)?.let(Expr::references).orEmpty() }
        val parts = (layer as? TextLayer)?.let { t -> textParts(t.text).flatMap { parsed(it)?.let(Expr::references).orEmpty() } }.orEmpty()
        val children = (layer as? GroupLayer)?.children?.flatMap { layerReferences(it) }.orEmpty()
        val list = (layer as? ListLayer)?.let { l ->
            l.row.flatMap { layerReferences(it) }.filterNot { it.startsWith("item.") } + "${l.source}.count"
        }.orEmpty()
        return (own + parts + children + list).toSet()
    }

    private fun parsed(text: String): Node? = synchronized(cache) {
        cache.getOrPut(text) {
            try {
                Expr.parse(text)
            } catch (e: ExprException) {
                failed
            }
        }
    }.takeIf { it !== failed }

    private fun bindLayer(layer: Layer, scope: (String) -> Value): Layer {
        val group = layer as? GroupLayer
        val text = layer as? TextLayer
        if (layer.bindings.isEmpty() && group == null && (text == null || '{' !in text.text)) return layer
        val b = Bound(layer.bindings, scope)
        val f = layer.frame
        val frame = Frame(b.num("x", f.x), b.num("y", f.y), b.num("width", f.width), b.num("height", f.height), b.num("rotation", f.rotation))
        val opacity = b.num("opacity", layer.opacity)
        val visible = b.bool("visible", layer.visible)
        return when (layer) {
            is RectLayer -> layer.copy(
                frame = frame,
                opacity = opacity,
                visible = visible,
                fill = b.fill(layer.fill),
                stroke = b.stroke(layer.stroke),
                cornerRadius = b.num("cornerRadius", layer.cornerRadius)
            )

            is EllipseLayer -> layer.copy(frame = frame, opacity = opacity, visible = visible, fill = b.fill(layer.fill), stroke = b.stroke(layer.stroke))

            is TextLayer -> layer.copy(
                frame = frame,
                opacity = opacity,
                visible = visible,
                text = layer.bindings["text"]?.let { b.text("text", layer.text) } ?: fillParts(layer.text, scope),
                size = b.num("size", layer.size),
                color = b.color("color", layer.color),
                font = b.text("font", layer.font)
            )

            is GroupLayer -> layer.copy(frame = frame, opacity = opacity, visible = visible, children = layer.children.map { bindLayer(it, scope) })

            is ClockLayer -> layer.copy(
                frame = frame,
                opacity = opacity,
                visible = visible,
                size = b.num("size", layer.size),
                color = b.color("color", layer.color)
            )

            is TapLayer -> layer.copy(frame = frame, opacity = opacity, visible = visible)

            is ListLayer -> layer.copy(frame = frame, opacity = opacity, visible = visible)

            is ImageLayer -> layer.copy(frame = frame, opacity = opacity, visible = visible, cornerRadius = b.num("cornerRadius", layer.cornerRadius))

            is PathLayer -> layer.copy(frame = frame, opacity = opacity, visible = visible, fill = b.fill(layer.fill), stroke = b.stroke(layer.stroke))
        }
    }

    private class Bound(private val bindings: Map<String, String>, private val scope: (String) -> Value) {
        private fun value(name: String): Value? = bindings[name]?.let { parsed(it) }?.let { Expr.eval(it, scope) }

        fun num(name: String, constant: Float): Float {
            val v = (value(name) as? Value.Num)?.v ?: return constant
            return if (v.isNaN() || v.isInfinite()) constant else v.toFloat()
        }

        fun bool(name: String, constant: Boolean): Boolean = value(name)?.truthy() ?: constant

        fun text(name: String, constant: String): String = value(name)?.asText() ?: constant

        fun color(name: String, constant: ArgbColor): ArgbColor {
            val s = (value(name) as? Value.Str)?.v ?: return constant
            return try {
                ArgbColor.parse(s)
            } catch (e: SpecException) {
                constant
            }
        }

        fun fill(fill: Fill?): Fill? = if (fill is Fill.Solid) Fill.Solid(color("fill.color", fill.color)) else fill

        fun stroke(stroke: Stroke?): Stroke? = stroke?.let { Stroke(num("stroke.width", it.width), color("stroke.color", it.color)) }
    }

    /** The expressions inside braces in [text]. */
    private fun textParts(text: String): List<String> = buildList {
        walk(text) {
            add(it)
            ""
        }
    }

    private fun fillParts(text: String, scope: (String) -> Value): String =
        walk(text) { part -> parsed(part)?.let { Expr.eval(it, scope).asText() } ?: "{$part}" }

    /** Walks [text]: "{{" and "}}" are one brace, and each "{part}" becomes [onPart] of the part. */
    private inline fun walk(text: String, onPart: (String) -> String): String {
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c == '{' && text.startsWith("{{", i) -> out.append('{').also { i += 2 }

                c == '}' && text.startsWith("}}", i) -> out.append('}').also { i += 2 }

                c == '{' -> {
                    val end = text.indexOf('}', i + 1)
                    if (end < 0) {
                        out.append(text, i, text.length)
                        i = text.length
                    } else {
                        out.append(onPart(text.substring(i + 1, end)))
                        i = end + 1
                    }
                }

                else -> out.append(c).also { i++ }
            }
        }
        return out.toString()
    }
}

/** The first part of each name: "battery.level" gives "battery". */
fun namespaces(references: Set<String>): Set<String> = references.map { it.substringBefore('.') }.toSet()
