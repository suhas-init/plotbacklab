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
}

class LabModel : ViewModel() {
    var page by mutableStateOf(LabPage.HOME)
    private var parent = LabPage.HOME
    var settings by mutableStateOf(false)
    var appearance by mutableStateOf(Appearance.SYSTEM)
    var slowSpeech by mutableStateOf(false)
    internal var voicePitch by mutableStateOf(VoicePitch.DEFAULT)
    var slowTones by mutableStateOf(false)
    var quiet by mutableStateOf(false)
    var touchCues by mutableStateOf(false)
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
    val pitch = PitchSession()
    val camera = CameraSession()
    val xDraft = Draft()
    val yDraft = Draft()
    var simView by mutableStateOf(Exploration())
    var lesson by mutableStateOf(Lesson())
        private set
    var position by mutableFloatStateOf(-1f)
        private set

    val location: String get() = when {
        settings -> "Accessibility"
        page == LabPage.READER && camera.tableMode -> when {
            camera.confirmedView != null -> "Review table"
            camera.candidate != null -> "Second view"
            else -> "Scan a table"
        }
        page == LabPage.DATA -> when {
            !dataStarted -> "Data Lab"
            rain.stage == RainStage.PLOT -> "Plot ${rain.rows[rain.selected].month}"
            else -> "Rainfall · ${rain.stage.name.lowercase()}"
        }
        page == LabPage.SIM -> "Simulation · ${lesson.stage.name.lowercase()} ${lesson.run.length} cm"
        page == LabPage.EVIDENCE -> evidence.location
        page == LabPage.LIGHT && light.exploring -> "Light readings"
        page == LabPage.TILT && tilt.exploring -> "Angle readings"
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
        LabPage.SIM -> "Continue pendulum · ${lesson.stage.name.lowercase()}"
        LabPage.EVIDENCE -> "Continue Evidence Challenge"
        LabPage.LIGHT -> "Continue light lab · ${light.countLabel()}"
        LabPage.TILT -> "Continue angle lab · ${tilt.countLabel()}"
        LabPage.SOUND -> "Continue pitch lab"
        LabPage.CAMERA -> if (camera.practiceMode) "Continue camera practice · ${camera.practice.periods.size} kept"
            else "Continue motion tracker · ${camera.goal} swings"
        LabPage.READER -> "Return to sheet reader"
        else -> null
    }

    private fun hasWork(task: LabPage): Boolean = when (task) {
        LabPage.DATA -> dataStarted
        LabPage.EVIDENCE -> evidence.current != null
        LabPage.LIGHT -> light.values.isNotEmpty()
        LabPage.TILT -> tilt.values.isNotEmpty()
        LabPage.SIM -> lesson.stage != Stage.INTRO
        LabPage.SOUND -> pitch.frequency != 440 || pitch.second != 0
        LabPage.CAMERA -> camera.completed.isNotEmpty() || camera.active || camera.practice.periods.isNotEmpty()
        else -> false
    }

    fun navigate(next: LabPage, resume: Boolean = false) {
        if (hasWork(page)) lastTask = page
        else if (lastTask == page) lastTask = null
        pause()
        light.deactivate()
        tilt.deactivate()
        camera.suspendCapture()
        if (page == LabPage.READER) camera.clearPage()
        if (next == LabPage.EXPERIMENTS || next == LabPage.HOME) {
            focus.name = if (returningToResume && next == LabPage.HOME) "resume" else page.name
        } else {
            parent = if (page == LabPage.EXPERIMENTS) LabPage.EXPERIMENTS else LabPage.HOME
            returningToResume = resume
            if (next == LabPage.EVIDENCE && !resume) evidence.current = null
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
            else -> navigate(parent)
        }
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
        pause()
        light.deactivate()
        tilt.deactivate()
        camera.suspendCapture()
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
        pitch.clear()
        camera.clearSession()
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
