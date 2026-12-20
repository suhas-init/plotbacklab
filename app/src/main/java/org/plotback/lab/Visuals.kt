package org.plotback.lab

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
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
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

enum class Appearance(val label: String) { SYSTEM("System"), PAPER("Paper"), NIGHT("Night") }

fun palette(contrast: Boolean, night: Boolean): ColorScheme {
    fun tone(light: Long, dark: Long) = Color(if (night) dark else light)
    // Dark: instrument-panel navy with a teal primary and a periwinkle secondary. Light: paper with deep teal and blue.
    val ink = if (contrast) tone(0xFF000000, 0xFFFFFFFF) else tone(0xFF101D2C, 0xFFF5F8FC)
    val paper = if (contrast) tone(0xFFFFFFFF, 0xFF000000) else tone(0xFFF5F8FC, 0xFF080F18)
    val surface = if (contrast) paper else tone(0xFFFFFFFF, 0xFF111D2B)
    val teal = if (contrast) tone(0xFF004F48, 0xFF95F8E4) else tone(0xFF006B60, 0xFF59E1CE)
    val blue = if (contrast) tone(0xFF103BAF, 0xFFBBD5FF) else tone(0xFF244F9D, 0xFF9DBBFF)
    val violet = if (contrast) tone(0xFF481A98, 0xFFE0CEFF) else tone(0xFF6536B9, 0xFFCCB2FF)
    val quiet = tone(0xFFEAF2FF, 0xFF19293A)
    val muted = if (contrast) ink else tone(0xFF394C60, 0xFFC2CEDC)
    val axis = if (contrast) ink else tone(0xFF6B7C90, 0xFF8EA3BD)
    val edge = if (contrast) tone(0xFF364764, 0xFFD8E6FF) else tone(0xFFDBE5F2, 0xFF2B4058)
    val inverse = if (night) Color.Black else Color.White
    return (if (night) darkColorScheme() else lightColorScheme()).copy(
        background = paper, onBackground = ink, surface = surface, onSurface = ink,
        surfaceVariant = quiet, onSurfaceVariant = muted, surfaceContainerHigh = surface,
        surfaceContainer = surface, surfaceContainerHighest = quiet, surfaceTint = Color.Transparent,
        primary = teal, onPrimary = inverse, primaryContainer = tone(0xFFDDF4EF, 0xFF0F3A3A), onPrimaryContainer = ink,
        secondary = blue, onSecondary = inverse, secondaryContainer = tone(0xFFE3EBFB, 0xFF1B3157),
        onSecondaryContainer = ink,
        tertiary = violet, onTertiary = inverse, tertiaryContainer = tone(0xFFF1EBFF, 0xFF30264E),
        outline = axis, outlineVariant = edge,
        error = if (contrast) tone(0xFF8C1722, 0xFFFFC5BC) else tone(0xFFA72130, 0xFFFF9B9B),
        errorContainer = tone(0xFFFFEDEE, 0xFF3A1C26)
    )
}

internal val cardShape = RoundedCornerShape(20.dp)
internal val controlShape = RoundedCornerShape(14.dp)

@Composable
internal fun Modifier.labCard(featured: Boolean = false): Modifier {
    val c = MaterialTheme.colorScheme
    return background(if (featured) c.primaryContainer else c.surface, cardShape)
        .border(1.dp, if (featured) c.primary.copy(alpha = .55f) else c.outlineVariant, cardShape)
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
    val ring = if (focused) Modifier.border(3.dp, MaterialTheme.colorScheme.tertiary, controlShape)
        .border(5.dp, MaterialTheme.colorScheme.surface, controlShape) else Modifier
    return this.focusRequester(request).onFocusChanged { focused = it.isFocused }.then(ring)
}

@Composable
fun Display(text: String) {
    Text(text, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-.8).sp, color = MaterialTheme.colorScheme.onSurface,
        style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading), modifier = Modifier.semantics { heading() })
}

internal data class ReadingStyle(val bold: Boolean = false, val spaced: Boolean = false)
internal val LocalReadingStyle = staticCompositionLocalOf { ReadingStyle() }

@Composable
fun Body(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    val reading = LocalReadingStyle.current
    Text(text, color = color, fontSize = 17.sp, lineHeight = if (reading.spaced) 32.sp else 25.sp,
        fontWeight = if (reading.bold) FontWeight.Bold else FontWeight.Normal, letterSpacing = 0.sp)
}

@Composable
fun Label(text: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(text, color = color, fontSize = 21.sp, lineHeight = 27.sp,
        fontWeight = FontWeight.Bold, letterSpacing = (-.3).sp,
        style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading), modifier = Modifier.semantics { heading() })
}

@Composable
fun ReadingValue(text: String, color: Color = MaterialTheme.colorScheme.primary) {
    Text(text, color = color, letterSpacing = (-.8).sp, fontSize = 42.sp, lineHeight = 49.sp, fontWeight = FontWeight.Bold,
        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"))
}

@Composable
internal fun SourceLabel(text: String) {
    val c = MaterialTheme.colorScheme
    Text(text, Modifier.background(c.secondaryContainer, controlShape)
        .padding(horizontal = 12.dp, vertical = 6.dp), color = c.secondary,
        fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Notice(text: String, warning: Boolean = false) {
    if (text.isEmpty()) return
    val c = MaterialTheme.colorScheme
    val ink = if (warning) c.error else c.secondary
    Row(Modifier.fillMaxWidth()
        .background(if (warning) c.errorContainer else c.secondaryContainer, controlShape)
        .padding(12.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.padding(top = 3.dp).size(18.dp)) {
            drawCircle(ink, center.x - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            val direction = if (warning) -1f else 1f
            drawCircle(ink, 1.2.dp.toPx(), center - Offset(0f, direction * 4.dp.toPx()))
            drawLine(ink, center - Offset(0f, direction * 1.dp.toPx()),
                center + Offset(0f, direction * 4.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
        }
        Body(text, ink)
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().labCard()
        .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun Action(text: String, primary: Boolean = true, enabled: Boolean = true,
           focusKey: String = text, icon: Glyph? = null, onClick: () -> Unit) {
    LabButton(text, Modifier, primary, enabled, focusKey, onClick, icon)
}

@Composable
private fun LabButton(text: String, modifier: Modifier, primary: Boolean, enabled: Boolean,
                      focusKey: String, onClick: () -> Unit, icon: Glyph? = null) {
    if (enabled) RegisterVoice(text, focusKey, run = onClick)
    val base = modifier.fillMaxWidth().heightIn(min = 56.dp).anchor(focusKey)
    val shape = controlShape
    val c = MaterialTheme.colorScheme
    val disabled = lerp(c.surface, c.onSurface, .12f)
    val label = @Composable {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) LabGlyph(icon, LocalContentColor.current)
            Text(text, fontSize = 17.sp, lineHeight = 23.sp,
                fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = TextAlign.Center)
        }
    }
    val padding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
    if (primary) {
        Button(onClick, base, enabled, shape, contentPadding = padding,
            colors = ButtonDefaults.buttonColors(disabledContainerColor = disabled,
                disabledContentColor = c.onSurfaceVariant)) { label() }
    } else {
        OutlinedButton(onClick, base, enabled, shape, contentPadding = padding,
            border = BorderStroke(1.dp, if (enabled) c.secondary else c.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = c.secondaryContainer, contentColor = c.secondary, disabledContainerColor = disabled,
                disabledContentColor = c.onSurfaceVariant)) { label() }
    }
}

@Composable
fun LinkAction(text: String, enabled: Boolean = true, card: LabPage? = null,
               icon: Glyph? = null, onClick: () -> Unit) {
    if (enabled) RegisterVoice(text, run = onClick)
    val base = if (card == null) Modifier else Modifier.fillMaxWidth().labCard()
    TextButton(onClick, base.sizeIn(minWidth = 48.dp, minHeight = 48.dp).anchor(text), enabled, shape = controlShape,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        colors = ButtonDefaults.textButtonColors(
            containerColor = if (card == null) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant)) {
        if (card != null) {
            LabIcon(card)
            Spacer(Modifier.width(12.dp))
        }
        if (icon != null) {
            LabGlyph(icon, LocalContentColor.current)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, if (card == null) Modifier else Modifier.weight(1f),
            fontSize = 17.sp, lineHeight = 23.sp, fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal)
        if (card != null) LabGlyph(Glyph.Next, LocalContentColor.current)
    }
}

@Composable
fun Option(text: String, chosen: Boolean, spoken: String? = null, onClick: () -> Unit) {
    RegisterVoice(text, choice = true, run = onClick)
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).anchor(text)
        .background(if (chosen) c.primaryContainer else c.surface, controlShape)
        .border(if (chosen) 2.dp else 1.dp, if (chosen) c.primary else c.outline, controlShape)
        .selectable(selected = chosen, role = Role.RadioButton, onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RadioButton(chosen, null, colors = RadioButtonDefaults.colors(
            selectedColor = c.primary, unselectedColor = c.outline))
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
    Canvas(Modifier.fillMaxWidth().height(148.dp).labCard(featured = true)) {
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
        drawLine(c.outline, pivot, at(0f), 1.dp.toPx(), pathEffect = dashedGuide())
        drawPath(arc, c.primary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = dashedGuide()))
        for (x in listOf(-1f, 0f, 1f)) {
            drawCircle(c.primary, 5.dp.toPx(), at(x))
            drawCircle(c.primaryContainer, 2.5.dp.toPx(), at(x))
        }
        val bob = at(position())
        suspension(pivot, bob, c, 13.dp.toPx())
    }
}

/** One choice in [ChoiceChips]. */
internal class Chip(val text: String, val chosen: Boolean, val onClick: () -> Unit)

/**
 * A wrapping row of single-choice chips for short lists such as subject or level. Each chip is at least 48dp tall, announces as a
 * radio button with its selected state, and the chosen one is marked by colour, a heavier border and bold text (never colour alone).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChoiceChips(chips: List<Chip>) {
    val c = MaterialTheme.colorScheme
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.forEach { chip ->
            RegisterVoice(chip.text, choice = true, run = chip.onClick)
            Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).anchor(chip.text)
                .background(if (chip.chosen) c.primaryContainer else c.surface, controlShape)
                .border(if (chip.chosen) 2.dp else 1.dp, if (chip.chosen) c.primary else c.outline, controlShape)
                .selectable(selected = chip.chosen, role = Role.RadioButton, onClick = chip.onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(chip.text, fontSize = 17.sp, lineHeight = 23.sp,
                    fontWeight = if (chip.chosen) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}
