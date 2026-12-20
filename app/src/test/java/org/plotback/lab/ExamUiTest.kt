package org.plotback.lab

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.plotback.lab.curriculum.Origin
import org.plotback.lab.curriculum.QType
import org.plotback.lab.domain.MonotonicClock
import org.plotback.lab.examcorner.*
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

class FakeRecognizer(var support: VoiceSupport = VoiceSupport.READY) : Recognizer {
    var onResult: ((String, Float?) -> Unit)? = null
    var onFail: ((Fail) -> Unit)? = null
    var cancels = 0
    var listens = 0
    override fun support() = support
    override fun listen(onResult: (String, Float?) -> Unit, onFail: (Fail) -> Unit) { listens++; this.onResult = onResult; this.onFail = onFail }
    override fun cancel() { cancels++; onResult = null; onFail = null }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExamUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ui.activity.model
    private val hub get() = model.exam
    private val fake = FakeRecognizer()

    private fun click(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun clickDialog(label: String) { ui.onNodeWithText(label).performClick(); ui.waitForIdle() }
    private fun clickDesc(label: String) { ui.onNodeWithContentDescription(label, substring = true).performScrollTo().performClick(); ui.waitForIdle() }
    private fun open() {
        ui.runOnUiThread { hub.recognizer = fake; model.navigate(LabPage.EXAM) }
        ui.waitForIdle()
    }
    private fun goTo(i: Int) { ui.runOnUiThread { hub.act { it.goTo(i) } }; ui.waitForIdle() }
    private fun spokenIndex() = (0 until hub.attempt!!.total).first { hub.attempt!!.viewOf(it).type == QType.SPOKEN }

    @Test fun shippedCurriculumLoadsAllSixteenActivitiesAndSixtyFourQuestions() {
        assertEquals(Origin.SHIPPED, hub.bank.origin)
        assertEquals(16, hub.bank.activities.size)
        assertEquals(64, hub.bank.questions.size)
        assertTrue(hub.bank.issues.toString(), hub.bank.issues.isEmpty())
        hub.bank.activities.forEach { assertEquals(4, hub.bank.questionsFor(it.id).size) }
    }

    @Test fun practiceShowsNoHelpKeyOrExplanationBeforeSubmit() {
        open()
        ui.onNodeWithText("Practise an exam").assertExists()
        click("Begin practice")
        ui.onNodeWithText("Ask about this experiment").assertDoesNotExist()
        val q = hub.bank.questions.first { it.id == hub.attempt!!.currentId }
        ui.onNodeWithText(q.explanation, substring = true).assertDoesNotExist()
        assertTrue(helpLocked())
    }

    private fun helpLocked() = !org.plotback.lab.tutor.helpAllowed(model, LabPage.LIGHT)

    @Test fun choiceNeedsConfirmationAndConfirmSavesIt() {
        open(); click("Begin practice")
        val first = (0 until hub.attempt!!.total).first { hub.attempt!!.viewOf(it).type == QType.CHOICE }
        goTo(first)
        clickDesc("Option A.")
        ui.onNodeWithText("Draft, not saved yet").assertExists()
        assertEquals(Status.DRAFT, hub.attempt!!.status(first))
        click("Confirm this answer")
        assertEquals(Status.ANSWERED, hub.attempt!!.status(first))
    }

    @Test fun dictationIsAdraftReadBackAndOnlyKeptAfterConfirm() {
        open(); click("Begin practice")
        val i = spokenIndex(); goTo(i)
        ui.runOnUiThread { hub.act { it.promptFinished() } }; ui.waitForIdle()
        click("Answer by voice")
        assertEquals(1, fake.listens)
        ui.onNodeWithText("Listening", substring = true).assertExists()
        ui.runOnUiThread { fake.onResult!!.invoke("the period is the time for one swing", 0.9f) }
        ui.waitForIdle()
        ui.onNodeWithText("I heard: the period is the time for one swing").assertExists()
        assertEquals(Status.DRAFT, hub.attempt!!.status(i))
        click("Confirm this answer")
        assertEquals(Status.ANSWERED, hub.attempt!!.status(i))
        assertEquals("the period is the time for one swing", hub.attempt!!.answerText(i))
    }

    @Test fun permissionAndEngineProblemsExplainAndTypingStillWorks() {
        fake.support = VoiceSupport.NO_ENGINE
        open(); click("Begin practice")
        val i = spokenIndex(); goTo(i)
        ui.runOnUiThread { hub.act { it.promptFinished() } }; ui.waitForIdle()
        click("Answer by voice")
        ui.onNodeWithText(VoiceSupport.NO_ENGINE.say).assertExists()
        assertEquals(0, fake.listens)
        enter("Type your answer", "typed words")
        click("Check my typed answer")
        click("Confirm this answer")
        assertEquals("typed words", hub.attempt!!.answerText(i))
    }

    private fun enter(description: String, text: String) {
        ui.onNodeWithContentDescription(description).performScrollTo().performTextInput(text); ui.waitForIdle()
    }

    @Test fun submitAsksFirstAndResultsAppearOnlyAfterwards() {
        open(); click("Begin practice")
        ui.runOnUiThread { hub.act { it.review() } }; ui.waitForIdle()
        ui.onNodeWithText("Teacher rubric").assertDoesNotExist()
        click("Submit and see results")
        assertEquals(Stage.REVIEW, hub.attempt!!.stage)
        clickDialog("Submit")
        assertEquals(Stage.SUBMITTED, hub.attempt!!.stage)
        ui.onNodeWithText("Results").assertExists()
        ui.onAllNodesWithText("Teacher rubric").onFirst().assertExists()
        assertFalse(helpLocked())
    }

    @Test fun unansweredClosedQuestionsPointToTheirActivitySheet() {
        open(); click("Begin practice")
        ui.runOnUiThread { hub.act { it.review() } }; ui.waitForIdle()
        click("Submit and see results"); clickDialog("Submit")
        ui.onNodeWithText("Worth revising").assertExists()
        val first = hub.bank.activities.first()
        ui.onAllNodesWithText(first.title).onFirst().performScrollTo().performClick(); ui.waitForIdle()
        assertEquals(LabPage.ACTIVITIES, model.page)
        assertEquals(first.id, model.activity)
    }

    @Test fun savedResultCanBeReopened() {
        open(); click("Begin practice")
        ui.runOnUiThread { hub.act { it.review() } }; ui.waitForIdle()
        click("Submit and see results"); clickDialog("Submit")
        click("Save this result")
        assertNotNull(hub.savedId)
        val id = model.saved.first { it.experiment == "Practice exam" }.id
        ui.runOnUiThread { model.navigate(LabPage.HOME); hub.discard(); model.openSaved(id) }
        ui.waitForIdle()
        assertNotNull(hub.viewing); ui.onAllNodesWithText("Practice exam ·", substring = true).onFirst().assertExists()
    }

    @Test fun pauseKeepsAnswersAndResumeContinues() {
        open(); click("Begin practice")
        val first = (0 until hub.attempt!!.total).first { hub.attempt!!.viewOf(it).type == QType.CHOICE }
        goTo(first); clickDesc("Option B."); click("Confirm this answer")
        ui.runOnUiThread { model.navigate(LabPage.HOME) }; ui.waitForIdle()
        assertEquals(Stage.INTERRUPTED, hub.attempt!!.stage)
        assertTrue(hub.inProgress)
        assertTrue(helpLocked())
        ui.runOnUiThread { model.navigate(LabPage.EXAM) }; ui.waitForIdle()
        click("Resume practice")
        assertEquals(Status.ANSWERED, hub.attempt!!.status(first))
    }

    @Test fun activityJourneyReachesSavedWork() {
        ui.runOnUiThread { model.navigate(LabPage.ACTIVITIES) }; ui.waitForIdle()
        hub.bank.activities.forEach { ui.onNodeWithText(it.title, substring = true).assertExists() }
        ui.onNodeWithText(hub.bank.activity("pendulum-count")!!.title, substring = true).performScrollTo().performClick(); ui.waitForIdle()
        click("Begin")
        enter("My prediction", "No, one period stays the same")
        click("Save prediction and start steps")
        repeat(hub.bank.activity("pendulum-count")!!.steps.size) { click(if (it == 2) "Finish steps" else "Done, next step") }
        enter("My evidence", "10 cycles, 15 seconds, 1.5 seconds each")
        click("Save evidence")
        enter("My reflection", "A missed count")
        click("Finish activity")
        click("Save this activity")
        assertTrue(model.book.completed("pendulum-count"))
        ui.onNodeWithText("Saved on this phone").assertExists()
    }

    @Test fun activityProgressSurvivesRestoreAndFiltersWork() {
        val store = MemoryDraftStore()
        val a = ActivityBook().also { it.store = store }
        a.begin("pendulum-count"); a.storePrediction("pendulum-count", "same", hub.bank.activity("pendulum-count")!!)
        a.toggleBookmark("pendulum-count")
        val b = ActivityBook().also { it.store = store }
        b.restore(hub.bank.activities.map { it.id }.toSet())
        assertEquals("same", b.of("pendulum-count").prediction)
        assertEquals(AStage.STEPS, b.of("pendulum-count").stage)
        assertTrue(b.bookmarked("pendulum-count"))
    }

    @Test fun savedDraftRestoresAPausedAttemptAndExpiryNeverPromotesADraft() {
        val store = MemoryDraftStore()
        var now = 0L
        val clock = MonotonicClock { now }
        val h = ExamHub(clock); h.bank = hub.bank; h.store = store; h.timed = true; h.minutes = 10
        assertTrue(h.begin())
        val ci = (0 until h.attempt!!.total).first { h.attempt!!.viewOf(it).type == QType.CHOICE }
        h.act { it.goTo(ci); it.chooseOption(0) }       // a draft, never confirmed
        now += 11 * 60_000L
        h.tick(false)
        assertEquals(Stage.TIME_UP, h.attempt!!.stage)
        assertEquals(Status.DRAFT, h.attempt!!.status(ci))
        h.act { it.submit(true) }
        assertEquals(0, h.attempt!!.result()!!.correct)
        val g = ExamHub(clock); g.bank = hub.bank; g.store = store
        g.restore()
        assertNull("a finished attempt leaves no draft", g.attempt)
    }
}
