package org.plotback.lab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.plotback.lab.domain.*

class LabModel : ViewModel() {
    var page by mutableStateOf(LabPage.HOME)
    var slowSpeech by mutableStateOf(false)
    var touchCues by mutableStateOf(false)
    var rain by mutableStateOf(RainLesson())
    val light = SensorNotebook()
    val tilt = SensorNotebook()

    var lesson by mutableStateOf(Lesson())
        private set
    var position by mutableFloatStateOf(-1f)
        private set
    var reduceMotion by mutableStateOf(false)
    var highContrast by mutableStateOf(false)
    var announceCycles by mutableStateOf(false)

    private var playback: Job? = null

    fun update(next: Lesson) {
        if (next.run.status != Status.RUNNING) playback?.cancel()
        if (next.run.status == Status.READY) position = -1f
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
