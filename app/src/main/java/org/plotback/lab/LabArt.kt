package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

internal fun DrawScope.dashedGuide() =
    PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))

internal fun DrawScope.suspension(pivot: Offset, bob: Offset, c: ColorScheme, radius: Float) {
    val rail = Offset(1.45f * radius, 0f)
    drawLine(c.onSurface, pivot, bob, 2.dp.toPx())
    drawLine(c.onSurface, pivot - rail, pivot + rail, 5.dp.toPx(), StrokeCap.Round)
    drawCircle(c.onSurface, radius * .49f, pivot)
    drawCircle(c.primaryContainer, radius * .23f, pivot)
    val shine = bob - Offset(radius * .35f, radius * .42f)
    drawCircle(c.primaryContainer, radius + 2.dp.toPx(), bob)
    drawCircle(Brush.radialGradient(
        listOf(lerp(c.primary, Color.White, .55f), c.primary, lerp(c.primary, Color.Black, .35f)),
        shine, radius * 1.48f
    ), radius, bob)
    drawCircle(c.primary, radius, bob, style = Stroke(1.dp.toPx()))
    drawCircle(Color.White.copy(alpha = .82f), radius * .16f, shine)
}

// Static artwork for the launcher card. No simulation state or accessibility nodes.
@Composable
internal fun PendulumArtwork() {
    val c = MaterialTheme.colorScheme
    Canvas(Modifier.size(112.dp, 116.dp)) {
        val u = size.width / 112
        val pivot = Offset(54 * u, 18 * u)
        val radius = 78 * u
        val sweep = Size(2 * radius, 2 * radius)
        val origin = pivot - Offset(radius, radius)
        drawCircle(c.primary.copy(alpha = .07f), 52 * u)
        for (x in 0..6) for (y in 0..6) {
            drawCircle(c.primary.copy(alpha = .19f), u, Offset((8 + x * 16) * u, (10 + y * 16) * u))
        }
        drawLine(c.primary.copy(alpha = .6f), pivot, pivot + Offset(0f, radius),
            u, pathEffect = dashedGuide())
        drawArc(c.primary, 49f, 82f, false, origin, sweep,
            style = Stroke(2 * u, cap = StrokeCap.Round, pathEffect = dashedGuide()))
        drawArc(c.secondary, 60f, 30f, false, pivot - Offset(25 * u, 25 * u),
            Size(50 * u, 50 * u), style = Stroke(2 * u))
        drawCircle(c.secondary, 4 * u, pivot + Offset(0f, radius))
        suspension(pivot, pivot + Offset(39 * u, 67.55f * u), c, 15 * u)
    }
}

enum class Glyph { Back, Next, Play, Stop, Read, Access, Undo, Edit }

@Composable
internal fun LabGlyph(icon: Glyph, tint: Color) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.width / 20
        fun pt(x: Int, y: Int) = Offset(x * u, y * u)
        fun line(x: Int, y: Int, x2: Int, y2: Int) =
            drawLine(tint, pt(x, y), pt(x2, y2), 2 * u, StrokeCap.Round)
        when (icon) {
            Glyph.Next, Glyph.Back -> {
                val tip = if (icon == Glyph.Back) 3 else 17
                val tail = if (icon == Glyph.Back) 9 else 11
                line(3, 10, 17, 10)
                line(tip, 10, tail, 4)
                line(tip, 10, tail, 16)
            }
            Glyph.Stop -> drawRoundRect(tint, pt(3, 3), Size(14 * u, 14 * u),
                androidx.compose.ui.geometry.CornerRadius(3 * u))
            Glyph.Play -> drawPath(Path().apply {
                moveTo(4 * u, 2 * u)
                lineTo(18 * u, 10 * u)
                lineTo(4 * u, 18 * u)
                close()
            }, tint)
            Glyph.Read -> {
                line(2, 8, 2, 12)
                line(5, 6, 5, 14)
                line(8, 3, 8, 17)
                drawArc(tint, -48f, 96f, false, pt(6, 5), Size(10*u, 10*u), style = Stroke(2*u))
                drawArc(tint, -48f, 96f, false, pt(4, 1), Size(18*u, 18*u), style = Stroke(2*u))
            }
            Glyph.Access -> {
                drawCircle(tint, 2.4f * u, pt(10, 3))
                line(3, 7, 17, 7)
                line(10, 7, 10, 12)
                line(10, 12, 6, 18)
                line(10, 12, 14, 18)
            }
            Glyph.Undo -> {
                line(2, 7, 7, 2)
                line(2, 7, 7, 12)
                line(2, 7, 13, 7)
                drawArc(tint, -90f, 180f, false, pt(8, 7), Size(10*u, 10*u), style = Stroke(2*u))
                line(13, 17, 9, 17)
            }
            Glyph.Edit -> {
                line(3, 13, 14, 2)
                line(14, 2, 18, 6)
                line(18, 6, 7, 17)
                line(7, 17, 2, 18)
                line(2, 18, 3, 13)
                line(11, 5, 15, 9)
            }
        }
    }
}
