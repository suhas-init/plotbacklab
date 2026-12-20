package org.plotback.lab.virtualstem

import org.junit.Assert.*
import org.junit.Test

class MathTest {
    @Test
    fun groupsAndBranches() {
        val t = Parser("(x+2)/y^2").parse()
        assertEquals(listOf("/", "group", "+", "x", "2", "^", "y", "2"), t.walk().map { it.token })
        assertEquals(listOf("x", "y"), t.variables())
        assertEquals(2.0, t.eval(mapOf("x" to 6.0, "y" to 2.0)), 1e-10)
    }

    @Test
    fun precedenceAndUnits() {
        for ((s, n) in
            mapOf(
                "2^3^2" to 512.0,
                "-3^2" to -9.0,
                "2^-2" to .25,
                "√(9+16)" to 5.0,
                "10%*25" to 2.5,
                ".1+.2=.3" to 1.0,
                "2=3" to 0.0,
            )) {
            assertEquals(n, Parser(s).parse().eval(), 1e-10)
        }
    }

    @Test
    fun rejectsInvalid() {
        for (s in
            listOf(
                "",
                "(1+2",
                "1 2",
                "1/0",
                "sqrt(-1)",
                "0^0",
                "1..2",
                "a",
                "10^999",
                "a();",
                "2x",
                "1=2=3",
                "-".repeat(160),
            )) {
            assertThrows(s, Invalid::class.java) { Parser(s).parse().eval() }
        }
    }
}
