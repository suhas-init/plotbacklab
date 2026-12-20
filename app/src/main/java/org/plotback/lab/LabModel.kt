package org.plotback.lab

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.plotback.lab.domain.*

class Draft {
    var text by mutableStateOf("")
    var buttons by mutableStateOf(false)
    var step by mutableStateOf("1")
    fun reset(value: String = "") {
        text = value
        buttons = false
        step = "1"
    }
}

class Exploration {
    var large by mutableStateOf(false)
    var list by mutableStateOf(false)
    var comparison by mutableStateOf(false)
    var scale by mutableStateOf(false)
    /** Stable id of the pinned reading A, or null. Cleared when its source disappears. */
    var pin by mutableStateOf<Int?>(null)
    var tools by mutableStateOf(false)
    var touch by mutableStateOf(false)
}

internal const val FAULTY_DRAFT = "faulty-v1"

class LabModel : ViewModel() {
    var page by mutableStateOf(LabPage.HOME)
    private var parent = LabPage.HOME
    var settings by mutableStateOf(false)
    var appearance by mutableStateOf(Appearance.SYSTEM)
    var boldReading by mutableStateOf(false)
    var spacedReading by mutableStateOf(false)
    var slowSpeech by mutableStateOf(false)
    internal var voicePitch by mutableStateOf(VoicePitch.DEFAULT)
    var slowTones by mutableStateOf(false)
    var quiet by mutableStateOf(false)
    var touchCues by mutableStateOf(false)
    var textScale by mutableStateOf(TextScale.STANDARD)
    var language by mutableStateOf(AppLanguage.ENGLISH)
    /** First-launch introduction step, or -1 when finished or skipped. */
    var intro by mutableIntStateOf(-1)
    var onIntroDone: () -> Unit = {}
    internal var undoSettings by mutableStateOf<SettingsSnapshot?>(null)
    internal var profileNote by mutableStateOf<Profile?>(null)
    var reduceMotion by mutableStateOf(false)
    var highContrast by mutableStateOf(true)
    var announceCycles by mutableStateOf(false)
    var autoPlayRain by mutableStateOf(false)
    internal val focus = FocusTarget()
    val scrolls = mutableMapOf<String, Int>()
    var scrollGeneration by mutableIntStateOf(0)
        private set
    var lastTask by mutableStateOf<LabPage?>(null)
    private var returningToResume = false
    var notice by mutableStateOf("")
    var pendingRainSpeech by mutableStateOf<String?>(null)
    var pendingRainTones by mutableStateOf(false)
    var rainGraphReviewed = false
    var dataStarted by mutableStateOf(false)
    var rain by mutableStateOf(RainLesson())
    val rainDraft = Draft()
    var editingGraph by mutableStateOf(false)
    var rainView by mutableStateOf(Exploration())
    internal val evidence = EvidenceSession()
    val light = SensorNotebook(Quantity.LIGHT)
    val tilt = SensorNotebook(Quantity.ANGLE)
    internal val study = PendulumStudy()
    internal val dissolve = DissolveStudy()
    /** Restart-safe boot identifier. Set by the activity; a changed value invalidates a running interval. */
    var bootMarker: () -> Long = { 0L }
    internal val faulty = FaultySession(DeviceClock) { bootMarker() }
    internal var drafts: DraftStore? = null
    internal val duo = DuoHub()
    internal val exam = ExamHub(DeviceClock) { bootMarker() }
    /** Activity sheet currently open, by curriculum id. */
    var activity by mutableStateOf<String?>(null)
    internal val book = ActivityBook()
    internal val sheet = SheetSession()
    /** Saved lab-sheet checklist being reviewed, read only. */
    internal var graph by mutableStateOf<SheetGraph?>(null)
    internal var sheetDoc by mutableStateOf<InvestigationDoc?>(null)
    internal fun sheetSaved(doc: InvestigationDoc) { lastSavedDoc = doc }

    /** Saved activity sheet being reviewed, read only. */
    internal var activityDoc by mutableStateOf<InvestigationDoc?>(null)
    val pitch = PitchSession()
    val camera = CameraSession()
    val xDraft = Draft()
    val yDraft = Draft()
    var simView by mutableStateOf(Exploration())
    /** Local transactional store for explicitly saved investigations. Null in plain JVM tests. */
    internal var store: NotebookStore? = null
    internal var saved by mutableStateOf(emptyList<SavedSummary>())
        private set
    var storeNotice by mutableStateOf("")
    /** Id of the saved investigation whose rename dialog is open, if any. */
    var renamePrompt by mutableStateOf<String?>(null)
    /** Id of the saved investigation whose delete confirmation is open, if any. */
    var deletePrompt by mutableStateOf<String?>(null)
    /** Document most recently saved or reopened, offered for export where it is shown. */
    internal var lastSavedDoc by mutableStateOf<InvestigationDoc?>(null)
        private set
    var lesson by mutableStateOf(Lesson())
        private set
    var position by mutableFloatStateOf(-1f)
        private set

    val location: String get() = when {
        settings -> "Accessibility"
        page == LabPage.READER && camera.tableMode -> when {
            camera.confirmedView != null -> tx("Review table")
            camera.candidate != null -> tx("Second view")
            else -> tx("Scan a table")
        }
        page == LabPage.DATA -> when {
            !dataStarted -> tx("Data Lab")
            rain.stage == RainStage.PLOT -> tx("Plot %s", rain.rows[rain.selected].month)
            else -> tx("Rainfall · %s", rain.stage.name.lowercase())
        }
        page == LabPage.SIM -> tx("Simulation · %s %s cm", lesson.stage.name.lowercase(), lesson.run.length)
        page == LabPage.STUDY -> tx("Pendulum study · %s", study.stage.title.lowercase())
        page == LabPage.DISSOLVE -> tx("Dissolving study · %s", dissolve.stage.title.lowercase())
        page == LabPage.EVIDENCE -> evidence.location
        page == LabPage.DUO -> tx("Two-phone pendulum · %s", duo.role.name.lowercase())
        page == LabPage.EXAM -> exam.location()
        page == LabPage.ACTIVITIES -> activityDoc?.let { tx("Saved activity · ") + it.title } ?: activity?.let { id ->
            val a = exam.bank.activity(id)
            val p = book.of(id)
            tx("Activity · ") + (a?.title ?: tx("sheet")) + " · " + p.stage.title.lowercase() +
                (if (p.stage == AStage.STEPS && a != null) tx(" %s of %s", p.step.coerceIn(0, a.steps.lastIndex) + 1, a.steps.size) else "")
        } ?: tx("Activity sheets")
        page == LabPage.SHEET && graph != null -> GRAPH_KIND
        page == LabPage.SHEET -> sheetDoc?.let { tx("Saved lab sheet · ") + it.title } ?: when (sheet.stage) {
            SheetStage.SOURCE -> tx("Lab sheet checklist")
            SheetStage.REVIEW -> tx("Lab sheet · check the text")
            SheetStage.CHECKLIST -> tx("Lab sheet · step %s of %s", sheet.current + 1, sheet.steps.size)
            SheetStage.DONE -> tx("Lab sheet · finished")
        }
        page == LabPage.FAULTY -> tx("Find the faulty trial · %s", faulty.stage.title.lowercase()) +
            (if (faulty.stage == FaultStage.CASE) " ${faulty.caseStep.title.lowercase()}" else "")
        page == LabPage.LIGHT && light.exploring -> tx("Light readings")
        page == LabPage.TILT && tilt.exploring -> tx("Angle readings")
        else -> page.title
    }

    fun resumeLabel(): String? = when (lastTask) {
        LabPage.DATA -> if (dataStarted) "Continue rainfall · " + when (rain.stage) {
            RainStage.LOCKED -> "answer locked"
            RainStage.QUESTION -> "question"
            RainStage.RESULT -> "review"
            RainStage.TABLE -> "source table"
            else -> "${rain.rows[rain.selected].month}, point ${rain.selected + 1} of 3"
        } else null
        LabPage.SIM -> tx("Continue pendulum · %s", lesson.stage.name.lowercase())
        LabPage.STUDY -> tx("Continue pendulum study · %s", study.stage.title.lowercase())
        LabPage.DISSOLVE -> tx("Continue dissolving study · %s", dissolve.stage.title.lowercase())
        LabPage.DUO -> if (duo.role != DuoRole.NONE) tx("Continue two-phone pendulum") else null
        LabPage.EXAM -> if (exam.inProgress) tx("Continue practice exam") else null
        LabPage.ACTIVITIES -> book.inProgress?.let { id -> tx("Continue activity · ") + (exam.bank.activity(id)?.title ?: tx("sheet")) }
        LabPage.SHEET -> if (sheet.inProgress) tx("Continue lab sheet checklist") else null
        LabPage.FAULTY -> if (faulty.inProgress) tx("Continue faulty trial · %s", faulty.stage.title.lowercase()) else null
        LabPage.EVIDENCE -> when {
            evidence.peer != null -> tx("Continue peer challenge")
            else -> tx("Continue Evidence Challenge")
        }
        LabPage.LIGHT -> tx("Continue light lab · %s", light.countLabel())
        LabPage.TILT -> tx("Continue angle lab · %s", tilt.countLabel())
        LabPage.SOUND -> tx("Continue pitch lab")
        LabPage.CAMERA -> if (camera.practiceMode) tx("Continue camera practice · %s kept", camera.practice.periods.size)
            else tx("Continue motion tracker · %s swings", camera.goal)
        LabPage.READER -> tx("Return to sheet reader")
        else -> null
    }

    private fun hasWork(task: LabPage): Boolean = when (task) {
        LabPage.DATA -> dataStarted
        LabPage.EVIDENCE -> evidence.current != null || evidence.peer != null
        LabPage.LIGHT -> light.values.isNotEmpty()
        LabPage.TILT -> tilt.values.isNotEmpty()
        LabPage.SIM -> lesson.stage != Stage.INTRO
        LabPage.STUDY -> study.inProgress
        LabPage.FAULTY -> faulty.inProgress
        LabPage.EXAM -> exam.inProgress
        LabPage.ACTIVITIES -> book.inProgress != null
        LabPage.SHEET -> sheet.inProgress
        LabPage.DUO -> duo.role != DuoRole.NONE
        LabPage.DISSOLVE -> dissolve.inProgress
        LabPage.SOUND -> pitch.frequency != 440 || pitch.second != 0
        LabPage.CAMERA -> camera.completed.isNotEmpty() || camera.active || camera.practice.periods.isNotEmpty()
        else -> false
    }

    fun navigate(next: LabPage, resume: Boolean = false) {
        if (hasWork(page)) lastTask = page
        else if (lastTask == page) lastTask = null
        pause()
        faulty.interrupt()
        exam.interrupt()
        light.deactivate()
        tilt.deactivate()
        camera.suspendCapture()
        if (page == LabPage.READER) camera.clearPage()
        if (next == LabPage.EXPERIMENTS || next == LabPage.HOME) {
            focus.name = if (returningToResume && next == LabPage.HOME) "resume" else page.name
        } else {
            parent = if (page == LabPage.EXPERIMENTS) LabPage.EXPERIMENTS else LabPage.HOME
            returningToResume = resume
            if (next == LabPage.EVIDENCE && !resume) {
                evidence.current = null
                evidence.peer = null
            }
            if (next == LabPage.CAMERA || next == LabPage.READER) camera.prepare(next)
            if (next == LabPage.LIGHT || next == LabPage.TILT) {
                val book = if (next == LabPage.LIGHT) light else tilt
                book.active = !resume && !book.exploring
            }
            // Visiting an empty tool or a permission prompt must not displace existing work.
            if (hasWork(next)) lastTask = next
        }
        page = next
    }

    fun back() {
        when {
            settings -> {
                settings = false
                focus.name = "access"
            }
            page == LabPage.EVIDENCE && evidence.peer != null -> evidence.back()
            page == LabPage.EVIDENCE && evidence.current != null -> evidence.back()
            page == LabPage.DATA && dataStarted -> when (rain.stage) {
                RainStage.QUESTION -> {
                    rain = rain.copy(stage = RainStage.GRAPH, choice = null)
                    focus.name = "Answer question"
                }
                RainStage.PLOT -> {
                    rain = rain.copy(stage = if (editingGraph) RainStage.GRAPH else RainStage.TABLE)
                    focus.name = if (editingGraph) "edit" else "Start plotting"
                }
                else -> navigate(parent)
            }
            page == LabPage.SIM && lesson.stage == Stage.CONFIRM ->
                update(lesson.copy(stage = Stage.PREDICT, choice = null))
            page == LabPage.SIM && lesson.stage == Stage.PREDICT ->
                update(lesson.copy(stage = Stage.GRAPH, choice = null))
            page == LabPage.LIGHT && light.exploring -> {
                light.exploring = false
                focus.name = "Explore readings"
            }
            page == LabPage.TILT && tilt.exploring -> {
                tilt.exploring = false
                focus.name = "Explore readings"
            }
            page == LabPage.EXPERIMENTS -> navigate(LabPage.HOME)
            page == LabPage.STUDY -> if (study.back()) navigate(parent)
            page == LabPage.FAULTY -> navigate(parent)
            page == LabPage.ACTIVITIES && activityDoc != null -> activityDoc = null
            page == LabPage.DUO && duo.savedLight != null -> duo.savedLight = null
            page == LabPage.SHEET && graph != null -> graph = null
            page == LabPage.SHEET && sheetDoc != null -> sheetDoc = null
            page == LabPage.ACTIVITIES && activity != null -> {
                activity = null
                focus.name = "Activity sheets"
            }
            page == LabPage.DISSOLVE -> if (dissolve.back()) navigate(parent)
            else -> navigate(parent)
        }
    }

    /** Copies the scanned lines into a checklist. The scan itself stays untouched in the sheet session. */
    fun sheetFromScan() {
        val lines = camera.lines.toList()
        if (lines.isEmpty()) return
        sheet.load(lines, SheetOrigin.CAMERA)
        graph = null
        sheetDoc = null
        navigate(LabPage.SHEET)
    }

    fun scanTable() {
        val previous = lastTask
        navigate(LabPage.READER)
        parent = LabPage.DATA
        lastTask = previous
        camera.prepare(LabPage.READER, table = true)
        scrolls.keys.removeAll { it in listOf("Review table", "Second view", "Scan a table") }
    }

    fun importTable(source: RainSource) {
        navigate(LabPage.DATA)
        startData(source)
    }

    fun startData(source: RainSource) {
        rain = RainLesson(source)
        dataStarted = true
        lastTask = LabPage.DATA
        editingGraph = false
        notice = ""
        pendingRainSpeech = null
        pendingRainTones = false
        rainGraphReviewed = false
        rainDraft.reset()
        rainView = Exploration()
        scrolls.keys.removeAll { it.startsWith("Rainfall") || it.startsWith("Plot ") }
    }

    fun editRain(index: Int, fromGraph: Boolean) {
        rain = rain.copy(selected = index, stage = RainStage.PLOT)
        editingGraph = fromGraph
        rainDraft.reset(rain.points.getOrNull(index)?.toString().orEmpty())
        notice = ""
        scrolls.remove(location)
    }

    val dirtyRain get() = page == LabPage.DATA && rain.stage == RainStage.PLOT &&
        rainDraft.text != rain.points.getOrNull(rain.selected)?.toString().orEmpty()

    fun interrupt() {
        if (duo.hand?.active == true) duo.hand?.stop()
        pause()
        faulty.interrupt()
        exam.interrupt()
        light.deactivate()
        tilt.deactivate()
        camera.suspendCapture()
    }

    // ---- Durable investigations ----------------------------------------------

    internal fun attachStore(notebookStore: NotebookStore?) {
        store = notebookStore
        refreshSaved()
    }

    fun refreshSaved() {
        saved = store?.list().orEmpty()
    }

    private fun persist(doc: InvestigationDoc): Boolean {
        val result = store?.save(doc) ?: false
        storeNotice = when {
            result -> ""
            store == null -> ""
            else -> store?.lastError ?: tx("Could not save. Try again.")
        }
        refreshSaved()
        return result
    }

    /** Used by the guided studies to save their investigation document. */
    internal fun persistStudy(doc: InvestigationDoc): Boolean = persist(doc)

    /** Saves the challenge notebook as one durable investigation. Idempotent per notebook. */
    internal fun saveInvestigation(book: EvidenceBook, explanation: String = ""): Boolean {
        if (book.practice) {
            storeNotice = tx("Practice copies stay in this session. They are not saved.")
            return false
        }
        val title = book.savedTitle ?: tx("Light notebook · %s readings", book.entries.size)
        val doc = InvestigationDoc.fromLight(book.savedId, title, book, light,
            evidence.peer?.stored().orEmpty(), explanation)
        if (persist(doc)) {
            book.savedId = doc.id
            book.savedTitle = title
            lastSavedDoc = doc
            return true
        }
        return false
    }

    /** Saves a completed pass-the-phone review with the readings it examined. */
    internal fun savePeerChallenge(peer: PeerBook): Boolean {
        if (peer.practice) {
            storeNotice = tx("Practice copies stay in this session. They are not saved.")
            return false
        }
        val title = peer.notebook.savedTitle ?: tx("Peer review · %s readings", peer.notebook.entries.size)
        val doc = InvestigationDoc.fromPeer(peer.notebook.savedId, title, peer, light, "")
        if (persist(doc)) {
            peer.notebook.savedId = doc.id
            peer.notebook.savedTitle = title
            lastSavedDoc = doc
            return true
        }
        return false
    }

    fun openSaved(id: String) {
        val doc = store?.load(id)
        if (doc == null) {
            storeNotice = tx("That investigation could not be reopened. The saved copy stays listed.")
            return
        }
        if (doc.kind == EXAM_KIND && exam.inProgress) {
            storeNotice = tr("Finish practice before opening earlier answers.", "पुराने उत्तर देखने से पहले अभ्यास पूरा करें।")
            return
        }
        lastSavedDoc = doc
        when (doc.kind) {
            InvestigationDoc.LIGHT, InvestigationDoc.PEER -> {
                val book = doc.restoreBook()
                if (book == null) {
                    storeNotice = tx("That investigation could not be reopened. The saved copy stays listed.")
                    return
                }
                navigate(LabPage.EVIDENCE, resume = true)
                evidence.live = book
                evidence.current = book
            }
            InvestigationDoc.PENDULUM -> {
                navigate(LabPage.STUDY, resume = true)
                study.openSaved(doc)
            }
            FAULTY_KIND -> {
                navigate(LabPage.FAULTY, resume = true)
                faulty.openSaved(doc)
            }
            ACTIVITY_KIND -> {
                navigate(LabPage.ACTIVITIES, resume = true)
                activity = null
                activityDoc = doc
            }
            DUO_LIGHT -> {
                duo.savedLight = doc
                navigate(LabPage.DUO, resume = true)
            }
            GRAPH_KIND -> {
                val savedGraph = doc.graphData?.let(SheetGraph::decode)
                if (savedGraph == null) {
                    storeNotice = tr("Cannot read saved coordinates.", "सहेजे निर्देशांक नहीं पढ़ सके।")
                    return
                }
                graph = savedGraph
                sheetDoc = null
                navigate(LabPage.SHEET, resume = true)
            }
            SHEET_KIND -> {
                graph = null
                navigate(LabPage.SHEET, resume = true)
                sheetDoc = doc
            }
            EXAM_KIND -> {
                navigate(LabPage.EXAM, resume = true)
                exam.viewing = doc
            }
            InvestigationDoc.DISSOLVE -> {
                navigate(LabPage.DISSOLVE, resume = true)
                dissolve.openSaved(doc)
            }
            else -> storeNotice = tx("That investigation could not be reopened.")
        }
    }

    /** Connects restart-safe drafts and restores an unfinished investigation, once. */
    internal fun attachDrafts(store: DraftStore?) {
        drafts = store
        faulty.onChange = { json ->
            val ok = if (json.isEmpty()) { store?.delete(FAULTY_DRAFT); true } else store?.write(FAULTY_DRAFT, json) ?: true
            if (!ok) storeNotice = tx("Progress could not be saved on this phone. Free some space.")
        }
        book.store = store
        book.onSaveFailed = { storeNotice = tx("Activity progress could not be saved on this phone. Free some space.") }
        book.restore(exam.bank.activities.map { it.id }.toSet())
        sheet.store = store
        sheet.onSaveFailed = { storeNotice = tx("Checklist progress could not be saved on this phone. Free some space.") }
        if (sheet.restore()) lastTask = LabPage.SHEET
        exam.store = store
        exam.onSaveFailed = { storeNotice = tx("Practice answers could not be saved on this phone. Free some space.") }
        exam.restore()
        if (exam.inProgress) lastTask = LabPage.EXAM
        if (store != null && faulty.stage == FaultStage.WELCOME) {
            store.read(FAULTY_DRAFT)?.let { json ->
                if (faulty.restore(json)) lastTask = LabPage.FAULTY else store.delete(FAULTY_DRAFT)
            }
        }
    }

    /** Saves the faulty-trial investigation as one durable document. Idempotent for the same session. */
    internal fun saveFaulty(): Boolean {
        val doc = faulty.toDoc(faulty.savedId, faulty.savedDoc?.title) ?: return false
        if (persist(doc)) {
            lastSavedDoc = doc
            faulty.saved(doc)
            return true
        }
        return false
    }

    fun renameSaved(id: String, title: String) {
        if (store?.rename(id, title) == true) refreshSaved() else storeNotice = tx("Could not rename. Try again.")
    }

    fun deleteSaved(id: String) {
        if (store?.delete(id) == true) refreshSaved() else storeNotice = tx("Could not delete. Try again.")
    }

    fun startPeerChallenge(): Boolean {
        if (light.values.size < 3) return false
        navigate(LabPage.EVIDENCE)
        evidence.peer = PeerBook(EvidenceBook.fromLight(light.values), practice = false)
        evidence.peer?.notice = tx("Learner B, press Start when you have the phone.")
        focus.name = "Evidence Challenge"
        return true
    }

    fun startPeerPractice() {
        navigate(LabPage.EVIDENCE)
        evidence.peer = PeerBook(evidence.practice.random(), practice = true)
        focus.name = "Evidence Challenge"
    }

    fun clearSessionData() {
        interrupt()
        update(Lesson())
        loadCoordinates()
        simView = Exploration()
        startData(RainSource.example)
        dataStarted = false
        for (book in listOf(light, tilt)) {
            book.clear()
            book.exploring = false
        }
        evidence.clear()
        study.clear()
        dissolve.clear()
        faulty.clear()
        duo.clear()
        graph = null
        pitch.clear()
        camera.clearSession()
        // Saved investigations live in the local store and survive a session clear.
        refreshSaved()
        lastTask = null
        returningToResume = false
        parent = LabPage.HOME
        page = LabPage.HOME
        settings = false
        focus.name = "access"
        scrolls.clear()
        scrollGeneration++
    }

    fun selectObservation(index: Int) {
        val next = index.coerceIn(0, minOf(lesson.points.size, lesson.practice.lastIndex))
        update(lesson.copy(selected = next))
        loadCoordinates()
    }

    fun loadCoordinates() {
        val point = lesson.points.getOrNull(lesson.selected)
        xDraft.reset(point?.x?.number().orEmpty())
        yDraft.reset(point?.y?.number().orEmpty())
    }
    private var playback: Job? = null

    fun update(next: Lesson) {
        if (next.run.status != Status.RUNNING) playback?.cancel()
        if (next.run.status == Status.READY) position = -1f
        if (next.stage == Stage.GRAPH && lesson.stage == Stage.MEASURE) {
            xDraft.reset()
            yDraft.reset()
        }
        lesson = next
    }

    fun pause() {
        if (lesson.run.status == Status.RUNNING) {
            update(lesson.copy(run = lesson.run.interrupt(lesson.timed)))
        }
    }

    fun play() {
        val run = lesson.run
        if (lesson.stage != Stage.MEASURE || run.status !in listOf(Status.READY, Status.PAUSED)) return
        update(lesson.copy(run = run.copy(status = Status.RUNNING)))
        playback = viewModelScope.launch {
            val simulator = SimulatedPendulum(run.length)
            val detector = CycleDetector()
            var index = 0L
            val start = android.os.SystemClock.uptimeMillis()
            while (lesson.run.status == Status.RUNNING) {
                val sample = simulator.sample(index++)
                position = sample.position.toFloat()
                when (val event = detector.add(sample)) {
                    Event.Interrupted -> pause()
                    is Event.Cycle -> update(lesson.copy(run = lesson.run.cycle(event.seconds)))
                    null -> Unit
                }
                delay((start + index * 20 - android.os.SystemClock.uptimeMillis()).coerceAtLeast(1))
            }
        }
    }
}
