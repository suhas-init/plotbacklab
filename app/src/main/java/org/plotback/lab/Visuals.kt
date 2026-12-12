package org.plotback.lab

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

enum class Appearance(val label: String) { SYSTEM("System"), PAPER("Paper"), NIGHT("Night") }

fun palette(contrast: Boolean, night: Boolean): ColorScheme {
    val ink = when {
        contrast -> if (night) Color.White else Color.Black
        night -> Color(0xFFF5F7F4)
        else -> Color(0xFF182A2D)
    }
    val paper = when {
        contrast -> if (night) Color.Black else Color.White
        night -> Color(0xFF101A1E)
        else -> Color(0xFFFBFAF6)
    }
    val surface = if (contrast) paper else if (night) Color(0xFF1B292E) else Color.White
    val trace = if (contrast) ink else if (night) Color(0xFF82E6C5) else Color(0xFF006954)
    val selected = if (night) Color(0xFFFFCA82) else Color(0xFF914100)
    val axis = if (contrast) ink else if (night) Color(0xFF839E9D) else Color(0xFF617979)
    val muted = if (contrast) ink else if (night) Color(0xFFBACCCB) else Color(0xFF465E60)
    val quiet = if (contrast) paper else if (night) Color(0xFF263C40) else Color(0xFFE6F1EB)
    return (if (night) darkColorScheme() else lightColorScheme()).copy(
        background = paper, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = quiet, onSurfaceVariant = muted, surfaceContainerHigh = surface,
        surfaceContainer = surface, surfaceTint = Color.Transparent, primary = trace,
        onPrimary = if (night) Color.Black else Color.White, secondary = trace,
        tertiary = selected, outline = axis, outlineVariant = axis,
        error = if (night) Color(0xFFFFA99C) else Color(0xFFB53225)
    )
}

internal val LocalReturnFocus = staticCompositionLocalOf { FocusTarget() }
internal class FocusTarget {
    var name by mutableStateOf<String?>(null)
}

@Composable
internal fun Modifier.anchor(name: String): Modifier {
    val target = LocalReturnFocus.current
    val request = remember(name) { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    if (target.name == name) {
        LaunchedEffect(name) {
            withFrameNanos { }
            if (target.name == name) {
                request.requestFocus()
                target.name = null
            }
        }
    }
    val ring = if (focused) Modifier.border(3.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(12.dp))
        else Modifier
    return this.focusRequester(request).onFocusChanged { focused = it.isFocused }.then(ring)
}

@Composable
fun Display(text: String) {
    Text(text, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-.6).sp, modifier = Modifier.semantics { heading() })
}

@Composable
fun Body(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, color = color, fontSize = 17.sp, lineHeight = 24.sp)
}

@Composable
fun Label(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(text, color = color, fontSize = 21.sp, lineHeight = 27.sp,
        fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
}

@Composable
fun ReadingValue(text: String) {
    Text(text, fontSize = 42.sp, lineHeight = 49.sp, fontWeight = FontWeight.Bold,
        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
}

@Composable
fun Notice(text: String, warning: Boolean = false) {
    if (text.isEmpty()) return
    val ink = if (warning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (warning) Text("!", Modifier.clearAndSetSemantics {}, color = ink, fontWeight = FontWeight.Bold)
        Body(text, ink)
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(scheme.surface, RoundedCornerShape(16.dp))
        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun Action(text: String, primary: Boolean = true, enabled: Boolean = true,
           focusKey: String = text, onClick: () -> Unit) {
    LabButton(text, Modifier, primary, enabled, focusKey, onClick)
}

@Composable
private fun LabButton(text: String, modifier: Modifier, primary: Boolean, enabled: Boolean,
                      focusKey: String, onClick: () -> Unit) {
    val base = modifier.fillMaxWidth().heightIn(min = 56.dp).anchor(focusKey)
    val shape = RoundedCornerShape(12.dp)
    val c = MaterialTheme.colorScheme
    val label = @Composable {
        Text(text, fontSize = 17.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center)
    }
    val padding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    if (primary) {
        Button(onClick, base, enabled, shape, contentPadding = padding,
            colors = ButtonDefaults.buttonColors(disabledContainerColor = c.surfaceVariant,
                disabledContentColor = c.onSurfaceVariant)) { label() }
    } else {
        OutlinedButton(onClick, base, enabled, shape, contentPadding = padding,
            border = BorderStroke(1.dp, c.outline),
            colors = ButtonDefaults.outlinedButtonColors(disabledContainerColor = c.surfaceVariant,
                disabledContentColor = c.onSurfaceVariant)) { label() }
    }
}

@Composable
fun LinkAction(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    TextButton(onClick, Modifier.heightIn(min = 48.dp).anchor(text), enabled,
        colors = ButtonDefaults.textButtonColors(disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
        Text(text, fontSize = 17.sp, lineHeight = 23.sp)
    }
}

@Composable
fun Option(text: String, chosen: Boolean, spoken: String? = null, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).anchor(text)
        .selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
        .padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadioButton(chosen, null, colors = RadioButtonDefaults.colors(
            selectedColor = c.tertiary, unselectedColor = c.outline))
        val label = if (spoken == null) Modifier else Modifier.clearAndSetSemantics { contentDescription = spoken }
        Text(text, Modifier.weight(1f).then(label), fontSize = 18.sp, lineHeight = 24.sp,
            fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
internal fun PairActions(first: String, second: String, firstClick: () -> Unit,
                         secondClick: () -> Unit, firstEnabled: Boolean = true, secondEnabled: Boolean = true) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth.value < 310 * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Action(first, false, firstEnabled, onClick = firstClick)
                Action(second, false, secondEnabled, onClick = secondClick)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabButton(first, Modifier.weight(1f), false, firstEnabled, first, firstClick)
                LabButton(second, Modifier.weight(1f), false, secondEnabled, second, secondClick)
            }
        }
    }
}

@Composable
fun Pendulum(position: () -> Float) {
    val c = MaterialTheme.colorScheme
    Canvas(Modifier.fillMaxWidth().height(148.dp).background(c.surface, RoundedCornerShape(16.dp))) {
        val pivot = Offset(center.x, 20.dp.toPx())
        val length = min(size.height * .70f, size.width * .53f)
        fun at(value: Float): Offset {
            val angle = value * .84f
            return pivot + Offset(length * sin(angle), length * cos(angle))
        }
        val arc = Path().apply {
            for (i in -50..50) {
                val p = at(i / 50f)
                if (i == -50) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
        }
        drawPath(arc, c.outline, style = Stroke(2.dp.toPx()))
        for (x in listOf(-1f, 0f, 1f)) drawCircle(c.primary, 5.dp.toPx(), at(x))
        val bob = at(position())
        drawLine(c.primary, pivot, bob, 3.dp.toPx())
        drawLine(c.primary, pivot - Offset(16.dp.toPx(), 0f), pivot + Offset(16.dp.toPx(), 0f),
            4.dp.toPx(), StrokeCap.Round)
        drawCircle(c.primary, 5.dp.toPx(), pivot)
        drawCircle(c.tertiary, 13.dp.toPx(), bob)
    }
}
