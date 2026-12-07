package io.github.stivengjekaj.inlay.expr

/** The text is not a valid expression. [position] is the index of the character where the fault is. */
class ExprException(message: String, val position: Int) : Exception("$message (at $position)")
