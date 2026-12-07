package io.github.stivengjekaj.inlay.expr

import io.github.stivengjekaj.inlay.expr.Value.Bool
import io.github.stivengjekaj.inlay.expr.Value.None
import io.github.stivengjekaj.inlay.expr.Value.Num
import io.github.stivengjekaj.inlay.expr.Value.Str
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ExprTest {
    private fun eval(text: String, values: Map<String, Value> = emptyMap()): Value = Expr.eval(Expr.parse(text)) { values[it] ?: None }

    @Test fun precedence() = assertEquals(Num(7.0), eval("1 + 2 * 3"))

    @Test fun parentheses() = assertEquals(Num(9.0), eval("(1 + 2) * 3"))

    @Test fun unaryMinus() = assertEquals(Num(-1.0), eval("-(2 - 1)"))

    @Test fun modulo() = assertEquals(Num(1.0), eval("7 % 3"))

    @Test fun comparisonAndLogic() = assertEquals(Bool(true), eval("2 < 3 && !(1 == 2)"))

    @Test fun stringEquality() = assertEquals(Bool(true), eval("'ac' == \"ac\""))

    @Test fun references() = assertEquals(Num(72.0), eval("battery.level", mapOf("battery.level" to Num(72.0))))

    @Test fun unknownReferenceIsNone() = assertEquals(None, eval("calendar.next.title"))

    @Test fun noneArithmeticIsNone() = assertEquals(None, eval("x + 1"))

    @Test fun noneComparisonIsFalse() = assertEquals(Bool(false), eval("x < 1"))

    @Test fun ifIsLazy() = assertEquals(Num(1.0), eval("if(true, 1, 1 / 0)"))

    @Test fun textJoin() = assertEquals(Str("72%"), eval("battery.level + '%'", mapOf("battery.level" to Num(72.0))))

    @Test fun numberText() {
        assertEquals("72", Num(72.0).asText())
        assertEquals("1.5", Num(1.5).asText())
        assertEquals("", None.asText())
    }

    @Test fun format() = assertEquals(Str("a 1 b"), eval("format('a {0} b', 1)"))

    @Test fun pad() = assertEquals(Str("07"), eval("pad(7, 2)"))

    @Test fun roundDigits() = assertEquals(Num(1.24), eval("round(1.2351, 2)"))

    @Test fun clamp() = assertEquals(Num(100.0), eval("clamp(140, 0, 100)"))

    @Test fun minMax() = assertEquals(Num(3.0), eval("max(1, min(5, 3), 2)"))

    @Test fun textFunctions() = assertEquals(Str("AB3"), eval("upper('ab') + len('abc')"))

    @Test fun mixColors() = assertEquals(Str("#FF808080"), eval("mix('#FF000000', '#FFFFFFFF', 0.5)"))

    @Test fun alphaColor() = assertEquals(Str("#80FFFFFF"), eval("alpha('#FFFFFFFF', 0.5)"))

    @Test fun divisionByZeroIsNaN() = assertTrue((eval("1 / 0") as Num).v.isNaN())

    @Test fun referencesAreListed() =
        assertEquals(setOf("battery.level", "time.hour"), Expr.references(Expr.parse("battery.level + time.hour * 2")))

    @Test fun rejectsTooLong() {
        assertThrows<ExprException> { Expr.parse("1+".repeat(1001) + "1") }
    }

    @Test fun rejectsTooDeep() {
        assertThrows<ExprException> { Expr.parse("(".repeat(65) + "1" + ")".repeat(65)) }
    }

    @Test fun errorHasPosition() = assertEquals(4, assertThrows<ExprException> { Expr.parse("1 + * 2") }.position)

    @Test fun unknownFunctionIsError() {
        assertThrows<ExprException> { Expr.parse("explode(1)") }
    }

    @Test fun wrongArgumentCountIsError() {
        assertThrows<ExprException> { Expr.parse("clamp(1, 2)") }
    }

    @Test fun unclosedStringIsError() {
        assertThrows<ExprException> { Expr.parse("'abc") }
    }

    @Test fun trailingTextIsError() {
        assertThrows<ExprException> { Expr.parse("1 2") }
    }
}
