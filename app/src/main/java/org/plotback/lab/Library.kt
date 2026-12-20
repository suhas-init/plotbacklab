package org.plotback.lab

import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

enum class LabPage(val title: String, val description: String) {
    HOME("PlotBack Lab", "Measure with your phone, explore a data table or read a lab sheet."),
    EXPERIMENTS("All experiments", "Find every tool, including pendulum practice."),
    EVIDENCE("Evidence Challenge", "Check a light reading and defend your decision."),
    DATA("Explore a data table", "Plot rainfall and check your entries by ear."),
    READER("Read a lab sheet", "Listen to printed English, line by line."),
    LIGHT("Measure light", "Room light versus shade · compare lux."),
    TILT("Measure an angle", "Ramp angle · compare flat and raised."),
    SOUND("Pitch lab", "Compare two tones at your own pace."),
    SIM("Pendulum lab", "Simulate a swing and test a prediction."),
    STUDY("Pendulum study", "Time real swings at several lengths. Plot T squared against length."),
    DISSOLVE("Dissolving study", "Compare dissolving times with and without stirring."),
    CAMERA("Motion tracker", "Practise counting or time a real pendulum. Experimental."),
    DUO("Two-phone pendulum", "One phone watches the pendulum, the other starts the run and hears the timing."),
    FAULTY("Find the faulty trial", "Time a pendulum, spot a recording error, decide whether to repeat and explain why."),
    EXAM("Practise an exam", "Answer practice questions at your own pace. Untimed or timed, by touch, keyboard or voice."),
    ACTIVITIES("Activity sheets", "Safe hands-on activities with setup, prediction, evidence and reflection."),
    SHEET("Lab sheet checklist", "Turn a printed lab sheet into a checklist you can hear, tick and save.")
}

val experiments = listOf(LabPage.FAULTY, LabPage.DUO, LabPage.EXAM, LabPage.ACTIVITIES, LabPage.SHEET, LabPage.EVIDENCE, LabPage.LIGHT, LabPage.TILT, LabPage.SIM, LabPage.STUDY,
    LabPage.DISSOLVE, LabPage.SOUND, LabPage.READER, LabPage.CAMERA)

@Composable
fun StartScreen(model: LabModel, audio: LabAudio, studio: () -> Unit, open: (LabPage) -> Unit) {
    val sensors = LocalContext.current.getSystemService(SensorManager::class.java)
    val measure = if (sensors?.getDefaultSensor(Sensor.TYPE_LIGHT) != null) LabPage.LIGHT else LabPage.TILT
    val resume = resumeText(model)
    if (resume != null) {
        HomeSection(stringResource(R.string.home_continue))
        Action(resume, focusKey = "resume", icon = Glyph.Next) { model.navigate(requireNotNull(model.lastTask), resume = true) }
    }
    val activity = androidx.activity.compose.LocalActivity.current
    val other = if (model.language == AppLanguage.ENGLISH) AppLanguage.HINDI else AppLanguage.ENGLISH
    LinkAction(stringResource(R.string.set_language_link, other.nativeName)) { (activity as? MainActivity)?.switchLanguage(other) }
    HomeBanner()
    // Grouped by what the student is trying to do, so a screen reader hears a short list under each heading.
    HomeSection(tr("Investigate and build", "जाँचें और बनाएँ"))
    org.plotback.lab.science.ScienceEntry(model, audio, featured = true)
    StudioButton(stringResource(R.string.vstem_virtual_stem), science = false, onClick = studio)
    HomeSection(stringResource(R.string.home_start))
    for (item in listOf(LabPage.FAULTY, LabPage.STUDY, measure, LabPage.DUO)) {
        TaskRow(item, open, featured = item == LabPage.FAULTY)
    }
    if (measure == LabPage.TILT) Body(tr("No light sensor detected. Try tilt or pendulum practice.", "प्रकाश सेंसर नहीं मिला। झुकाव या लोलक का अभ्यास करें।"))
    HomeSection(stringResource(R.string.home_practise))
    for (item in listOf(LabPage.EXAM, LabPage.ACTIVITIES, LabPage.SHEET, LabPage.EVIDENCE)) TaskRow(item, open)
    HomeSection(stringResource(R.string.home_data))
    TaskRow(LabPage.DATA, open)
    LinkAction(pageTitle(LabPage.READER), card = LabPage.READER) { open(LabPage.READER) }
    TaskRow(LabPage.EXPERIMENTS, open)
    SavedInvestigations(model)
}

@Composable
private fun SavedInvestigations(model: LabModel) {
    if (model.saved.isEmpty() && model.storeNotice.isEmpty()) return
    HomeSection(stringResource(R.string.home_saved))
    Body(tr("These stay on this phone when you clear session data. They are excluded from backups.",
        "सत्र मिटाने पर भी ये इस फ़ोन में रहेंगे। बैकअप में शामिल नहीं होंगे।"))
    Notice(model.storeNotice, model.storeNotice.contains("Could not") ||
        model.storeNotice.contains("damaged"))
    model.saved.forEach { item ->
        Panel {
            Body(item.title + " · " + item.readings + (if (item.readings == 1) " record" else " records"),
                MaterialTheme.colorScheme.onSurface)
            Body(item.experiment, MaterialTheme.colorScheme.onSurfaceVariant)
            Action(tr("Open ", "खोलें ") + item.title.take(40), false, focusKey = "saved") { model.openSaved(item.id) }
            PairActions(tr("Rename", "नाम बदलें"), tr("Delete", "हटाएँ"),
                { model.renamePrompt = item.id }, { model.deletePrompt = item.id })
        }
    }
    model.renamePrompt?.let { id ->
        val current = model.saved.firstOrNull { it.id == id } ?: return
        var draft by androidx.compose.runtime.saveable.rememberSaveable(id) {
            mutableStateOf(current.title)
        }
        AlertDialog(onDismissRequest = { model.renamePrompt = null }, shape = cardShape,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Rename investigation", fontWeight = FontWeight.Bold) },
            text = { OutlinedTextField(draft, { draft = it.take(80) }, label = { Text("New name") }) },
            confirmButton = {
                TextButton({
                    model.renameSaved(id, draft)
                    model.renamePrompt = null
                }, Modifier.heightIn(min = 48.dp)) { Text("Save name") }
            },
            dismissButton = { TextButton({ model.renamePrompt = null }, Modifier.heightIn(min = 48.dp)) { Text("Cancel") } })
    }
    model.deletePrompt?.let { id ->
        val current = model.saved.firstOrNull { it.id == id } ?: return
        ConfirmDialog("Delete '${current.title.take(50)}'? This cannot be undone.",
            "Delete", { model.deletePrompt = null }) {
            model.deleteSaved(id)
            model.deletePrompt = null
        }
    }
}

@Composable
fun Library(open: (LabPage) -> Unit) {
    Display("All experiments")
    for ((title, pages) in listOf(
        "Measure" to listOf(LabPage.LIGHT, LabPage.TILT),
        "Investigate" to listOf(LabPage.FAULTY, LabPage.STUDY, LabPage.DISSOLVE),
        "Practise" to listOf(LabPage.EXAM, LabPage.ACTIVITIES, LabPage.EVIDENCE, LabPage.SIM, LabPage.SOUND),
        "Use the camera" to listOf(LabPage.READER, LabPage.SHEET, LabPage.CAMERA, LabPage.DUO)
    )) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Label(when (title) {
                "Measure" -> tr(title, "मापें")
                "Investigate" -> tr(title, "जाँचें")
                "Practise" -> tr(title, "अभ्यास")
                else -> tr(title, "कैमरा इस्तेमाल करें")
            }, MaterialTheme.colorScheme.primary)
            HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        }
        pages.forEach { TaskRow(it, open) }
    }
    TaskRow(LabPage.DATA, open)
}

@Composable
private fun TaskRow(page: LabPage, open: (LabPage) -> Unit, featured: Boolean = false) {
    RegisterVoice(pageTitle(page), page.title) { open(page) }
    val c = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = 76.dp).anchor(page.name)
        .clip(cardShape).labCard(featured).clickable(role = Role.Button) { open(page) }
        .padding(if (featured) 16.dp else 12.dp)) {
        val stacked = maxWidth < (if (featured) 276.dp else 184.dp) * LocalDensity.current.fontScale
        val copy = @Composable {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(pageTitle(page), fontSize = if (featured) 24.sp else 20.sp,
                    lineHeight = if (featured) 30.sp else 26.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = (-.3).sp)
                Text(pageDescription(page), fontSize = 16.sp, lineHeight = 22.sp,
                    color = c.onSurfaceVariant, letterSpacing = 0.sp)
            }
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    if (featured) PendulumArtwork() else LabIcon(page)
                    LabGlyph(Glyph.Next, c.primary)
                }
                copy()
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!featured) LabIcon(page)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    copy()
                    if (featured) Box(Modifier.background(c.primary, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)) { LabGlyph(Glyph.Next, c.onPrimary) }
                }
                if (featured) PendulumArtwork() else LabGlyph(Glyph.Next, c.primary)
            }
        }
    }
}

@Composable
internal fun LabIcon(page: LabPage) {
    val scheme = MaterialTheme.colorScheme
    val (c, tint) = when (page) {
        LabPage.TILT, LabPage.LIGHT, LabPage.CAMERA, LabPage.DUO, LabPage.DATA -> scheme.secondary to scheme.secondaryContainer
        LabPage.EXPERIMENTS, LabPage.SOUND, LabPage.EXAM, LabPage.SHEET -> scheme.tertiary to scheme.tertiaryContainer
        else -> scheme.primary to scheme.primaryContainer
    }
    val selected = scheme.secondary
    Canvas(Modifier.size(44.dp).background(tint, controlShape)) {
        val u = size.width / 58
        fun p(x: Int, y: Int) = Offset(x * u, y * u)
        fun line(a: Offset, b: Offset) = drawLine(c, a, b, 3 * u, StrokeCap.Round)
        when (page) {
            LabPage.READER -> {
                drawRect(c, p(16, 11), Size(26*u, 36*u), style = Stroke(3*u))
                for (y in listOf(22, 29, 36)) line(p(23, y), p(if (y == 36) 30 else 35, y))
            }
            LabPage.EVIDENCE -> {
                drawCircle(c, 14*u, p(25,25), style = Stroke(3*u))
                line(p(35,35),p(48,48))
                line(p(17,25),p(23,31))
                line(p(23,31),p(32,19))
            }
            LabPage.LIGHT -> {
                drawCircle(c, 9*u, style = Stroke(3*u))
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
                drawCircle(selected, 6*u, p(40,38))
                drawArc(c, 62f, 62f, false, p(2,-13), Size(54*u,54*u), style = Stroke(2*u))
            }
            LabPage.CAMERA -> {
                drawCircle(c, 15*u, style = Stroke(3*u))
                drawCircle(c, 7*u)
                line(p(10,29), p(17,29))
                line(p(41,29), p(48,29))
                line(p(29,10), p(29,17))
                line(p(29,41), p(29,48))
            }
            LabPage.DATA -> {
                listOf(30, 12, 21).forEachIndexed { i, top ->
                    line(p(13 + 16 * i, 46), p(13 + 16 * i, top))
                    if (i == 1) {
                        line(p(13,30),p(29,12))
                        line(p(29,12),p(45,21))
                    }
                    drawCircle(if (i == 1) selected else c, 4*u, p(13 + 16 * i, top))
                }
            }
            LabPage.EXPERIMENTS -> for (x in listOf(10, 33)) for (y in listOf(10, 33))
                drawRect(c, p(x, y), Size(15 * u, 15 * u), style = Stroke(3 * u))
            LabPage.STUDY -> {
                line(p(22, 12), p(38, 12))
                line(p(24, 12), p(24, 30))
                drawCircle(selected, 4 * u, p(24, 30))
                line(p(30, 12), p(30, 36))
                drawCircle(selected, 5 * u, p(30, 36))
                line(p(36, 12), p(36, 42))
                drawCircle(selected, 6 * u, p(36, 42))
            }
            LabPage.DISSOLVE -> {
                drawRect(c, p(20, 14), Size(18 * u, 28 * u), style = Stroke(3 * u))
                line(p(20, 26), p(38, 26))
                drawCircle(c, 2 * u, p(26, 36))
                drawCircle(c, 2 * u, p(32, 32))
                drawCircle(c, 1.5f * u, p(28, 40))
            }
            LabPage.FAULTY -> {
                line(p(14, 14), p(44, 14))
                line(p(29, 14), p(29, 36))
                drawCircle(selected, 6 * u, p(29, 40))
                line(p(36, 24), p(46, 34))
                line(p(46, 24), p(36, 34))
            }
            LabPage.EXAM -> {
                drawRect(c, p(14, 10), Size(30 * u, 38 * u), style = Stroke(3 * u))
                for (y in listOf(20, 29, 38)) { drawCircle(c, 2 * u, p(21, y)); line(p(27, y), p(38, y)) }
            }
            LabPage.ACTIVITIES -> {
                drawRect(c, p(15, 12), Size(28 * u, 34 * u), style = Stroke(3 * u))
                line(p(21, 22), p(24, 25)); line(p(24, 25), p(30, 18))
                line(p(21, 35), p(24, 38)); line(p(24, 38), p(30, 31))
            }
            LabPage.SHEET -> {
                drawRect(c, p(15, 10), Size(28 * u, 38 * u), style = Stroke(3 * u))
                for (y in listOf(20, 29, 38)) { drawRect(c, p(20, y - 3), Size(5 * u, 5 * u), style = Stroke(2 * u)); line(p(29, y), p(38, y)) }
            }
            LabPage.DUO -> {
                drawRect(c, p(8, 16), Size(18 * u, 26 * u), style = Stroke(3 * u))
                drawRect(c, p(32, 16), Size(18 * u, 26 * u), style = Stroke(3 * u))
                line(p(26, 29), p(32, 29))
            }
            LabPage.HOME -> Unit
        }
    }
}

@Composable
private fun HomeSection(title: String) {
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Spacer(Modifier.size(5.dp, 23.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp)))
        Label(title)
    }
}

@Composable
private fun HomeBanner() {
    val c = MaterialTheme.colorScheme
    val contrast = c.background == Color.Black || c.background == Color.White
    val ink = if (contrast) c.onPrimary else Color.White
    val tones = if (contrast) listOf(c.primary, c.primary)
        else listOf(Color(0xFF102442), Color(0xFF114F62))
    Row(Modifier.fillMaxWidth().background(Brush.linearGradient(tones), cardShape).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.home_what), Modifier.weight(1f).semantics { heading() },
            color = ink, fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
        if (LocalDensity.current.fontScale <= 1.25f) {
            Spacer(Modifier.width(10.dp))
            Canvas(Modifier.size(82.dp, 64.dp)) {
                val accent = if (contrast) ink else Color(0xFF6DF4D0)
                val points = listOf(.71f, .43f, .57f, .19f, .33f)
                var last: Offset? = null
                points.forEachIndexed { i, h ->
                    val p = Offset(size.width * (.06f + i * .22f), h * size.height)
                    drawLine(ink.copy(alpha = .24f), p, p.copy(y = size.height * .92f),
                        6.dp.toPx(), StrokeCap.Round)
                    last?.let { drawLine(accent, it, p, 2.5.dp.toPx()) }
                    drawCircle(ink, 4.dp.toPx(), p)
                    last = p
                }
            }
        }
    }
}

@Composable
internal fun StudioButton(title: String, science: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val key = if (science) "science.open" else title
    RegisterVoice(title, key, run = onClick)
    val fill = if (science) c.primary else c.tertiary
    val ink = if (science) c.onPrimary else c.onTertiary
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 68.dp).anchor(key),
        shape = cardShape, colors = ButtonDefaults.buttonColors(containerColor = fill, contentColor = ink),
        contentPadding = PaddingValues(14.dp)) {
        Canvas(Modifier.size(40.dp).background(ink.copy(alpha = .14f), controlShape)) {
            val u = size.width / 40
            fun p(x: Int, y: Int) = Offset(x*u, y*u)
            fun line(a: Offset, b: Offset) = drawLine(ink, a, b, 2*u, StrokeCap.Round)
            if (science) {
                line(p(15,9),p(25,9))
                line(p(13,24),p(27,24))
                for (d in listOf(-1,1)) {
                    line(p(20+d*3,9),p(20+d*3,17))
                    line(p(20+d*3,17),p(20+d*11,30))
                }
                line(p(9,30),p(31,30))
            } else {
                val nodes = listOf(p(11,11),p(29,11),p(29,29),p(11,29))
                nodes.zipWithNext().forEach { (a,b) -> line(a,b) }
                nodes.forEach { drawCircle(ink, 3.5f*u, it) }
            }
        }
        Text(title, Modifier.weight(1f).padding(horizontal = 12.dp), fontWeight = FontWeight.Bold,
            fontSize = 19.sp, lineHeight = 25.sp)
        LabGlyph(Glyph.Next, ink)
    }
}
