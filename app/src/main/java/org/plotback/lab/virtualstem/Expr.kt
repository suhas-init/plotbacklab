package org.plotback.lab.virtualstem

import kotlin.math.*

internal enum class MathProblem {
    SYNTAX,
    ZERO,
    DOMAIN,
    LIMIT,
    VARIABLE,
}

internal class Invalid(val issue: MathProblem) : IllegalArgumentException(issue.name)

internal data class Expr(val token: String, val children: List<Expr> = emptyList()) {
    val variable
        get() = children.isEmpty() && token.first().isLetter() && token != "pi"

    fun walk(): List<Expr> = listOf(this) + children.flatMap { it.walk() }

    fun variables() = walk().filter { it.variable }.map { it.token }.distinct()

    fun render(values: Map<String, Double> = emptyMap()): String {
        val args = children.map { it.render(values) }
        return when (token) {
            "neg" -> "−(" + args[0] + ")"
            "group" -> "(" + args[0] + ")"
            "%" -> "(" + args[0] + ")%"
            "sqrt" -> "√(" + args[0] + ")"
            "pi" -> "π"
            "=" -> args.joinToString(" = ")
            else ->
                if (args.isNotEmpty()) "(" + args.joinToString(" $token ") + ")"
                else
                    values[token]?.let { if (it < 0) "(" + number(it) + ")" else number(it) }
                        ?: token
        }
    }

    fun eval(values: Map<String, Double> = emptyMap()): Double {
        val args = children.map { it.eval(values) }
        val x = args.firstOrNull() ?: 0.0
        val y = args.lastOrNull() ?: 0.0
        val result =
            when (token) {
                "pi" -> PI
                "group" -> x
                "neg" -> -x
                "+" -> x + y
                "-" -> x - y
                "*" -> x * y
                "/" -> if (y == 0.0) throw Invalid(MathProblem.ZERO) else x / y
                "sqrt" -> if (x < 0) throw Invalid(MathProblem.DOMAIN) else sqrt(x)
                "^" -> if (x == 0.0 && y <= 0) throw Invalid(MathProblem.DOMAIN) else x.pow(y)
                "%" -> x / 100
                "=" -> if (abs(x - y) <= 1e-10 * max(1.0, max(abs(x), abs(y)))) 1.0 else 0.0
                else ->
                    token.toDoubleOrNull() ?: values[token] ?: throw Invalid(MathProblem.VARIABLE)
            }
        if (result.isNaN()) throw Invalid(MathProblem.DOMAIN)
        if (!result.isFinite()) throw Invalid(MathProblem.LIMIT)
        return result
    }
}

/** One optional top-level equality. Multiplication must be explicit. No code execution. */
internal class Parser(input: String) {
    private val source =
        input
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace("π", "pi")
            .replace("√", "sqrt")
    private var pos = 0

    private fun peek() = source.getOrNull(pos)

    private fun space() {
        while (peek()?.isWhitespace() == true) pos++
    }

    private fun take(c: Char): Boolean {
        space()
        if (peek() != c) return false
        pos++
        return true
    }

    private fun bad(): Nothing = throw Invalid(MathProblem.SYNTAX)

    fun parse(): Expr {
        if (source.length > 128) throw Invalid(MathProblem.LIMIT)
        val left = sum()
        val root = if (take('=')) Expr("=", listOf(left, sum())) else left
        space()
        if (pos != source.length) bad()
        if (root.variables().size > 8 || root.walk().size > 64) throw Invalid(MathProblem.LIMIT)
        return root
    }

    private fun sum(): Expr {
        var a = product()
        while (take('+') || take('-')) a = Expr(source[pos - 1].toString(), listOf(a, product()))
        return a
    }

    private fun product(): Expr {
        var a = unary()
        while (take('*') || take('/')) a = Expr(source[pos - 1].toString(), listOf(a, unary()))
        return a
    }

    private fun unary(): Expr {
        if (take('-')) return Expr("neg", listOf(unary()))
        val base = atom()
        val percent = if (take('%')) Expr("%", listOf(base)) else base
        return if (take('^')) Expr("^", listOf(percent, unary())) else percent
    }

    private fun atom(): Expr {
        if (take('(')) return group("group")
        val start = pos
        if (peek()?.isLetter() == true) {
            while (peek()?.isLetter() == true) pos++
            val name = source.substring(start, pos)
            if (name == "sqrt") return if (take('(')) group("sqrt") else bad()
            if (name.length > 1 && name != "pi") bad()
            return Expr(name)
        }
        while (peek()?.isDigit() == true || peek() == '.') pos++
        val n = source.substring(start, pos)
        if (n.toDoubleOrNull() == null) bad()
        return Expr(n)
    }

    private fun group(token: String): Expr {
        val inside = sum()
        if (!take(')')) bad()
        return Expr(token, listOf(inside))
    }
}
