package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.plotback.lab.domain.Point
import kotlin.math.*

val Mint = Color(0xFF76F1D3)
val Gold = Color(0xFFFFCE72)
val Lilac = Color(0xFFC0BAFF)
val Ink = Color(0xFF081525)

fun palette(contrast: Boolean) = darkColorScheme(
    primary = Mint, onPrimary = Ink, secondary = Lilac, onSecondary = Ink,
    background = if (contrast) Color.Black else Color(0xFF0B1220),
    surface = if (contrast) Color.Black else Color(0xFF162337),
    surfaceVariant = if (contrast) Color(0xFF121212) else Color(0xFF213350),
    onBackground = Color.White, onSurface = Color.White,
    onSurfaceVariant = if (contrast) Color.White else Color(0xFFC2D0E8),
    outline = if (contrast) Color.White else Color(0xFF869BBF)
)

@Composable
fun Display(text: String) {
    Text(text, fontSize = 33.sp, lineHeight = 39.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-0.9).sp, modifier = Modifier.semantics { heading() })
}

@Composable
fun Body(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, color = color, fontSize = 18.sp, lineHeight = 26.sp)
}

@Composable
fun Label(text: String, color: Color = Mint) {
    Text(text, color = color, fontSize = 14.sp, letterSpacing = 1.3.sp,
        fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(scheme.surface, shape)
        .border(1.dp, scheme.outline.copy(alpha = if (scheme.background == Color.Black) 1f else .32f), shape)
        .padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
fun Action(text: String, primary: Boolean = true, enabled: Boolean = true, onClick: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
    val shape = RoundedCornerShape(16.dp)
    val label = @Composable {
        Text(text, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
    if (primary) {
        Button(onClick, modifier, enabled, shape) { label() }
    } else {
        OutlinedButton(onClick, modifier, enabled, shape) { label() }
    }
}

@Composable
fun Option(text: String, chosen: Boolean, spoken: String? = null, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp).semantics {
        selected = chosen
    }, shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(if (chosen) 2.dp else 1.dp,
            if (chosen) Mint else colors.outline),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (chosen) Mint.copy(alpha = .12f) else Color.Transparent,
            contentColor = if (chosen) Mint else Color.White
        )) {
        val label = if (spoken == null) Modifier else Modifier.clearAndSetSemantics { contentDescription = spoken }
        Text(text, Modifier.weight(1f).then(label), fontSize = 18.sp)
        if (chosen) Text("✓", Modifier.clearAndSetSemantics {}, fontSize = 20.sp)
    }
}

private fun DrawScope.grid() {
    val step = 22.dp.toPx()
    for (i in 1..(size.width / step).toInt()) {
        for (j in 1..(size.height / step).toInt()) {
            drawCircle(Color.White.copy(alpha = 0.15f), 1.dp.toPx(), Offset(i * step, j * step))
        }
    }
}

@Composable
fun Pendulum(position: () -> Float) {
    val surface = MaterialTheme.colorScheme.surface
    Canvas(Modifier.fillMaxWidth().height(186.dp).background(
        Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, surface)), RoundedCornerShape(26.dp)
    )) {
        grid()
        val pivot = Offset(center.x, 30.dp.toPx())
        val length = min(size.height * .68f, size.width * .5f)
        fun at(value: Float): Offset {
            val angle = value * .84f
            return pivot + Offset(length * sin(angle), length * cos(angle))
        }
        val arc = Path().apply {
            for (i in -50..50) {
                val point = at(i / 50f)
                if (i == -50) moveTo(point.x, point.y) else lineTo(point.x, point.y)
            }
        }
        drawPath(arc, Lilac, style = Stroke(2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()))))
        for (x in listOf(-1f, 0f, 1f)) {
            drawLine(Lilac.copy(alpha = .33f), pivot, at(x), 1.dp.toPx())
            drawCircle(Lilac, 4.dp.toPx(), at(x))
        }
        val bob = at(position())
        drawLine(Mint, pivot, bob, 3.dp.toPx())
        drawLine(Mint, pivot - Offset(18.dp.toPx(), 0f), pivot + Offset(18.dp.toPx(), 0f),
            4.dp.toPx(), StrokeCap.Round)
        drawCircle(surface, 8.dp.toPx(), pivot)
        drawCircle(Mint, 5.dp.toPx(), pivot)
        drawCircle(Gold.copy(alpha = .16f), 26.dp.toPx(), bob)
        drawCircle(Gold, 17.dp.toPx(), bob)
        drawCircle(Color.White.copy(alpha = .65f), 4.dp.toPx(), bob - Offset(5.dp.toPx(), 6.dp.toPx()))
    }
}

@Composable
fun Graph(
    points: List<Point>,
    selected: Int,
    horizontal: String = "Length (cm)",
    vertical: String = "Period² (s²)",
    width: Double = 70.0,
    height: Double = 3.0
) {
    val minX = minOf(0.0, points.minOf { it.x })
    val maxX = maxOf(width, points.maxOf { it.x })
    val minY = minOf(0.0, points.minOf { it.y })
    val maxY = maxOf(height, points.maxOf { it.y })
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Body("$vertical   ·   ${minY.fmt()} to ${maxY.fmt()}")
        Canvas(Modifier.fillMaxWidth().height(150.dp).padding(12.dp)) {
            fun x(value: Double) = size.width * ((value - minX) / (maxX - minX)).toFloat()
            fun y(value: Double) = size.height * ((maxY - value) / (maxY - minY)).toFloat()
            grid()
            drawLine(Lilac, Offset(x(0.0), 0f), Offset(x(0.0), size.height), 2.dp.toPx())
            drawLine(Lilac, Offset(0f, y(0.0)), Offset(size.width, y(0.0)), 2.dp.toPx())
            points.forEachIndexed { i, point ->
                val p = Offset(x(point.x), y(point.y))
                if (i == selected) drawCircle(Gold, 11.dp.toPx(), p, style = Stroke(2.dp.toPx()))
                drawCircle(if (i == selected) Gold else Mint, 6.dp.toPx(), p)
            }
        }
        Text("$horizontal   ·   ${minX.fmt()} to ${maxX.fmt()}", Modifier.align(Alignment.End))
    }
}
