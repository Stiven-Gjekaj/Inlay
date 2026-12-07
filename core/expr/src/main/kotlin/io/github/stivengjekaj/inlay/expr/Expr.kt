package io.github.stivengjekaj.inlay.expr

/**
 * The expression language of Inlay. It has no loops, no I/O, and no side effects, so each evaluation ends.
 * Design section 7.2.
 */
object Expr {
    const val MAX_LENGTH = 2000

    fun parse(text: String): Node {
        if (text.length > MAX_LENGTH) throw ExprException("The expression is longer than $MAX_LENGTH characters", MAX_LENGTH)
        return Parser(Lexer.tokens(text)).parseAll()
    }

    /** The value of [node]. [scope] gives the value of a name, or [Value.None]. */
    fun eval(node: Node, scope: (String) -> Value): Value = when (node) {
        is Node.Literal -> node.value

        is Node.Ref -> scope(node.name)

        is Node.Unary -> {
            val v = eval(node.operand, scope)
            if (node.op == "!") {
                Value.Bool(!v.truthy())
            } else if (v is Value.Num) {
                Value.Num(-v.v)
            } else {
                Value.None
            }
        }

        is Node.Binary -> binary(node, scope)

        is Node.Call -> if (node.name == "if") {
            if (eval(node.args[0], scope).truthy()) eval(node.args[1], scope) else eval(node.args[2], scope)
        } else {
            Functions.call(node.name, node.args.map { eval(it, scope) })
        }
    }

    /** All the names that the expression reads. */
    fun references(node: Node): Set<String> = when (node) {
        is Node.Literal -> emptySet()
        is Node.Ref -> setOf(node.name)
        is Node.Unary -> references(node.operand)
        is Node.Binary -> references(node.left) + references(node.right)
        is Node.Call -> node.args.flatMap { references(it) }.toSet()
    }

    private fun binary(node: Node.Binary, scope: (String) -> Value): Value {
        when (node.op) {
            "&&" -> return Value.Bool(eval(node.left, scope).truthy() && eval(node.right, scope).truthy())
            "||" -> return Value.Bool(eval(node.left, scope).truthy() || eval(node.right, scope).truthy())
        }
        val a = eval(node.left, scope)
        val b = eval(node.right, scope)
        return when (node.op) {
            "==" -> Value.Bool(same(a, b))

            "!=" -> Value.Bool(!same(a, b))

            "<", "<=", ">", ">=" -> {
                if (a !is Value.Num || b !is Value.Num) {
                    Value.Bool(false)
                } else {
                    Value.Bool(
                        when (node.op) {
                            "<" -> a.v < b.v
                            "<=" -> a.v <= b.v
                            ">" -> a.v > b.v
                            else -> a.v >= b.v
                        }
                    )
                }
            }

            "+" -> when {
                a is Value.Str || b is Value.Str -> Value.Str(a.asText() + b.asText())
                a is Value.Num && b is Value.Num -> Value.Num(a.v + b.v)
                else -> Value.None
            }

            else -> {
                if (a !is Value.Num || b !is Value.Num) {
                    Value.None
                } else {
                    Value.Num(
                        when (node.op) {
                            "-" -> a.v - b.v
                            "*" -> a.v * b.v
                            "/" -> if (b.v == 0.0) Double.NaN else a.v / b.v
                            else -> if (b.v == 0.0) Double.NaN else a.v % b.v
                        }
                    )
                }
            }
        }
    }

    private fun same(a: Value, b: Value): Boolean = when {
        a is Value.Num && b is Value.Num -> a.v == b.v
        else -> a == b
    }
}
