package io.github.stivengjekaj.inlay.expr

import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToInt

/** The functions of the expression language. Each one is pure. */
internal object Functions {
    private const val MANY = Int.MAX_VALUE

    val arity: Map<String, IntRange> = mapOf(
        "if" to 3..3,
        "round" to 1..2,
        "floor" to 1..1,
        "ceil" to 1..1,
        "abs" to 1..1,
        "min" to 1..MANY,
        "max" to 1..MANY,
        "clamp" to 3..3,
        "format" to 1..MANY,
        "pad" to 2..2,
        "upper" to 1..1,
        "lower" to 1..1,
        "len" to 1..1,
        "mix" to 3..3,
        "alpha" to 2..2
    )

    fun describe(range: IntRange): String = when {
        range.first == range.last -> "${range.first}"
        range.last == MANY -> "${range.first} or more"
        else -> "${range.first} to ${range.last}"
    }

    /** Calls a function on values that the evaluator computed. "if" never comes here, because it is lazy. */
    fun call(name: String, args: List<Value>): Value = when (name) {
        "round" -> num(args[0]) { x ->
            val digits = (args.getOrNull(1) as? Value.Num)?.v?.toInt() ?: 0
            val f = 10.0.pow(digits)
            floor(x * f + 0.5) / f
        }

        "floor" -> num(args[0]) { floor(it) }

        "ceil" -> num(args[0]) { kotlin.math.ceil(it) }

        "abs" -> num(args[0]) { kotlin.math.abs(it) }

        "min" -> numbers(args)?.minOrNull()?.let { Value.Num(it) } ?: Value.None

        "max" -> numbers(args)?.maxOrNull()?.let { Value.Num(it) } ?: Value.None

        "clamp" -> numbers(args)?.let { (x, lo, hi) -> Value.Num(x.coerceIn(lo, maxOf(lo, hi))) } ?: Value.None

        "format" -> Value.Str(
            args.drop(1).foldIndexed(args[0].asText()) { i, acc, v -> acc.replace("{$i}", v.asText()) }
        )

        "pad" -> {
            val x = args[0] as? Value.Num
            val width = (args[1] as? Value.Num)?.v?.toInt() ?: 0
            if (x == null) Value.None else Value.Str(x.asText().padStart(width.coerceIn(0, 64), '0'))
        }

        "upper" -> Value.Str(args[0].asText().uppercase())

        "lower" -> Value.Str(args[0].asText().lowercase())

        "len" -> Value.Num(args[0].asText().length.toDouble())

        "mix" -> {
            val a = color(args[0])
            val b = color(args[1])
            val t = (args[2] as? Value.Num)?.v?.coerceIn(0.0, 1.0)
            if (a == null || b == null || t == null) {
                Value.None
            } else {
                var out = 0L
                for (shift in intArrayOf(24, 16, 8, 0)) {
                    val ca = (a shr shift) and 0xFF
                    val cb = (b shr shift) and 0xFF
                    out = out or ((ca + (cb - ca) * t).roundToInt().toLong().coerceIn(0, 255) shl shift)
                }
                Value.Str("#%08X".format(out))
            }
        }

        "alpha" -> {
            val c = color(args[0])
            val a = (args[1] as? Value.Num)?.v?.coerceIn(0.0, 1.0)
            if (c == null || a == null) Value.None else Value.Str("#%08X".format((c and 0xFFFFFFL) or ((a * 255).roundToInt().toLong() shl 24)))
        }

        else -> Value.None
    }

    private inline fun num(v: Value, f: (Double) -> Double): Value = if (v is Value.Num) Value.Num(f(v.v)) else Value.None

    private fun numbers(args: List<Value>): List<Double>? = args.map { (it as? Value.Num)?.v ?: return null }

    /** "#AARRGGBB" or "#RRGGBB" as a number, or null. */
    private fun color(v: Value): Long? {
        val s = (v as? Value.Str)?.v ?: return null
        if (!s.startsWith("#")) return null
        val hex = s.substring(1)
        val n = hex.toLongOrNull(16) ?: return null
        return when (hex.length) {
            6 -> n or 0xFF000000L
            8 -> n
            else -> null
        }
    }
}
