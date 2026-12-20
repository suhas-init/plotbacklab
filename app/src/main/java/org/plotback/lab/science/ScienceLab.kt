package org.plotback.lab.science

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.plotback.lab.*
import org.plotback.lab.domain.Decision
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Host installs a lifecycle-bound registrar for hands-free commands. No automatic export. */
internal fun interface ScienceCommands {
    fun register(id: String, action: () -> Unit): () -> Unit
}

internal val LocalScienceCommands = staticCompositionLocalOf<ScienceCommands?> { null }

@Composable
private fun Command(id: String, enabled: Boolean = true, action: () -> Unit) {
    val registrar = LocalScienceCommands.current ?: return
    val latest by rememberUpdatedState(action)
    DisposableEffect(registrar, id, enabled) {
        val unregister = if (enabled) registrar.register(id) { latest() } else null
        onDispose { unregister?.invoke() }
    }
}

private fun title() = bi("Science challenge", "विज्ञान चुनौती")

@Composable
internal fun ScienceEntry(model: LabModel, audio: LabAudio, featured: Boolean = false) {
    var open by rememberSaveable { mutableStateOf(false) }
    val host = LocalActions.current
    fun launch() {
        host?.cancelTurn?.invoke()
        audio.stop()
        open = true
    }
    Command("science.open", !open, ::launch)
    val context = LocalContext.current
    val directory = remember { File(context.filesDir, "science-v1") }
    val store = remember { FileDraftStore(directory) }
    var record by rememberSaveable { mutableStateOf<String?>(null) }
    var startNew by rememberSaveable { mutableStateOf(false) }
    if (featured) {
        ChallengeCard(audio,::launch) {
            startNew = true
            launch()
        }
        val latest = remember(open) { if (open) null else latestDraft(directory,store) }
        latest?.let { (draft, time) ->
            Panel {
                Label(bi("Continue your investigation","अपनी जाँच जारी रखें"))
                Body(draft.model.nameText + " · " + draft.sourceLabel)
                Progress(draft.stage)
                Body(draft.stage.heading() + " · " + bi("Saved ","सहेजा ") +
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(time)))
                Action(bi("Resume investigation","जाँच जारी रखें"),false,focusKey = "science.resume") {
                    record = draft.id
                    launch()
                }
            }
        }
    } else Action(title(), false, focusKey = "science.open", onClick = ::launch)
    if (!open) return
    val child = remember(host) { VoiceActions(host?.session ?: VoiceSession()).also { it.recognizer = host?.recognizer; it.science = true } }
    DisposableEffect(host, child) {
        host?.dialog = child
        onDispose {
            child.cancelTurn?.invoke()
            if (host?.dialog === child) host.dialog = null
        }
    }
    var current by remember(record) { mutableStateOf(record?.let { store.read(it)?.let(Journal::decode) }) }
    var failed by remember { mutableStateOf(false) }
    var abandon by remember { mutableStateOf(false) }
    if (abandon) ConfirmDialog(bi("Discard unsaved changes?", "बिना सहेजे बदलाव छोड़ें?"),
        bi("Discard","छोड़ें"), { abandon = false }) { audio.stop(); open = false }
    fun change(next: Journal) {
        current = next
        failed = !store.write(next.id, next.encode())
        if (!failed) record = next.id
    }
    LaunchedEffect(startNew) {
        if (startNew) {
            startNew = false
            change(Journal.example(2))
        }
    }
    fun back() {
        audio.stop()
        if (failed) current?.let { change(it) }
        else if (record != null) record = null else open = false
    }
    DisposableEffect(Unit) { onDispose { audio.stop() } }
    Dialog(onDismissRequest = ::back, properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        CompositionLocalProvider(LocalActions provides child) {
            Surface(Modifier.fillMaxSize()) {
                val j = current
                key(record, j?.stage) {
                    val scroll = rememberScrollState()
                    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(scroll)
                        .padding(20.dp).semantics { paneTitle = title() + " " + (j?.stage?.heading() ?: "") },
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        VoicePanel(model, audio, child, j?.orientation() ?: title(), ::back, {
                            audio.stop()
                            if (failed) back() else {
                                record = null
                                open = false
                                if (model.page != LabPage.HOME) model.navigate(LabPage.HOME)
                            }
                        }, null)
                        LinkAction(if (failed) bi("Retry saving", "फिर सहेजें") else if (j == null) bi("Close challenge","चुनौती बंद करें")
                            else bi("Back to investigations","जाँच सूची में लौटें")) { back() }
                        if (failed) LinkAction(bi("Leave without unsaved changes","बिना सहेजे बदलाव छोड़ें")) {
                            abandon = true
                        }
                        if (failed) Notice(bi("Storage unavailable. Changes are not saved.", "संग्रह उपलब्ध नहीं। बदलाव नहीं सहेजे गए।"), true)
                        when {
                            record != null && j == null -> Notice(bi("Cannot open this record.", "रिकॉर्ड नहीं खुला।"),true)
                            j == null -> Shelf(model, directory, store, ::change)
                            else -> {
                                Progress(j.stage)
                                SourceLabel(j.sourceLabel)
                                Display(j.stage.heading())
                                Body(j.instruction())
                                LinkAction(bi("Where am I?", "मैं कहाँ हूँ?")) { audio.read(j.orientation()) }
                                if (j.stage != Step.REVIEW) {
                                    Body(j.model.nameText)
                                    Workout(j, model, audio, ::change)
                                } else if (!failed) Replay(j, audio)
                                if (audio.playing) Action(bi("Stop playback", "ध्वनि रोकें"), false) { audio.stop() }
                                if (model.quiet) Notice(bi("Quiet mode is on. Change it in Settings for audio.", "शांत मोड चालू है। ध्वनि के लिए सेटिंग बदलें।"))
                                audio.error?.let { Notice(it, true) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Shelf(model: LabModel, directory: File, store: DraftStore, choose: (Journal) -> Unit) {
    Display(title())
    Command("science.practice") { choose(Journal.example(2)) }
    Body(bi("Predict, question a reading and defend your result. Progress saves privately on this device.",
        "अनुमान लगाएँ, माप जाँचें और निष्कर्ष समझाएँ। काम इसी उपकरण पर निजी रूप से सहेजते हैं।"))
    Action(bi("Practice · pendulum mystery", "अभ्यास · लोलक की पहेली"), focusKey = "science.practice") { choose(Journal.example(2)) }
    var menu by rememberSaveable { mutableStateOf("") }
    fun toggle(name: String) { menu = if (name == menu) "" else name }
    Action(bi("Use my measurements", "अपने माप लें"), false, focusKey = "science.measure") { toggle("manual") }
    if (menu == "manual") {
        Body(bi("Enter real trials here. For live capture, save a Light or Pendulum study in the lab first.",
            "असली माप यहाँ भरें। सेंसर के लिए पहले प्रयोगशाला में प्रकाश या लोलक की जाँच सहेजें।"))
        Model.entries.forEach { m -> Action(m.nameText, false) { choose(Journal(model = m)) } }
    }
    Action(bi("Import saved evidence", "सहेजे प्रमाण लें"), false) { toggle("saved") }
    if (menu == "saved") {
        val saved = remember { model.store?.list().orEmpty().filter { it.kind in setOf(InvestigationDoc.PENDULUM, InvestigationDoc.LIGHT) } }
        Body(bi("Choose one length and source, or one light reading. Other quantities cannot be paired here.",
            "एक लंबाई और स्रोत या एक प्रकाश माप चुनें। अन्य राशियाँ यहाँ नहीं मिलाई जा सकतीं।"))
        if (saved.isEmpty()) Notice(bi("No compatible notebooks.", "कोई संगत कॉपी नहीं।"))
        saved.forEach { doc ->
            Label(doc.title)
            val options = remember(doc.id) { model.store?.load(doc.id)?.let(::snapshots).orEmpty() }
            if (options.isEmpty()) Notice(bi("Check units or missing runs.", "इकाइयाँ या छूटे माप जाँचें।"))
            options.forEachIndexed { i, j ->
                Action("${i+1} · ${j.sourceLabel} · ${j["from"]} ${j.model.input} · ${j["a"]} ${j.model.unit}", false) { choose(j) }
            }
        }
    }
    Action(bi("More evidence puzzles", "और प्रमाण पहेलियाँ"), false) { toggle("cases") }
    if (menu == "cases") puzzles().forEachIndexed { index, puzzle ->
        Action(puzzle.claim, false) { choose(Journal.example(index)) }
    }
    Label(bi("My investigations and teacher replay", "मेरी जाँच और शिक्षक समीक्षा"))
    var refresh by remember { mutableIntStateOf(0) }
    val files = remember(refresh) { directory.listFiles().orEmpty().filter { it.extension == "json" }.sortedByDescending { it.lastModified() } }
    if (files.isEmpty()) Body(bi("Your saved steps will appear here.", "सहेजे चरण यहाँ मिलेंगे।"))
    files.forEach { file ->
        val item = remember(file) { store.read(file.nameWithoutExtension)?.let(Journal::decode) }
        if (item != null) {
            val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(file.lastModified()))
            Action("${item.stage.heading()} · ${item.model.nameText} · ${item.sourceLabel} · $date", false) { choose(item) }
            var deleting by remember { mutableStateOf(false) }
            var deleteFailed by remember(file) { mutableStateOf(false) }
            if (deleteFailed) Notice(bi("Could not delete","हटाया नहीं जा सका"),true)
            LinkAction(bi("Delete investigation $date","जाँच हटाएँ $date")) { deleting = true }
            if (deleting) ConfirmDialog(bi("Delete this record permanently?", "यह रिकॉर्ड हमेशा के लिए हटाएँ?"),
                bi("Delete","हटाएँ"), { deleting = false }) {
                store.delete(item.id)
                deleteFailed = file.exists()
                refresh++
                deleting = false
            }
        }
    }
}

private fun latestDraft(directory: File, store: DraftStore): Pair<Journal, Long>? =
    directory.listFiles().orEmpty().asSequence().filter { it.extension == "json" }
        .sortedByDescending { it.lastModified() }.mapNotNull { file ->
            store.read(file.nameWithoutExtension)?.let(Journal::decode)?.takeIf {
                it.id == file.nameWithoutExtension && it.stage != Step.REVIEW
            }?.let { it to file.lastModified() }
        }.firstOrNull()

@Composable
private fun Progress(stage: Step) {
    val phase = when (stage) {
        Step.ACCESS, Step.PLAN -> bi("Predict","अनुमान")
        Step.OBSERVE -> bi("Observe","अवलोकन")
        Step.FIRST, Step.REVEAL, Step.REPEAT, Step.COMPARE -> bi("Investigate","जाँच")
        Step.REFLECT, Step.TRANSFER -> bi("Explain","व्याख्या")
        Step.REVIEW -> bi("Review","समीक्षा")
    }
    val count = Step.entries.size
    val n = stage.ordinal + 1
    Text(phase + "  ·  " + bi("Step $n of $count","चरण $n / $count"), color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleMedium)
    LinearProgressIndicator(progress = { n.toFloat()/count }, modifier = Modifier.fillMaxWidth())
}

private fun Journal.instruction() = when (stage) {
    Step.ACCESS -> bi("Try any cue or continue. Your choices here are private.", "संकेत आज़माएँ या आगे बढ़ें। ये विकल्प निजी हैं।")
    Step.PLAN -> bi("Predict B before seeing the results. You can type your own answer.", "नतीजे से पहले बी का अनुमान दें। अपना जवाब भी लिख सकते हैं।")
    Step.OBSERVE -> bi("Listen for a reading worth checking. Unusual can still be valid.", "जाँचने योग्य माप सुनें। असामान्य माप भी सही हो सकता है।")
    Step.FIRST -> bi("Decide from the current evidence. The first decision will be kept.", "अभी के प्रमाण से चुनें। पहला निर्णय सुरक्षित रहेगा।")
    Step.REVEAL -> bi("Does this change your mind? Give your reason.", "क्या आपका विचार बदला? अपना कारण दें।")
    Step.REPEAT -> bi("Check what changed and what stayed fixed.", "जाँचें कि क्या बदला और क्या स्थिर रहा।")
    Step.COMPARE -> bi("Listen to each pair. A gap means no usable measurement.", "हर जोड़ी सुनें। खाली जगह पर उपयोगी माप नहीं है।")
    Step.REFLECT -> bi("Decide whether the readings support your prediction.", "तय करें कि माप आपके अनुमान का समर्थन करते हैं या नहीं।")
    Step.TRANSFER -> bi("Apply your reasoning to a new example.", "नए उदाहरण में अपना तर्क लगाएँ।")
    Step.REVIEW -> bi("Review the record. Only selected sections are shared.", "रिकॉर्ड जाँचें। केवल चुने हिस्से साझा होंगे।")
}

private fun Journal.orientation() = "${stage.heading()}. ${stage.ordinal+1} / ${Step.entries.size}. $sourceLabel. ${instruction()}"

private fun Step.heading() = when (this) {
    Step.ACCESS -> bi("Try the cues", "संकेत आज़माएँ")
    Step.PLAN -> bi("What if?", "क्या होगा?")
    Step.OBSERVE -> bi("Inspect trial A", "माप ए जाँचें")
    Step.FIRST -> bi("Evidence puzzle · practice", "प्रमाण पहेली · अभ्यास")
    Step.REVEAL -> bi("Check new evidence", "नया प्रमाण जाँचें")
    Step.REPEAT -> bi("Plan a fair repeat", "निष्पक्ष दोहराव")
    Step.COMPARE -> bi("Compare A and B", "ए और बी की तुलना")
    Step.REFLECT -> bi("Defend your result", "निष्कर्ष समझाएँ")
    Step.TRANSFER -> bi("Try a new case", "नया सवाल")
    Step.REVIEW -> bi("Teacher replay", "शिक्षक समीक्षा")
}

@Composable
private fun Workout(j: Journal, model: LabModel, audio: LabAudio, change: (Journal) -> Unit) {
    val m = j.model
    @Composable fun field(key: String, prompt: String) {
        OutlinedTextField(j[key], { if (it.length <= 500) change(j.edit(key, it).edit("picked$key","")) },
            Modifier.fillMaxWidth(), label = { Text(prompt) }, maxLines = 6)
    }
    @Composable fun advance(label: String, enabled: Boolean = true) {
        fun next() {
            audio.stop()
            val committed = if (j.stage == Step.FIRST || j.stage == Step.REVEAL) j.edit("shownRule","1") else j
            change(committed.copy(stage = Step.entries[j.stage.ordinal+1]))
        }
        Command("science.next",enabled,::next)
        val actionKey = when (j.stage) {
            Step.ACCESS, Step.COMPARE -> "science.next"
            Step.TRANSFER -> "science.save"
            else -> "science.commit"
        }
        Action(label,enabled = enabled,focusKey = actionKey,onClick = ::next)
    }
    // Quick answers are explicit learner choices. Never overwrite typed text.
    @Composable fun choices(key: String, options: List<String>) {
        if (j.practice && j["case"] == "2" && (j[key].isBlank() || j[key] in options)) {
            options.forEach { option ->
                Option(option, j[key] == option) {
                    change(j.edit(key,option).edit("picked$key",option))
                }
            }
        }
    }
    @Composable fun decide(key: String) {
        Decision.entries.forEach { d -> Option(d.word(), j.decision(key) == d) { change(j.edit(key,d.name)) } }
    }
    @Composable fun observations(key: String) {
        Body(bi("Separate up to 20 repeats with commas. Use ? for missing, ! before a flagged value and × for interrupted.",
            "अधिकतम 20 माप अल्पविराम से अलग करें। छूटे के लिए ?, संदिग्ध से पहले ! और अधूरे के लिए × लिखें।"))
        field(key, "${key.uppercase()} · ${m.unit}")
        field("unit$key", bi("Confirm unit · type ${m.symbol}", "इकाई की पुष्टि · ${m.symbol} लिखें"))
        if (j["unit$key"] != m.symbol || sample(j[key],m) == null)
            Notice(bi("Check values, quantity and units before comparing.", "तुलना से पहले मान, राशि और इकाई जाँचें।"))
    }
    when (j.stage) {
        Step.ACCESS -> {
            Rehearsal(model,audio)
            advance(bi("Continue to prediction","पूर्वानुमान पर जाएँ"))
        }
        Step.PLAN -> {
            if (!j.practice) field("objective",bi("My question", "मेरा प्रश्न"))
            if (j.source == Source.MANUAL || m == Model.LIGHT) field("from",bi("A · original","ए · मूल") + " (${m.input})")
            else Body("A · ${j["from"]} ${m.input}")
            if (j.practice) Body("B · ${j["to"]} ${m.input}")
            else field("to",bi("B · proposed","बी · प्रस्तावित") + " (${m.input})")
            if (m.fixed.isNotBlank()) field("k",m.fixed)
            if (m == Model.RAMP) Body(bi("Use 0 to 90 degrees.", "0 से 90 डिग्री लें।"))
            choices("prediction",listOf(bi("Longer period","अधिक समय"),bi("Shorter period","कम समय"),bi("Same period","समान समय")))
            field("prediction",bi("I predict for B", "बी का अनुमान") + " (${m.unit})")
            if (j["prediction"].isNotBlank() && !j.ready) Notice(bi("Check the conditions. Use positive numbers with a decimal point.", "परिस्थितियाँ जाँचें। दशमलव बिंदु और धनात्मक संख्याएँ लें।"))
            advance(bi("Record my prediction", "मेरा अनुमान दर्ज करें"),j.ready)
        }
        Step.OBSERVE -> {
            Body("A · ${j["from"]} ${m.input}")
            if (j.source == Source.MANUAL) observations("a")
            else Body("A · ${j["a"]} ${m.unit}")
            if (!j.practice) field("step", bi("Known instrument step (optional)", "ज्ञात उपकरण विभाजन (वैकल्पिक)") + " · ${m.unit}")
            if (j["copy"].isNotEmpty()) Body(bi("Notebook copy", "कॉपी में") + " · ${j["copy"]}")
            j.a?.let { a ->
                Listen(Comparison(a,emptyList()), m.unit, audio, model, true)
                choices("inspect", a.mapIndexed { index, entry -> "A${index+1} · ${entry.value?.show()} ${m.unit}" })
                field("inspect",bi("Which value would you check?", "कौन सा मान जाँचेंगे?"))
            }
            advance(bi("Commit observations","अवलोकन दर्ज करें"), j.ready && j.a != null &&
                (j.source != Source.MANUAL || j["unita"] == m.symbol) && j["inspect"].isNotBlank())
        }
        Step.FIRST -> {
            if (!j.practice) Body(Uncertainty.explain(Uncertainty.analyze(j.a.orEmpty(),j.step),m.unit))
            else Body("A · ${j["a"]} ${m.unit}")
            Label(bi("Judge the following entry", "इस प्रविष्टि पर निर्णय लें"))
            Body(j.puzzle.claim)
            Action(bi("Read evidence","प्रमाण सुनें"), false, focusKey = "science.evidence") { audio.read(j.puzzle.claim) }
            decide("initial")
            advance(bi("Commit and inspect source","निर्णय दें और स्रोत देखें"),j.decision("initial") != null)
        }
        Step.REVEAL -> {
            Body(j.puzzle.claim + " · " + j.decision("initial")?.word())
            Label(bi("Challenge the assistant","सहायक को चुनौती दें"))
            Body(bi("Rule-based suggestion","नियम आधारित सुझाव") + " · " + j.suggestion)
            Label(bi("Source check","स्रोत की जाँच"))
            Notice(j.puzzle.extra)
            Body(bi("Keep or revise your decision. Challenge the suggestion if needed.", "निर्णय रखें या बदलें। ज़रूरत हो तो सुझाव पर सवाल उठाएँ।"))
            Action(bi("Read evidence","प्रमाण सुनें"), false, focusKey = "science.evidence") { audio.read(j.puzzle.claim + " " + j.suggestion + " " + j.puzzle.extra) }
            decide("revised")
            choices("why",listOf(bi("The count is uncertain","गिनती अनिश्चित है"),bi("I trust the written count","मुझे लिखी गिनती पर भरोसा है"),
                bi("The graph should be smooth","ग्राफ़ समतल होना चाहिए")))
            field("why", bi("My reason", "मेरा कारण"))
            if (j.decision("revised") == Decision.CORRECT) field("revision",bi("Corrected copy", "सुधारी प्रति"))
            advance(bi("Commit reasoning", "तर्क दर्ज करें"),j.decision("revised") != null && j["why"].isNotBlank() &&
                (j.decision("revised") != Decision.CORRECT || j["revision"].isNotBlank()))
        }
        Step.REPEAT -> {
            Notice((if (j.supported) bi("Decisions fit the evidence. ", "निर्णय प्रमाण से मेल खाते हैं। ") else bi("Review the decisions. ", "निर्णय फिर जाँचें। ")) + j.puzzle.reason)
            Body(j.theoryText)
            if (j.lostCount) Body(bi("A3 stays on record as a gap in the graph. Its swing count is unknown.",
                "ए का तीसरा माप सुरक्षित है। गिनती अज्ञात है, इसलिए ग्राफ़ में स्थान खाली है।"))
            Body("A · ${j["from"]} → B · ${j["to"]} ${m.input}")
            if (j.practice) {
                Body(j["controls"])
                Body(bi("Check repeated timings at the new length. A changed release angle could bias the comparison.",
                    "नई लंबाई पर समय दोहराएँ। कोण बदलने से तुलना प्रभावित हो सकती है।"))
            }
            else {
                field("controls",bi("Apparatus and constants", "साधन और स्थिर कारक"))
                field("risk",bi("What could make this unfair?", "तुलना कब अनुचित होगी?"))
                field("required",bi("Evidence needed", "आवश्यक प्रमाण"))
            }
            if (j.source == Source.SIMULATION) Notice(bi("A is simulated. Use actual measurements for B.", "ए अनुकरण है। बी में असली माप दें।"))
            if (j.practice) Body(bi("Example repeats","उदाहरण माप") + " · ${j["b"]} ${m.unit}")
            else observations("b")
            Option(bi("Controls held","नियंत्रण समान"),j["fair"]=="yes") { change(j.edit("fair","yes")) }
            Option(bi("Changed or unknown controls","नियंत्रण बदले या अज्ञात"),j["fair"]=="no") { change(j.edit("fair","no")) }
            if (!j.fair) Notice(bi("Check the controls before interpreting differences.", "अंतर समझने से पहले नियंत्रण जाँचें।"))
            advance(bi("Compare trials","मापों की तुलना करें"),j.b != null && j["fair"].isNotBlank() && (j.practice || j["unitb"] == m.symbol))
        }
        Step.COMPARE -> {
            Body(bi("My prediction","मेरा अनुमान") + " · ${j.predictionText}")
            Body(j.theoryText)
            Difference(j, audio, model)
            Listen(Comparison(j.a.orEmpty(),j.b.orEmpty()),m.unit,audio,model)
            var details by rememberSaveable { mutableStateOf(false) }
            LinkAction(if (details) bi("Hide calculations","गणना छिपाएँ") else bi("Inspect calculations","गणना जाँचें")) { details = !details }
            if (details) Body(j.summary())
            if (!j.practice) {
                var extra by rememberSaveable { mutableStateOf("") }
                OutlinedTextField(extra, { extra = it.take(24) }, Modifier.fillMaxWidth(),
                    label = { Text(bi("Another B under identical controls", "समान नियंत्रण में एक और बी") + " · " + m.unit) })
                val next = j.appendRepeat(extra)
                Action(bi("Append repeat", "दोहराव जोड़ें"),false,next != null) {
                    next?.let { change(it); extra = "" }
                }
            }
            Action(bi("Read comparison","तुलना सुनें"),false) { audio.read(j.summary()) }
            field("correction",bi("Notebook correction and reason, if any", "कॉपी में सुधार और कारण, यदि हो"))
            advance(bi("Explain my findings","अपने निष्कर्ष समझाएँ"))
        }
        Step.REFLECT -> {
            Body(bi("My prediction","मेरा अनुमान") + " · ${j.predictionText}")
            Body("A · ${j["a"]} → B · ${j["b"]} ${m.unit}")
            listOf(bi("Supports","समर्थन"),bi("Contradicts","विरोध"),bi("Unresolved","अनिर्णीत")).forEach { v ->
                Option(v,j["verdict"] == v) { change(j.edit("verdict",v)) }
            }
            choices("conclusion",listOf(bi("B took longer in these runs","इन मापों में बी को अधिक समय लगा"),bi("A took longer in these runs","इन मापों में ए को अधिक समय लगा"),
                bi("I need more controlled runs","मुझे और नियंत्रित माप चाहिए")))
            field("conclusion",bi("My conclusion", "मेरा निष्कर्ष"))
            field("uncertain",bi("What remains uncertain?", "क्या अनिश्चित है?"))
            field("viva",bi("My viva explanation", "मेरी मौखिक व्याख्या"))
            field("next",bi("Next experiment", "अगला प्रयोग"))
            advance(bi("Save conclusion","निष्कर्ष सहेजें"),j["verdict"].isNotBlank() && j["conclusion"].isNotBlank())
        }
        Step.TRANSFER -> {
            Body(j.puzzle.transfer)
            Action(bi("Read evidence","प्रमाण सुनें"), false, focusKey = "science.evidence") { audio.read(j.puzzle.transfer) }
            decide("transfer")
            advance(bi("Save report and review","रिपोर्ट सहेजें और समीक्षा करें"), j.decision("transfer") != null)
        }
        Step.REVIEW -> Unit
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, click: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(on, role = Role.Checkbox) { click() },
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Checkbox(on,null)
        Spacer(Modifier.width(12.dp))
        Text(label)
    }
}

@Composable
private fun Rehearsal(model: LabModel, audio: LabAudio) {
    val touch = LocalHapticFeedback.current
    val prefs = LocalContext.current.getSharedPreferences("science-access", 0)
    var mode by remember { mutableStateOf(prefs.getString("mode","both")) }
    Body(bi("Practice only. Can you separate two points and tell which is higher? Adjust cues anytime. There is no score.",
        "केवल अभ्यास। दो बिंदु अलग पहचानें। कौन ऊँचा है? संकेत कभी भी बदलें। कोई अंक नहीं।"))
    Panel {
        Body(bi("Point 1 · 4 seconds. Point 2 · 8 seconds.", "बिंदु 1 · 4 सेकंड। बिंदु 2 · 8 सेकंड।"))
        Action(bi("Try two pitches", "दो सुर सुनें"),false) { audio.playTones(listOf(330.0,660.0)) }
        Action(bi("Hear both values","दोनों मान सुनें"),false) { audio.read(bi("Four seconds. Eight seconds.","चार सेकंड। आठ सेकंड।")) }
        Action(bi("Try a touch cue","कंपन आज़माएँ"),false) { touch.performHapticFeedback(HapticFeedbackType.LongPress) }
    }
    Label(bi("Which cues are clear?", "कौन से संकेत स्पष्ट हैं?"))
    listOf("points" to bi("Point order","बिंदु क्रम"),"pitch" to bi("Pitch","सुर"),"speech" to bi("Spoken values","बोले मान"),
        "touch" to bi("Touch","कंपन")).forEach { (key,label) ->
        var clear by remember { mutableStateOf(prefs.getBoolean(key,false)) }
        Toggle(label, clear) {
            clear = !clear
            prefs.edit().putBoolean(key,clear).apply()
            if (key == "touch") model.touchCues = clear
        }
    }
    Label(bi("Preferred replay", "पसंदीदा ध्वनि"))
    listOf("both" to bi("Values then tones","मान फिर सुर"), "speech" to bi("Values only","केवल मान"),
        "pitch" to bi("Tones only","केवल सुर")).forEach { (key,label) ->
        Option(label, mode == key) { mode = key; prefs.edit().putString("mode",key).apply() }
    }
    Toggle(bi("High contrast","अधिक कंट्रास्ट"), model.highContrast) { model.highContrast = !model.highContrast }
    Toggle(bi("Larger text","बड़ा पाठ"), model.textScale != TextScale.STANDARD) {
        model.textScale = if (model.textScale == TextScale.STANDARD) TextScale.LARGE else TextScale.STANDARD
    }
    Toggle(bi("Slow tones","धीमे सुर"), model.slowTones) { model.slowTones = !model.slowTones }
}

@Composable
private fun Listen(c: Comparison, unit: String, audio: LabAudio, model: LabModel, single: Boolean = false) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val i = index.coerceIn(c.points.indices)
    val point = c.points[i]
    val speaking = LocalActions.current?.session?.active == true && !audio.touchExploration
    val touch = LocalHapticFeedback.current
    val prefs = LocalContext.current.getSharedPreferences("science-access", 0)
    val missing = bi("missing or flagged","गायब या संदिग्ध")
    fun value(v: Double?) = v?.let { "${it.show()} $unit" } ?: missing
    val text = buildString {
        append("${i+1} / ${c.points.size}. A · ${value(point.a)}.")
        if (!single) {
            append(" B · ${value(point.b)}.")
            point.difference?.let { append(bi(" B minus A "," बी घटा ए ") + value(it)) }
        }
    }
    fun move(to: Int) {
        audio.stop()
        index = to
        if (speaking) {
            val next = c.points[to]
            audio.read("${to+1}. A. ${value(next.a)}" + if (single) "" else ". B. ${value(next.b)}")
        }
        if (model.touchCues) touch.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    Panel {
        Label(bi("Explore by ear","सुनकर जाँचें"))
        Body(bi("Higher pitch means a larger value. Shared scale 0 to","ऊँचा सुर, बड़ा मान। साझा पैमाना 0 से") + " " + c.scale.hi.show() + " " + unit)
        if (!single && c.unequal) Notice(bi("Different lengths. Only matching positions have differences.",
            "संख्या अलग है। केवल समान क्रम वाले मापों का अंतर मिलेगा।"))
        Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium)
        ReadingPlot(c,i,single)
        val complete = (i..c.points.lastIndex).takeWhile { c.points[it].a != null && (single || c.points[it].b != null) }
        if (complete.size < c.points.size - i) Body(bi("Playback stops at a gap. Step through to inspect it.", "ध्वनि खाली स्थान पर रुकेगी। आगे जाकर जाँचें।"))
        Action(if (single) bi("Play A from here","यहाँ से ए सुनें") else bi("Alternate A then B from here","यहाँ से बारी-बारी ए फिर बी"),
            false, complete.isNotEmpty(), focusKey = "read graph") { audio.playTones(complete.flatMap(c::tones), true) }
        val tones = c.tones(i)
        Action(bi("Replay this point","यह बिंदु दोहराएँ"),false) {
            when (prefs.getString("mode","both")) {
                "pitch" -> if (tones.isEmpty()) audio.read(text) else audio.playTones(tones)
                "speech" -> audio.read(text)
                else -> audio.readThen(text) { if (tones.isNotEmpty()) audio.playTones(tones) }
            }
        }
        c.nextGap(i,single)?.let { gap ->
            Action(bi("Jump to gap at point ${gap+1}", "बिंदु ${gap+1} पर खाली स्थान जाँचें"),false) { move(gap) }
        }
        Command("science.point.previous", i > 0) { move(i-1) }
        Command("science.point.next", i < c.points.lastIndex) { move(i+1) }
        Action(bi("Previous point","पिछला बिंदु"),false,i > 0) { move(i-1) }
        Action(bi("Next point","अगला बिंदु"),false,i < c.points.lastIndex) { move(i+1) }
        Action(bi("Pause at this pair","इस जोड़ी पर रोकें"),false) {
            move((i + (audio.cursor ?: 0) / (if (single) 1 else 2)).coerceAtMost(c.points.lastIndex))
        }
        Toggle(bi("Slow tones","धीमे सुर"),model.slowTones) { model.slowTones = !model.slowTones }
    }
}

@Composable
private fun Replay(j: Journal, audio: LabAudio) {
    val sections = j.sections()
    var position by rememberSaveable { mutableIntStateOf(0) }
    val section = sections[position.coerceIn(sections.indices)]
    var selected by remember { mutableStateOf(emptySet<Int>()) }
    var pending by rememberSaveable { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val written = uri != null && pending.isNotBlank() && runCatching {
            context.contentResolver.openOutputStream(uri,"wt")?.bufferedWriter()?.use { it.write(pending) } != null
        }.getOrDefault(false)
        notice = if (written) bi("Selected sections exported.","चुने हिस्से निर्यात हुए।") else bi("No export completed.","निर्यात पूरा नहीं हुआ।")
        pending = ""
    }
    Body(bi("Saved on this device. Review each section before sharing.","इसी उपकरण पर सहेजा। साझा करने से पहले हर भाग जाँचें।"))
    Panel {
        Label(bi("Investigation summary","जाँच का सार"))
        Body(j.overview())
        Action(bi("Hear summary","सार सुनें"),false) { audio.read(j.overview()) }
        var jumps by rememberSaveable { mutableStateOf(false) }
        LinkAction(bi("Jump to evidence or reasoning","प्रमाण या तर्क पर जाएँ")) { jumps = !jumps }
        if (jumps) sections.forEachIndexed { index, item ->
            LinkAction("${index+1} · ${item.title}") { audio.stop(); position = index; jumps = false; audio.read(item.toString()) }
        }
    }
    Panel {
        Label("${position+1} / ${sections.size} · ${section.title}")
        Text(section.content,Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        Command("science.section.read") { audio.read(section.toString()) }
        Command("science.section.next",position < sections.lastIndex) { audio.stop(); position++ }
        Action(bi("Read section","भाग सुनें")) { audio.read(section.toString()) }
        Action(bi("Previous section","पिछला भाग"),false,position > 0) { audio.stop(); position-- }
        Action(bi("Next section","अगला भाग"),false,position < sections.lastIndex) { audio.stop(); position++ }
        Toggle(bi("Include in export","निर्यात में जोड़ें"), position in selected) {
            selected = if (position in selected) selected - position else selected + position
        }
    }
    Action(bi("Read entire investigation","पूरी जाँच सुनें"),false) { audio.read(sections.joinToString(". ")) }
    Body(bi("The export includes the investigation type and source. Remove personal details by excluding those sections.", "निर्यात में जाँच का प्रकार और स्रोत भी होंगे। निजी जानकारी वाले भाग न चुनें।"))
    if (selected.isNotEmpty()) Body(selected.sorted().joinToString { sections[it].title })
    Action(bi("Export selected","चुने भाग निर्यात करें") + " (${selected.size})",false,selected.isNotEmpty()) {
        pending = j.sourceLabel + "\n" + j.model.nameText + "\n\n" + sections.export(selected)
        runCatching { launcher.launch("PlotBack-science.txt") }.onFailure { notice = bi("No file picker","फ़ाइल चयन उपलब्ध नहीं") }
    }
    Notice(notice)
    Label(bi("Review together","मिलकर जाँचें"))
    Body(if (j.decision("transfer") == j.puzzle.answer) bi("Transfer decision matches.","नया निर्णय सही है।")
        else bi("Revisit the new case.","नया सवाल फिर देखें।"))
    Body(bi("Discuss the source, one control, and whether the conclusion allows for uncertainty. No marks for personal explanations.",
        "स्रोत, एक नियंत्रण और निष्कर्ष में अनिश्चितता पर चर्चा करें। निजी व्याख्या पर अंक नहीं।"))
}
