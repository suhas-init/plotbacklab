package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.domain.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FaultyUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model

    private fun click(label: String) {
        ui.onNodeWithText(label).performScrollTo().performClick()
        ui.waitForIdle()
    }

    private fun enter(description: String, text: String) {
        ui.onNodeWithContentDescription(description).performScrollTo().performTextInput(text)
        ui.waitForIdle()
    }

    private fun open() {
        ui.runOnUiThread { model.navigate(LabPage.FAULTY) }
        ui.waitForIdle()
    }

    private fun answerCurrent(correct: Boolean = true) {
        val r = model.faulty.currentRecord!!
        click(r.expectedMeaning.label)
        val period = r.truePeriod
        if (period == null) click("I cannot work out a period") else {
            enter("Period in seconds", period.toString())
            click("Use this period")
        }
        click(if (correct) r.expectedDecision.label else TrialDecision.KEEP.label)
        click(if (correct) r.fault.label else Fault.NONE.label)
        click("Continue")
        click(Confidence.MEDIUM.label)
    }

    @Test fun practiceRouteShowsNoHelpOrSolutionUntilTheAnswerIsCommitted() {
        open()
        ui.onNodeWithText("Find the faulty trial").assertExists()
        ui.onNodeWithText("Ask about this experiment").assertExists()
        click("Practise with supplied readings")
        ui.onNodeWithText("Ask about this experiment").assertDoesNotExist()
        ui.onNodeWithText("Original timer total", substring = true).assertDoesNotExist()
        click("Show total, count and unit separately")
        ui.onNodeWithText("Original timer total", substring = true).assertExists()
        val record = model.faulty.currentRecord!!
        // The model solution is not anywhere in the accessibility tree before the commit.
        ui.onNodeWithText("Repeat the timing", substring = true).assertDoesNotExist()
        answerCurrent()
        assertEquals(CaseStep.FEEDBACK, model.faulty.caseStep)
        ui.onNodeWithText("The evidence").assertExists()
        ui.onNodeWithText("Ask about this experiment").assertDoesNotExist()
        assertEquals(1, model.faulty.attempts.size)
        assertEquals(record.id, model.faulty.attempts.single().recordId)
    }

    @Test fun whereAmIReadsProgressAndRepeatSpeaksTheInstruction() {
        open()
        click("Practise with supplied readings")
        click("Where am I?")
        ui.onNodeWithText("Step 2 of 6", substring = true).assertExists()
        ui.onNodeWithText("Progress is saved", substring = true).assertExists()
    }

    @Test fun navigatingAwayAndBackKeepsTheLockAndTheProgress() {
        open()
        click("Practise with supplied readings")
        click(Meaning.TOTAL.label)
        ui.runOnUiThread { model.navigate(LabPage.HOME) }
        ui.waitForIdle()
        assertTrue(model.resumeLabel()!!.startsWith("Continue faulty trial"))
        assertFalse(tutorAllowed())
        ui.runOnUiThread { model.navigate(LabPage.FAULTY, resume = true) }
        ui.waitForIdle()
        assertEquals(CaseStep.DERIVE, model.faulty.caseStep)
        ui.onNodeWithText("Ask about this experiment").assertDoesNotExist()
    }

    private fun tutorAllowed() = org.plotback.lab.tutor.helpAllowed(model, LabPage.FAULTY)

    @Test fun activityRecreationKeepsTheSession() {
        open()
        click("Practise with supplied readings")
        click(Meaning.TOTAL.label)
        ui.activityRule.scenario.recreate()
        ui.waitForIdle()
        assertEquals(CaseStep.DERIVE, model.faulty.caseStep)
        ui.onNodeWithText("One period").assertExists()
    }

    @Test fun lostCountAnsweredWithTheFormulaIsNotAccepted() {
        open()
        click("Practise with supplied readings")
        ui.runOnUiThread { model.faulty.restore(FaultySession().also { it.begin(FaultMode.PRACTICE) }.snapshot()) }
        val lost = model.faulty.queue.indexOfFirst { it.id == "lost-count" }
        repeat(lost) { answerCurrent(); click("Next record") }
        assertEquals("lost-count", model.faulty.currentRecord!!.id)
        click(Meaning.ONE_CYCLE.label)
        enter("Period in seconds", "2.0")
        click("Use this period")
        click(TrialDecision.KEEP.label)
        click(Fault.NONE.label)
        click("Continue")
        click(Confidence.HIGH.label)
        val a = model.faulty.lastAttempt!!
        assertFalse(a.grade.derivationOk)
        assertFalse(a.grade.decisionOk)
        ui.onNodeWithText("A value from a formula is not a measurement", substring = true).assertExists()
    }

    private fun toGraph() {
        ui.runOnUiThread {
            val f = model.faulty
            f.begin(FaultMode.PRACTICE)
            repeat(f.queue.size) {
                val r = f.currentRecord!!
                f.chooseMeaning(r.expectedMeaning)
                r.truePeriod?.let { f.enterDerived(it.toString()) } ?: f.cannotDeriveYet()
                f.decide(r.expectedDecision); f.giveReason(r.fault, ""); f.commit(Confidence.HIGH); f.nextRecord()
            }
            f.transferDraft.text = "1.5"; f.submitTransfer(); f.toGraph()
        }
        ui.waitForIdle()
    }

    @Test fun graphToolsJumpPinAndCompareWithExactSignedDifference() {
        open()
        toGraph()
        ui.onNodeWithText(ExampleGraph.LABEL).assertExists()
        click("Graph tools: jump, pin and compare")
        click("Jump to highest")
        ui.onNodeWithText("Highest.", substring = true).assertExists()
        click("Pin this reading as A")
        ui.onNodeWithText("Pinned Length 1 m as A", substring = true).assertExists()
        click("Jump to lowest")
        click("Compare this reading with A")
        ui.onNodeWithText("3 seconds squared lower", substring = true).assertExists()
        click("Clear pin A")
        ui.onNodeWithText("Pin this reading as A").assertExists()
    }

    @Test fun graphOffersAnotherObservationAndStatesTheAudioSpacing() {
        open()
        toGraph()
        ui.onNodeWithText("The picture spaces points by the real length.", substring = true).assertExists()
        ui.onNodeWithText("Line of best fit", substring = true).assertExists()
        ui.onNodeWithText("Continue to my explanation").assertExists()
    }
}
