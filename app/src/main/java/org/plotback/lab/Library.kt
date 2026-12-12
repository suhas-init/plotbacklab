package org.plotback.lab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

enum class LabPage(val title: String, val source: String, val description: String, val accent: Color) {
    HOME("Explore", "OFFLINE", "Choose an activity. Each has spoken instructions and accessible controls.", Mint),
    READER("Print reader", "CAMERA", "Read a worksheet aloud, one line at a time.", Lilac),
    LIGHT("Light lab", "LIVE SENSOR", "Compare light and shade with your phone.", Gold),
    TILT("Angle lab", "LIVE SENSOR", "Feel the incline and measure it in degrees.", Mint),
    SOUND("Pitch lab", "AUDIO", "Play tones and train your ear to compare pitch.", Color(0xFFFFAB9C)),
    SIM("Pendulum lab", "SIMULATION", "Plot three lengths and take the time challenge.", Color(0xFF96CEFF)),
    CAMERA("Motion tracker", "LIVE CAMERA", "Practise timing a real pendulum against a plain background.", Mint)
}

@Composable
fun Library(model: LabModel, open: (LabPage) -> Unit) {
    Display("Explore")
    Body("Choose a tool or try a science experiment.")
    LabPage.entries.filter { it != LabPage.HOME }.forEach { page ->
        val resume = page == LabPage.SIM && model.lesson.stage != org.plotback.lab.domain.Stage.INTRO
        Surface(
            onClick = { open(page) },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, page.accent.copy(alpha = if (model.highContrast) 1f else .3f)),
            modifier = Modifier.fillMaxWidth().semantics { role = Role.Button }
        ) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LabIcon(page)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(page.source, color = page.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(page.title, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
                    Text(if (resume) "Continue your session" else page.description, fontSize = 16.sp,
                        lineHeight = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun LabIcon(page: LabPage) {
    Canvas(Modifier.size(58.dp)) {
        val c = page.accent
        val u = size.width / 58
        fun p(x: Int, y: Int) = Offset(x * u, y * u)
        fun line(a: Offset, b: Offset) = drawLine(c, a, b, 3 * u, StrokeCap.Round)
        drawCircle(c.copy(alpha = .12f))
        when (page) {
            LabPage.READER -> {
                drawRect(c, p(17, 13), Size(24*u, 32*u), style = Stroke(2*u))
                for (y in listOf(22, 29, 36)) line(p(23, y), p(if (y == 36) 30 else 35, y))
            }
            LabPage.LIGHT -> {
                drawCircle(c, 9*u)
                repeat(8) {
                    val offset = Offset(cos(it * PI / 4).toFloat(), sin(it * PI / 4).toFloat())
                    line(center + offset * (14*u), center + offset * (19*u))
                }
            }
            LabPage.TILT -> {
                line(p(12, 39), p(45, 39))
                line(p(12, 39), p(44, 16))
                drawArc(c, -36f, 36f, false, p(-7,20), Size(38*u,38*u), style = Stroke(2*u))
            }
            LabPage.SOUND -> listOf(5, 12, 18, 8, 13, 5).forEachIndexed { i, h ->
                line(p(14 + 6*i, 29-h), p(14 + 6*i, 29+h))
            }
            LabPage.SIM -> {
                line(p(22,14),p(35,14))
                line(p(29,14),p(40,38))
                drawCircle(Gold, 6*u, p(40,38))
                drawArc(c, 62f, 62f, false, p(2,-13), Size(54*u,54*u), style = Stroke(2*u))
            }
            LabPage.CAMERA -> {
                drawCircle(c, 16*u, style = Stroke(2*u))
                drawCircle(c, 7*u)
                line(p(29,10), p(29,17))
                line(p(29,41), p(29,48))
            }
            LabPage.HOME -> Unit
        }
    }
}
