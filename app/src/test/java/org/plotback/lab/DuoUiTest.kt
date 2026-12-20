package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.domain.*
import org.plotback.lab.duo.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** In-process link to a scripted station. A fixture, not a Bluetooth observation. */
private class LoopLink(val station: () -> DuoStation) : DuoLink {
    override var onLine: (String) -> Unit = {}
    override var onDown: () -> Unit = {}
    override fun send(line: String): Boolean { station().onLine(line); return true }
    override fun close() {}
}

private class StubCamera : StationCamera {
    var begun = 0
    override fun begin(cycles: Int): String? { begun++; return null }
    override fun go() = true
    override fun cancel() {}
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DuoUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private val clock = object : MonotonicClock { override fun elapsedMs() = System.nanoTime() / 1_000_000 }
    private lateinit var station: DuoStation
    private lateinit var link: LoopLink
    private val camera = StubCamera()
    private val toLearner = mutableListOf<String>()

    private fun click(label: String) {
        ui.onNodeWithText(label).performScrollTo().performClick()
        ui.waitForIdle()
    }

    private fun connect() {
        ui.runOnUiThread {
            model.duo.chooseLearner()
            link = LoopLink { station }
            station = DuoStation(clock, { line -> toLearner += line; link.onLine(line); true }, camera)
            station.linkUp()
            model.duo.attach(link, "Camera phone")
            station.confirmPeer()
        }
        ui.waitForIdle()
    }

    private fun toMeasure() {
        ui.runOnUiThread {
            model.navigate(LabPage.FAULTY)
            val f = model.faulty
            f.begin(FaultMode.LIVE); f.toPrediction(); f.predict("It will be longer."); f.useLength("1.0")
        }
        ui.waitForIdle()
    }

    @Test fun learnerHearsReadinessStartsOneRunAndKeepsOneObservation() {
        toMeasure()
        click("Use a second phone as the camera station")
        assertEquals(LabPage.DUO, model.page)
        connect()
        ui.onNodeWithText("Camera station connected.", substring = true).assertExists()
        click("Start a run")
        assertEquals(1, camera.begun)
        ui.runOnUiThread { station.cameraReady() }
        ui.waitForIdle()
        ui.onNodeWithText("Camera ready").assertExists()
        click("Go, then release the bob")
        assertEquals(RunPhase.TIMING, model.duo.controller!!.phase)
        ui.runOnUiThread {
            station.cameraTiming(2)
            station.cameraComplete(List(10) { 2.04 })
            // the same finished frame delivered twice by the radio
            model.duo.controller!!.onLine(toLearner.last { it.contains("\"RESULT\"") })
        }
        ui.waitForIdle()
        ui.onNodeWithText("10 swings").assertExists()
        ui.onNodeWithText("Timed on the camera station", substring = true).assertExists()
        assertEquals(1, model.duo.controller!!.results.size)
        click("Use this timing in my investigation")
        assertEquals(LabPage.FAULTY, model.page)
        assertEquals(FaultStage.WRITE, model.faulty.stage)
        val observation = model.faulty.observations.single()
        assertEquals(Provenance.DUO, observation.provenance)
        assertEquals(20.4, observation.totalSeconds, 1e-9)
        assertEquals(1, model.duo.accepted.size)
        assertTrue(model.duo.controller!!.rejected >= 1)
    }

    @Test fun lostConnectionNamesTheInterruptedRunAndNeverKeepsIt() {
        toMeasure()
        click("Use a second phone as the camera station")
        connect()
        click("Start a run")
        ui.runOnUiThread { station.cameraReady() }
        click("Go, then release the bob")
        ui.runOnUiThread { link.onDown() }
        ui.waitForIdle()
        assertEquals(RunPhase.INTERRUPTED, model.duo.controller!!.phase)
        ui.onNodeWithText("not used", substring = true).assertExists()
        assertTrue(model.duo.accepted.isEmpty())
        assertTrue(model.faulty.observations.isEmpty())
    }

    @Test fun roleChoiceExplainsWhatLeavesTheStationPhone() {
        ui.runOnUiThread { model.navigate(LabPage.DUO) }
        ui.waitForIdle()
        ui.onNodeWithText("Pictures never leave the station phone.", substring = true).assertExists()
        ui.onNodeWithText("This phone is the learner's phone").assertExists()
        ui.onNodeWithText("This phone is the camera station").assertExists()
    }
}
