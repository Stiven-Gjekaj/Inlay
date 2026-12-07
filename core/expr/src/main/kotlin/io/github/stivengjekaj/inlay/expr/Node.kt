package io.github.stivengjekaj.inlay.expr

/** A parsed expression. */
sealed interface Node {
    data class Literal(val value: Value) : Node

    data class Ref(val name: String) : Node

    data class Unary(val op: String, val operand: Node) : Node

    data class Binary(val op: String, val left: Node, val right: Node) : Node

    data class Call(val name: String, val args: List<Node>) : Node
}
