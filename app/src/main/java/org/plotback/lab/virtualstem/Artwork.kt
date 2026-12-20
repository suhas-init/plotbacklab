package org.plotback.lab.virtualstem

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.*
import androidx.core.graphics.withScale
import kotlin.math.*
import org.plotback.lab.R
import org.plotback.lab.labCard

/** A 320-unit viewport shared by the screen and print renderer. */
internal class Ink(val canvas: Canvas, val fg: Int, val accent: Int, val blue: Int, val bg: Int) {
    private val p =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

    fun line(x: Number, y: Number, u: Number, v: Number, c: Int = fg, w: Float = 2f) {
        p.color = c
        p.strokeWidth = w
        p.style = Paint.Style.STROKE
        canvas.drawLine(x.toFloat(), y.toFloat(), u.toFloat(), v.toFloat(), p)
    }

    fun path(vararg xy: Int, c: Int = fg) {
        for (i in 2 until xy.size step 2) line(xy[i - 2], xy[i - 1], xy[i], xy[i + 1], c)
    }

    fun oval(x: Int, y: Int, a: Int, b: Int = a, c: Int = fg, fill: Boolean = false) {
        p.style = if (fill) Paint.Style.FILL else Paint.Style.STROKE
        p.strokeWidth = 2f
        p.color = c
        canvas.drawOval(
            (x - a).toFloat(),
            (y - b).toFloat(),
            (x + a).toFloat(),
            (y + b).toFloat(),
            p,
        )
    }

    fun text(value: String, x: Int, y: Int, c: Int = fg, size: Int = 14) {
        p.style = Paint.Style.FILL
        p.textSize = size.toFloat()
        p.color = c
        canvas.drawText(value, x.toFloat(), y + size * .34f, p)
    }

    fun arrow(x: Int, y: Int, u: Int, v: Int, c: Int = accent) {
        line(x, y, u, v, c)
        val angle = atan2((v - y).toDouble(), (u - x).toDouble())
        for (d in listOf(-.52, .52)) line(u, v, u - 8 * cos(angle + d), v - 8 * sin(angle + d), c)
    }
}

@Composable
internal fun Plate(description: String, h: Int = 188, draw: Ink.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Canvas(
        Modifier.fillMaxWidth().aspectRatio(320f / h).labCard().semantics {
            contentDescription = description
        }
    ) {
        val native = drawContext.canvas.nativeCanvas
        native.withScale(size.width / 320f, size.height / h, 0f, 0f) {
            Ink(
                    this,
                    c.onSurface.toArgb(),
                    c.primary.toArgb(),
                    c.secondary.toArgb(),
                    c.surface.toArgb(),
                )
                .draw()
        }
    }
}

@Composable
internal fun Studio.Schematic(board: Board, selected: Int, pin: Int) {
    if (board.parts.isEmpty()) return
    val solution = board.solve()
    Plate(
        s(R.string.vstem_circuit_schematic_numbered_parts_and_connections_are_l),
        board.parts.size * 67 + 24,
    ) {
        fun y(i: Int) = 46 + 67 * i
        // Reverse the third device in the common series loop to keep its return wire clear.
        val reverse =
            board.links.any { setOf(it.a, it.b) == setOf(3, 4) } &&
                board.links.any { setOf(it.a, it.b) == setOf(5, 1) } &&
                board.parts[2].kind != Kind.CELL
        fun x(p: Int) = if ((p % 2 == 0) xor (reverse && p / 2 == 2)) 91 else 229
        // Each jumper has its own routing lane. Dots at pins alone mean a junction.
        board.links.forEachIndexed { j, e ->
            val a = y(e.a / 2)
            val b = y(e.b / 2)
            val left = 78 - (j % 18) * 4
            val right = 320 - left
            val u = if (x(e.a) == 91) left else right
            val v = if (x(e.b) == 91) left else right
            val c = if (pin == e.a || pin == e.b) accent else blue
            val rail = max(a, b) + 13 + (j % 9) * 2
            if (u == v) path(x(e.a), a, u, a, v, b, x(e.b), b, c = c)
            else path(x(e.a), a, u, a, u, rail, v, rail, v, b, x(e.b), b, c = c)
        }
        board.parts.forEachIndexed { i, k ->
            val y = y(i)
            val c = if (i == selected) accent else fg
            if (i == selected && k.kind != Kind.CELL) {
                text("1", x(2 * i), y - 14, c, 12)
                text("2", x(2 * i + 1), y - 14, c, 12)
            }
            val value =
                when {
                    k.kind == Kind.CELL -> number(k.value) + " V"
                    k.load -> number(k.value) + " Ω"
                    else -> ""
                }
            text("${i+1}   $value", 160, y - 24, c, 15)
            if (i == selected) {
                line(114, y - 32, 114, y - 16, c, 3f)
                line(206, y - 32, 206, y - 16, c, 3f)
            }
            line(91, y, 138, y, c)
            line(182, y, 229, y, c)
            when (k.kind) {
                Kind.CELL -> {
                    path(138, y, 154, y, c = c)
                    line(154, y - 13, 154, y + 13, c)
                    line(166, y - 6, 166, y + 6, c, 4f)
                    line(166, y, 182, y, c)
                    text("+", 126, y - 11, c)
                    text("−", 194, y - 11, c)
                    path(209, y, 209, y + 6, 215, y + 6, 203, y + 6, c = c)
                    line(206, y + 9, 212, y + 9, c)
                }
                Kind.WIRE -> line(138, y, 182, y, c)
                Kind.SWITCH -> {
                    oval(138, y, 3, c = c)
                    oval(182, y, 3, c = c)
                    line(138, y, 180, if (k.ideal) y else y - 14, c)
                }
                Kind.R ->
                    path(
                        138,
                        y,
                        143,
                        y - 7,
                        151,
                        y + 7,
                        159,
                        y - 7,
                        167,
                        y + 7,
                        175,
                        y - 7,
                        182,
                        y,
                        c = c,
                    )
                else -> {
                    line(138, y, 148, y, c)
                    oval(160, y, 12, c = c)
                    line(172, y, 182, y, c)
                    if (k.kind == Kind.LAMP) {
                        line(152, y - 8, 168, y + 8, c)
                        line(152, y + 8, 168, y - 8, c)
                        if ((solution.readings.getOrNull(i)?.watts ?: 0.0) > 0) {
                            for (d in listOf(-1, 1)) line(
                                160 + d * 12,
                                y - 10,
                                160 + d * 19,
                                y - 16,
                                accent,
                            )
                        }
                    } else text(if (k.kind == Kind.VOLTS) "V" else "A", 160, y, c)
                }
            }
            for (p in 2 * i..2 * i + 1) {
                oval(x(p), y, 4, c = c, fill = true)
                if (p == pin) oval(x(p), y, 9, c = accent)
            }
            val amps = solution.readings.getOrNull(i)?.amps ?: 0.0
            if (amps != 0.0) {
                val d = if ((amps > 0) xor (reverse && i == 2)) 1 else -1
                arrow(113 - d * 9, y, 113 + d * 9, y, accent)
            }
        }
    }
}
