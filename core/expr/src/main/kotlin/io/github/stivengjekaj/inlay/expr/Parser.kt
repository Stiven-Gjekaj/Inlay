package io.github.stivengjekaj.inlay.expr

/** A recursive descent parser. It checks the length, the depth, the function names, and the argument counts. */
internal class Parser(private val tokens: List<Token>) {
    private var index = 0
    private var depth = 0

    fun parseAll(): Node {
        val node = or()
        val t = peek()
        if (t.type != TokenType.END) throw ExprException("Unexpected '${t.text}'", t.position)
        return node
    }

    private fun peek() = tokens[index]

    private fun next() = tokens[index++]

    private fun isOp(vararg ops: String) = peek().type == TokenType.OPERATOR && peek().text in ops

    private fun binaryLevel(ops: Array<String>, lower: () -> Node): Node {
        var left = lower()
        while (isOp(*ops)) {
            val op = next().text
            left = Node.Binary(op, left, lower())
        }
        return left
    }

    private fun or(): Node = binaryLevel(arrayOf("||")) { and() }

    private fun and(): Node = binaryLevel(arrayOf("&&")) { equality() }

    private fun equality(): Node = binaryLevel(arrayOf("==", "!=")) { comparison() }

    private fun comparison(): Node = binaryLevel(arrayOf("<", "<=", ">", ">=")) { additive() }

    private fun additive(): Node = binaryLevel(arrayOf("+", "-")) { multiplicative() }

    private fun multiplicative(): Node = binaryLevel(arrayOf("*", "/", "%")) { unary() }

    private fun unary(): Node = if (isOp("!", "-")) {
        val op = next()
        nested(op.position) { Node.Unary(op.text, unary()) }
    } else {
        primary()
    }

    private fun <T> nested(position: Int, block: () -> T): T {
        if (++depth > MAX_DEPTH) throw ExprException("The expression is nested more than $MAX_DEPTH levels deep", position)
        try {
            return block()
        } finally {
            depth--
        }
    }

    private fun primary(): Node {
        val t = next()
        return when (t.type) {
            TokenType.NUMBER -> Node.Literal(Value.Num(t.text.toDoubleOrNull() ?: throw ExprException("Bad number '${t.text}'", t.position)))

            TokenType.STRING -> Node.Literal(Value.Str(t.text))

            TokenType.LPAREN -> nested(t.position) {
                val inner = or()
                val close = next()
                if (close.type != TokenType.RPAREN) throw ExprException("Expected ')'", close.position)
                inner
            }

            TokenType.NAME -> when {
                peek().type == TokenType.LPAREN -> call(t)
                t.text == "true" -> Node.Literal(Value.Bool(true))
                t.text == "false" -> Node.Literal(Value.Bool(false))
                t.text == "none" -> Node.Literal(Value.None)
                else -> Node.Ref(t.text)
            }

            else -> throw ExprException(if (t.type == TokenType.END) "The expression ends too early" else "Unexpected '${t.text}'", t.position)
        }
    }

    private fun call(name: Token): Node = nested(name.position) {
        val arity = Functions.arity[name.text] ?: throw ExprException("Unknown function '${name.text}'", name.position)
        next()
        val args = mutableListOf<Node>()
        if (peek().type != TokenType.RPAREN) {
            args += or()
            while (peek().type == TokenType.COMMA) {
                next()
                args += or()
            }
        }
        val close = next()
        if (close.type != TokenType.RPAREN) throw ExprException("Expected ')'", close.position)
        if (args.size !in arity) throw ExprException("'${name.text}' takes ${Functions.describe(arity)} arguments, not ${args.size}", name.position)
        Node.Call(name.text, args)
    }

    companion object {
        const val MAX_DEPTH = 64
    }
}
