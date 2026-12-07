package io.github.stivengjekaj.inlay.expr

/** A value of the expression language. */
sealed interface Value {
    data class Num(val v: Double) : Value

    data class Str(val v: String) : Value

    data class Bool(val v: Boolean) : Value

    /** No value: an unknown name, or a source with no data yet. */
    data object None : Value
}

/** The text form of a value. A whole number has no ".0". [Value.None] and NaN give "". */
fun Value.asText(): String = when (this) {
    is Value.Num -> when {
        v.isNaN() || v.isInfinite() -> ""
        v == Math.rint(v) && kotlin.math.abs(v) < 1e15 -> v.toLong().toString()
        else -> v.toString()
    }

    is Value.Str -> v

    is Value.Bool -> v.toString()

    Value.None -> ""
}

fun Value.truthy(): Boolean = when (this) {
    is Value.Num -> v != 0.0 && !v.isNaN()
    is Value.Str -> v.isNotEmpty()
    is Value.Bool -> v
    Value.None -> false
}
