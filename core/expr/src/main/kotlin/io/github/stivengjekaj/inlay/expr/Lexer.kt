package io.github.stivengjekaj.inlay.expr

internal enum class TokenType { NUMBER, STRING, NAME, OPERATOR, LPAREN, RPAREN, COMMA, END }

internal data class Token(val type: TokenType, val text: String, val position: Int)

/** Splits an expression into tokens. Names can hold dots, such as `battery.level`. */
internal object Lexer {
    private val operators = listOf("&&", "||", "==", "!=", "<=", ">=", "<", ">", "+", "-", "*", "/", "%", "!")

    fun tokens(text: String): List<Token> {
        val out = mutableListOf<Token>()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                c.isWhitespace() -> i++

                c.isDigit() || (c == '.' && i + 1 < text.length && text[i + 1].isDigit()) -> {
                    val start = i
                    while (i < text.length && (text[i].isDigit() || text[i] == '.')) i++
                    out += Token(TokenType.NUMBER, text.substring(start, i), start)
                }

                c == '\'' || c == '"' -> {
                    val start = i
                    val end = text.indexOf(c, i + 1)
                    if (end < 0) throw ExprException("A text has no closing quote", start)
                    out += Token(TokenType.STRING, text.substring(i + 1, end), start)
                    i = end + 1
                }

                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < text.length && (text[i].isLetterOrDigit() || text[i] == '_' || text[i] == '.')) i++
                    out += Token(TokenType.NAME, text.substring(start, i), start)
                }

                c == '(' -> out += Token(TokenType.LPAREN, "(", i++)

                c == ')' -> out += Token(TokenType.RPAREN, ")", i++)

                c == ',' -> out += Token(TokenType.COMMA, ",", i++)

                else -> {
                    val op = operators.firstOrNull { text.startsWith(it, i) } ?: throw ExprException("Unknown character '$c'", i)
                    out += Token(TokenType.OPERATOR, op, i)
                    i += op.length
                }
            }
        }
        out += Token(TokenType.END, "", text.length)
        return out
    }
}
