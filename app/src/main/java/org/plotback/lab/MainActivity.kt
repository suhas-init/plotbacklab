package org.plotback.lab

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import org.plotback.lab.domain.*
import org.plotback.lab.examcorner.OnDeviceRecognizer
import org.plotback.lab.examcorner.VoiceSupport
import org.plotback.lab.curriculum.fromAssets

class MainActivity : ComponentActivity() {
    internal val model by viewModels<LabModel>()
    private lateinit var feedback: Feedback
    internal val voiceActions = VoiceActions()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        feedback = Feedback(this)
        feedback.beforePlayback = {
            (voiceActions.dialog ?: voiceActions).cancelTurn?.invoke()
        }
        feedback.interrupted = { voiceActions.interrupt() }
        val prefs = getSharedPreferences("accessibility", MODE_PRIVATE)
        if (savedInstanceState == null || lastNonConfigurationInstance == null) {
            model.boldReading = prefs.getBoolean("boldReading", false)
            model.spacedReading = prefs.getBoolean("spacedReading", false)
            model.highContrast = prefs.getBoolean("contrast", true)
            model.reduceMotion = prefs.getBoolean("motion", false)
            model.announceCycles = prefs.getBoolean("counts", false)
            model.slowSpeech = prefs.getBoolean("slow", false)
            model.voicePitch = VoicePitch.entries.firstOrNull { it.name == prefs.getString("voicePitch", null) }
                ?: VoicePitch.DEFAULT
            model.autoPlayRain = prefs.getBoolean("autoPlayRain", false)
            model.touchCues = prefs.getBoolean("touch", false)
            model.slowTones = prefs.getBoolean("pace", false)
            model.quiet = prefs.getBoolean("quiet", false)
            model.appearance = Appearance.entries.firstOrNull { it.name == prefs.getString("theme", "") }
                ?: Appearance.SYSTEM
        }
        if (savedInstanceState == null || lastNonConfigurationInstance == null) {
            model.language = AppLanguage.saved(this) ?: AppLanguage.ENGLISH
            model.textScale = TextScale.entries.firstOrNull { it.name == prefs.getString("textScale", "") } ?: TextScale.STANDARD
            if (!prefs.getBoolean("onboarded", false) && model.intro == -1) model.intro = 0
        }
        model.language = AppLanguage.saved(this) ?: model.language
        org.plotback.lab.domain.Spoken.hindi = model.language == AppLanguage.HINDI
        model.onIntroDone = { prefs.edit { putBoolean("onboarded", true) } }
        model.bootMarker = {
            android.provider.Settings.Global.getInt(contentResolver, android.provider.Settings.Global.BOOT_COUNT, 0).toLong()
        }
        model.exam.useBank(org.plotback.lab.curriculum.CurriculumReader.fromAssets(this, (AppLanguage.saved(this) ?: AppLanguage.ENGLISH).tag))
        val dictation = OnDeviceRecognizer(this, model.language.tag + "-IN")
        model.exam.recognizer = dictation
        if (model.language == AppLanguage.ENGLISH &&
            dictation.support() in setOf(VoiceSupport.TOO_OLD, VoiceSupport.NO_ENGINE)) {
            voiceActions.recognizer = bundledEnglish(this)
        }
        model.attachStore(NotebookStore(this))
        model.attachDrafts(FileDraftStore(java.io.File(filesDir, "drafts")))
        setContent { Lab(model, feedback) }
    }

    override fun attachBaseContext(newBase: Context) {
        val saved = AppLanguage.saved(newBase)
        super.attachBaseContext(if (saved == null) newBase else newBase.withLanguage(saved))
    }

    /** Applies and remembers the language, then rebuilds the screen. Saved work and the open step are kept by the model. */
    internal fun switchLanguage(language: AppLanguage) {
        getSharedPreferences(AppLanguage.PREFS, MODE_PRIVATE).edit { putString(AppLanguage.KEY, language.tag) }
        feedback.stop()
        recreate()
    }

    override fun onPause() {
        voiceActions.interrupt()
        model.interrupt()
        feedback.stop()
        super.onPause()
    }

    override fun onDestroy() {
        (voiceActions.recognizer as? AutoCloseable)?.close()
        feedback.close()
        super.onDestroy()
    }
}

fun Double.fmt() = measured()

internal fun LabModel.readback(): String = when (page) {
    LabPage.SIM -> if (lesson.stage == Stage.PREDICT && lesson.points.isNotEmpty()) {
        val graph = lesson.series()
        graph.description(graph.marks.first { it.id == lesson.selected }) + " " + lesson.summary()
    } else lesson.summary()
    LabPage.STUDY -> study.summary()
    LabPage.FAULTY -> faulty.readback()
    LabPage.EXAM -> exam.readback()
    LabPage.ACTIVITIES -> activity?.let { id -> exam.bank.activity(id)?.let { "${it.title}. ${it.objective}" } } ?: "Activity sheets. Choose one."
    LabPage.SHEET -> graph?.let { g -> g.points.indices.joinToString(". ") { g.describe(it) } } ?: sheetDoc?.summaryLine ?: sheet.summary()
    LabPage.DUO -> duo.savedLight?.summaryLine ?: duo.statusSummary()
    LabPage.DISSOLVE -> dissolve.summary()
    LabPage.HOME -> listOfNotNull(resumeLabel(), page.description).joinToString(". ")
    LabPage.EXPERIMENTS -> experiments.joinToString(". ") { it.title }
    LabPage.DATA -> if (dataStarted) rain.instructions(rainDraft.text) else "Data Lab. Choose a rainfall source."
    LabPage.EVIDENCE -> evidence.summary()
    LabPage.LIGHT -> light.summary() + " " + light.instruction()
    LabPage.TILT -> tilt.summary() + " " + tilt.instruction()
    LabPage.READER, LabPage.CAMERA -> camera.summary()
    LabPage.SOUND -> pitch.summary()
}

@Composable
fun Lab(model: LabModel, audio: LabAudio) {
    val context = LocalContext.current
    val night = when (model.appearance) {
        Appearance.SYSTEM -> isSystemInDarkTheme()
        Appearance.PAPER -> false
        Appearance.NIGHT -> true
    }
    val colors = remember(night, model.highContrast) { palette(model.highContrast, night) }
    val view = LocalView.current
    SideEffect {
        (context as? ComponentActivity)?.window?.let { window ->
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = colors.background.luminance() > .5f
            bars.isAppearanceLightNavigationBars = bars.isAppearanceLightStatusBars
        }
        audio.slow = model.slowSpeech
        audio.slowTones = model.slowTones
        audio.quiet = model.quiet
        if (audio is Feedback) audio.pitch = model.voicePitch.multiplier
    }
    LaunchedEffect(model.boldReading, model.spacedReading, model.slowSpeech, model.touchCues, model.highContrast, model.reduceMotion,
        model.announceCycles, model.appearance, model.slowTones, model.quiet, model.voicePitch, model.autoPlayRain, model.textScale) {
        context.getSharedPreferences("accessibility", Context.MODE_PRIVATE).edit {
            putBoolean("boldReading", model.boldReading)
            putBoolean("spacedReading", model.spacedReading)
            putBoolean("contrast", model.highContrast)
            putBoolean("motion", model.reduceMotion)
            putBoolean("counts", model.announceCycles)
            putBoolean("slow", model.slowSpeech)
            putBoolean("touch", model.touchCues)
            putBoolean("pace", model.slowTones)
            putBoolean("quiet", model.quiet)
            putBoolean("autoPlayRain", model.autoPlayRain)
            putString("voicePitch", model.voicePitch.name)
            putString("textScale", model.textScale.name)
            putString("theme", model.appearance.name)
        }
    }
    val page = model.page
    val commands = remember { (context as? MainActivity)?.voiceActions ?: VoiceActions() }
    val location = model.location
    val lesson = model.lesson
    var clearing by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    var clearedSession by remember { mutableStateOf(false) }
    fun open(destination: LabPage) {
        audio.stop()
        model.navigate(destination)
    }
    fun back() {
        audio.stop()
        if (!model.settings && model.dirtyRain) discard = true else model.back()
    }
    BackHandler(page != LabPage.HOME || model.settings) { back() }
    DisposableEffect(location) { onDispose { audio.stop() } }
    LaunchedEffect(lesson.run.status, lesson.run.periods.size) {
        if (page == LabPage.SIM && !model.settings && lesson.stage == Stage.MEASURE &&
            model.announceCycles && !model.quiet && audio.voice == VoiceState.AVAILABLE && !audio.touchExploration) {
            when (lesson.run.status) {
                Status.RUNNING -> audio.read(if (lesson.run.periods.isEmpty()) "Simulation started" else
                    "${lesson.run.periods.size}")
                Status.COMPLETE -> audio.read("Ten swings complete")
                Status.PAUSED -> audio.read(lesson.pauseMessage())
                Status.READY -> Unit
            }
        }
    }

    val density = LocalDensity.current
    val scaled = remember(density, model.textScale) { Density(density.density, density.fontScale * model.textScale.factor) }
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(LocalReadingStyle provides ReadingStyle(model.boldReading, model.spacedReading), LocalCue provides rememberCues(model.touchCues), LocalActions provides commands, LocalDensity provides scaled, LocalReturnFocus provides model.focus,
            LocalTextSelectionColors provides TextSelectionColors(colors.primary, colors.primary.copy(alpha = .22f))) {
            Surface(Modifier.fillMaxSize(), color = colors.background, contentColor = colors.onBackground) {
                BoxWithConstraints(Modifier.safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
                    val compact = maxHeight < 430.dp || LocalDensity.current.fontScale > 1.4f || maxWidth < 345.dp
                    val header = @Composable {
                        Header(model, ::back, { open(LabPage.HOME) }) {
                            model.interrupt()
                            audio.stop()
                            model.settings = true
                        }
                    }
                    var virtualStem by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                    if (virtualStem && page == LabPage.HOME && !model.settings && model.intro < 0) {
                        org.plotback.lab.virtualstem.VirtualStem(audio, model.touchCues, model) { virtualStem = false }
                    } else Column(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
                        if (!compact) header()
                        val scrollGeneration = model.scrollGeneration
                        key(location, scrollGeneration) {
                            val scroll = remember {
                                // Start each new viva at the reading, even after an earlier attempt.
                                val start = if (page == LabPage.EVIDENCE && !model.settings) 0 else model.scrolls[location] ?: 0
                                ScrollState(start)
                            }
                            DisposableEffect(scroll) {
                                onDispose {
                                    if (model.scrollGeneration == scrollGeneration) model.scrolls[location] = scroll.value
                                }
                            }
                            val paneName = paneTitleText(model, location)
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll)
                                .padding(horizontal = if (compact) 16.dp else 20.dp, vertical = 16.dp)
                                .semantics { paneTitle = paneName },
                                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (compact) header()
                                if (model.intro < 0) VoicePanel(model, audio, commands, paneName, ::back, { open(LabPage.HOME) }) {
                                    model.interrupt()
                                    audio.stop()
                                    model.settings = true
                                }
                                if (clearedSession) Notice("Session data cleared. Accessibility settings kept.")
                                if (model.intro >= 0 && !model.settings) Onboarding(model, audio)
                                else if (model.settings) Settings(model, audio, ::back) {
                                    audio.stop()
                                    model.clearSessionData()
                                    clearedSession = true
                                }
                                else when (page) {
                                    LabPage.HOME -> StartScreen(model, audio, {
                                        audio.stop()
                                        virtualStem = true
                                    }) {
                                        clearedSession = false
                                        open(it)
                                    }
                                    LabPage.EXPERIMENTS -> Library(::open)
                                    LabPage.DATA -> DataLab(model, audio)
                                    LabPage.EVIDENCE -> if (model.evidence.peer != null) PeerLab(model, audio)
                                        else EvidenceLab(model, audio, ::open)
                                    LabPage.LIGHT -> SensorLab(page, model.light, model, audio, ::open)
                                    LabPage.TILT -> SensorLab(page, model.tilt, model, audio, ::open)
                                    LabPage.STUDY -> StudyLab(model, audio, model.study, ::open)
                                    LabPage.DISSOLVE -> DissolveLab(model, audio, model.dissolve, ::open)
                                    LabPage.FAULTY -> FaultyLab(model, audio, ::open)
                                    LabPage.EXAM -> ExamLab(model, audio, ::open)
                                    LabPage.ACTIVITIES -> ActivitiesLab(model, audio, ::open)
                                    LabPage.SHEET -> SheetLab(model, audio, ::open)
                                    LabPage.DUO -> DuoLab(model, audio, ::open)
                                    LabPage.SOUND -> PitchLab(audio, model.pitch)
                                    LabPage.READER, LabPage.CAMERA -> CameraLab(model, audio)
                                    LabPage.SIM -> PendulumLesson(model, audio) {
                                        model.pause()
                                        audio.stop()
                                        clearing = true
                                    }
                                }
                                if (!model.settings && model.intro < 0 && org.plotback.lab.tutor.helpAllowed(model, page)) {
                                    LabHelp(page, audio, model.quiet, facts = org.plotback.lab.tutor.tutorFacts(model, page))
                                }
                                if (compact && !model.settings) LinkAction(stringResource(R.string.chrome_read_step), icon = Glyph.Read) { audio.read(model.readback()) }
                                if (compact) audio.error?.let { Notice(it, true) }
                            }
                        }
                        if (!compact || audio.playing) {
                            HorizontalDivider(color = colors.outlineVariant)
                            if (!compact) audio.error?.let { Box(Modifier.padding(horizontal = 16.dp)) { Notice(it, true) } }
                            Row(Modifier.fillMaxWidth().background(colors.surface), horizontalArrangement = Arrangement.SpaceEvenly) {
                                if (!compact && !model.settings) {
                                    Box(Modifier.weight(1.2f), contentAlignment = Alignment.Center) {
                                        LinkAction(stringResource(R.string.chrome_read_step), icon = Glyph.Read) { audio.read(model.readback()) }
                                    }
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    LinkAction(stringResource(R.string.chrome_stop_audio), audio.playing || audio.error != null, icon = Glyph.Stop) { audio.stop() }
                                }
                            }
                        }
                    }
                }
            }
            if (discard) ConfirmDialog("Discard this draft?", "Discard changes", { discard = false }) {
                discard = false
                model.rainDraft.reset(model.rain.points.getOrNull(model.rain.selected)?.toString().orEmpty())
                model.back()
            }
            if (clearing) ConfirmDialog("Clear all practice runs, points and predictions?", "Clear all", { clearing = false }) {
                clearing = false
                model.update(Lesson())
                model.loadCoordinates()
                model.simView = Exploration()
                model.lastTask = null
                model.scrolls.keys.removeAll { it.startsWith("Simulation") }
            }
        }
    }
}

@Composable
internal fun ConfirmDialog(title: String, confirm: String, cancel: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, shape = cardShape, containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, Modifier.verticalScroll(rememberScrollState()), fontWeight = FontWeight.Bold) },
        confirmButton = { TextButton(accept, Modifier.heightIn(min = 48.dp)) { Text(confirm) } },
        dismissButton = { TextButton(cancel, Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.set2_keep_work)) } })
}

@Composable
private fun Header(model: LabModel, back: () -> Unit, home: () -> Unit, access: () -> Unit) {
    val compact = LocalDensity.current.fontScale > 1.4f
    val isHome = model.page == LabPage.HOME
    val accessButton = @Composable {
        TextButton(access, Modifier.heightIn(min = 48.dp).anchor("access"), shape = controlShape,
            colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            LabGlyph(Glyph.Access, LocalContentColor.current)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.chrome_accessibility), fontSize = 16.sp, lineHeight = 23.sp, fontWeight = FontWeight.SemiBold)
        }
    }
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(c.surface)) {
        FlowRow(Modifier.fillMaxWidth().padding(horizontal = if (compact) 0.dp else 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (model.settings) LinkAction(stringResource(R.string.chrome_done), onClick = back)
            else {
                Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isHome) {
                        Image(painterResource(R.drawable.ic_lab), null, Modifier.size(36.dp).clip(controlShape))
                        Spacer(Modifier.width(8.dp))
                        Text("PlotBack Lab", fontWeight = FontWeight.Bold, letterSpacing = (-.5).sp,
                            fontSize = 20.sp, lineHeight = 26.sp)
                    } else {
                        LinkAction(stringResource(R.string.chrome_back), icon = Glyph.Back, onClick = back)
                        if (!compact) LinkAction(stringResource(R.string.chrome_home), onClick = home)
                    }
                }
                if (!compact) accessButton()
            }
        }
        if (compact && !model.settings) {
            if (!isHome) LinkAction(stringResource(R.string.chrome_home), onClick = home)
            accessButton()
        }
        HorizontalDivider(color = c.outlineVariant)
    }
}

@Composable
private fun Settings(model: LabModel, audio: LabAudio, done: () -> Unit, clear: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    var confirmClear by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var testPoint by remember { mutableIntStateOf(0) }
    Display(stringResource(R.string.set2_title))
    val activity = androidx.activity.compose.LocalActivity.current as? MainActivity
    Panel {
        Label(stringResource(R.string.set_language), MaterialTheme.colorScheme.primary)
        ChoiceChips(AppLanguage.entries.map { l -> Chip(l.nativeName, model.language == l) { activity?.switchLanguage(l) } })
        Body(stringResource(R.string.set_language_note))
        Label(stringResource(R.string.set_text_size), MaterialTheme.colorScheme.primary)
        ChoiceChips(listOf(
            Chip(stringResource(R.string.text_standard), model.textScale == TextScale.STANDARD) { model.textScale = TextScale.STANDARD },
            Chip(stringResource(R.string.text_large), model.textScale == TextScale.LARGE) { model.textScale = TextScale.LARGE },
            Chip(stringResource(R.string.text_xlarge), model.textScale == TextScale.EXTRA) { model.textScale = TextScale.EXTRA }))
    }
    Panel {
        Label(stringResource(R.string.set_profiles), MaterialTheme.colorScheme.primary)
        Body(stringResource(R.string.set_profiles_note))
        val names = mapOf(Profile.STANDARD to R.string.profile_standard, Profile.READER to R.string.profile_reader,
            Profile.LOW_VISION to R.string.profile_low_vision, Profile.CONTRAST to R.string.profile_contrast,
            Profile.QUIET to R.string.profile_quiet)
        names.forEach { (profile, label) ->
            Action(stringResource(label), false) {
                audio.stop()
                model.undoSettings = model.snapshotSettings()
                model.profileNote = profile
                model.applyProfile(profile)
            }
        }
        model.profileNote?.let { p ->
            Notice(stringResource(R.string.profile_applied, stringResource(names.getValue(p))))
            Action(stringResource(R.string.profile_undo), false) {
                model.undoSettings?.let { model.restoreSettings(it) }
                model.undoSettings = null; model.profileNote = null
            }
        }
        Action(stringResource(R.string.set_restore), false) { model.restoreSettings(DEFAULT_SETTINGS); model.profileNote = null; model.undoSettings = null }
        Action(stringResource(R.string.set_intro_again), false) { model.settings = false; model.intro = 0 }
    }
    Panel {
        Label(stringResource(R.string.set2_appearance), MaterialTheme.colorScheme.primary)
        val appearanceNames = mapOf(Appearance.SYSTEM to stringResource(R.string.set2_app_system),
            Appearance.PAPER to stringResource(R.string.set2_app_paper), Appearance.NIGHT to stringResource(R.string.set2_app_night))
        ChoiceChips(Appearance.entries.map { choice -> Chip(appearanceNames.getValue(choice), choice == model.appearance) { model.appearance = choice } })
        Toggle(stringResource(R.string.set2_high_contrast), model.highContrast) { model.highContrast = it }
        Toggle(tr("Bold reading text", "पठन का मोटा अक्षर"), model.boldReading) { model.boldReading = it }
        Toggle(tr("Extra line spacing", "पंक्तियों में अधिक दूरी"), model.spacedReading) { model.spacedReading = it }
        Body(tr("Preview. Keep both phones still while measuring.", "नमूना। मापते समय दोनों फ़ोन स्थिर रखें।"))
        Toggle(stringResource(R.string.set2_reduce_motion), model.reduceMotion) { model.reduceMotion = it }
    }
    Panel {
        Label(stringResource(R.string.set2_speech), MaterialTheme.colorScheme.primary)
        Toggle(stringResource(R.string.set2_quiet), model.quiet) { audio.stop(); model.quiet = it }
        Body(stringResource(R.string.set2_quiet_note))
        Toggle(stringResource(R.string.set2_slower_speech), model.slowSpeech) { model.slowSpeech = it }
        val pitchNames = mapOf(VoicePitch.LOWER to stringResource(R.string.set2_pitch_lower),
            VoicePitch.DEFAULT to stringResource(R.string.set2_pitch_default), VoicePitch.HIGHER to stringResource(R.string.set2_pitch_higher))
        ChoiceChips(VoicePitch.entries.map { pitch -> Chip(pitchNames.getValue(pitch), model.voicePitch == pitch) {
            audio.stop()
            model.voicePitch = pitch
        } })
        Toggle(stringResource(R.string.set2_speak_count), model.announceCycles) { model.announceCycles = it }
        Body(stringResource(R.string.set2_count_note))
        Body(voiceStatusText(audio.voice, model.language))
        Action(stringResource(R.string.set2_test_voice), false, !model.quiet && audio.voice == VoiceState.AVAILABLE) {
            audio.read("This is your reading speed. The reading is forty five millimetres.")
        }
    }
    Panel {
        Label(stringResource(R.string.set2_graph_touch), MaterialTheme.colorScheme.primary)
        Toggle(stringResource(R.string.set2_slower_tones), model.slowTones) { model.slowTones = it }
        Toggle(stringResource(R.string.set2_autoplay), model.autoPlayRain) { model.autoPlayRain = it }
        Action(stringResource(R.string.set2_test_tones), false, !model.quiet) { audio.playTones(listOf(330.0, 495.0, 660.0)) }
        val cue = LocalCue.current
        if (model.touchCues) {
            var rehearse by remember { mutableStateOf(false) }
            Toggle(tr("Rehearse touch patterns", "स्पर्श संकेत आज़माएँ"), rehearse) { rehearse = it }
            if (rehearse) Cue.entries.forEach { item ->
                LinkAction(tr(item.en, item.hi)) { cue(item) }
            }
        }
        Toggle(stringResource(R.string.set2_touch_cues), model.touchCues) { model.touchCues = it }
        Action(stringResource(R.string.set2_test_cue), false, model.touchCues) { haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
        Toggle(stringResource(R.string.set2_test_talkback), checking) {
            checking = it
            testPoint = 0
        }
        if (checking) {
            Body(stringResource(R.string.set2_talkback_note))
            val row = RainSource.example.rows[testPoint]
            Action(stringResource(R.string.set2_next_point), false) { testPoint = (testPoint + 1) % 3 }
            Text(stringResource(R.string.set2_point, testPoint + 1, row.month, row.mm),
                Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
    }
    LinkAction(stringResource(R.string.set2_clear_all)) { audio.stop(); confirmClear = true }
    if (confirmClear) ConfirmDialog(stringResource(R.string.set2_clear_ask),
        stringResource(R.string.set2_clear_confirm), { confirmClear = false }) {
        confirmClear = false
        clear()
    }
    Action(stringResource(R.string.set2_return), onClick = done)
}

@Composable
internal fun Toggle(label: String, value: Boolean, set: (Boolean) -> Unit) {
    RegisterVoice(label) { set(!value) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).anchor(label)
        .toggleable(value, role = Role.Switch, onValueChange = set),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f).padding(end = 12.dp), fontSize = 18.sp, lineHeight = 24.sp,
            fontWeight = FontWeight.Medium)
        Switch(value, null)
    }
}

@Composable
private fun ColumnScope.PendulumLesson(model: LabModel, audio: LabAudio, clearPrompt: () -> Unit) {
    val lesson = model.lesson
    when (lesson.stage) {
        Stage.INTRO -> Intro(model)
        Stage.MEASURE -> Measure(model)
        Stage.GRAPH -> Plot(model, audio)
        Stage.PREDICT -> Predict(model, audio)
        Stage.CONFIRM -> Confirm(model)
        Stage.REVEAL -> {
            Display("Ten swings complete")
            Body("You chose ${lesson.choice} cm for a ${lesson.goal.fmt()} second target.")
            Action("Reveal result") { model.update(lesson.reveal()) }
        }
        Stage.REVIEW -> Review(model)
    }
    if (lesson.stage != Stage.INTRO) {
        TextButton(clearPrompt, Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
            Text("Clear session", fontSize = 16.sp)
        }
    }
}
